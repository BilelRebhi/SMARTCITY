from contextlib import asynccontextmanager
from datetime import datetime, timezone
from typing import Any
from uuid import uuid4

from fastapi import Depends, FastAPI, Header, HTTPException, Query, Request, status
from pymongo import MongoClient
from pymongo.collection import Collection
from pymongo.database import Database
from pymongo.errors import DuplicateKeyError, PyMongoError

from app.database import close_mongo_client, get_database, initialize_indexes
from app.discovery import EurekaRegistration
from app.events import EventPublisher
from app.integrations import ServiceClients
from app.matching import calculate_rule_score
from app.schemas import (
    ItemReportCreate,
    ItemReportUpdate,
    ItemType,
    MatchStatus,
    MatchStatusUpdate,
    NotificationReadUpdate,
    NotificationStatus,
    ReportStatus,
    ReportType,
    ReturnCreate,
    ReturnStatus,
    ReturnStatusUpdate,
)
from app.settings import Settings, settings


def _utc_now() -> datetime:
    return datetime.now(timezone.utc)


def _public(document: dict[str, Any] | None) -> dict[str, Any] | None:
    if document is None:
        return None
    result = dict(document)
    result["id"] = str(result.pop("_id"))
    return result


def _collection(database: Database, name: str) -> Collection:
    return database[name]


def _get_or_404(collection: Collection, document_id: str, resource: str) -> dict[str, Any]:
    document = collection.find_one({"_id": document_id})
    if document is None:
        raise HTTPException(status_code=404, detail=f"{resource} not found")
    return document


def _notification(citizen_id: int, kind: str, message: str, reference_id: str) -> dict[str, Any]:
    return {
        "_id": uuid4().hex,
        "citizen_id": citizen_id,
        "type": kind,
        "message": message,
        "reference_id": reference_id,
        "sent_at": _utc_now(),
        "status": NotificationStatus.UNREAD.value,
    }


def _create_suggestions(
    database: Database,
    report: dict[str, Any],
    publisher: EventPublisher,
) -> None:
    reports = _collection(database, "item_reports")
    matches = _collection(database, "matches")
    notifications = _collection(database, "notifications")

    opposite_type = ReportType.FOUND.value if report["report_type"] == ReportType.LOST.value else ReportType.LOST.value
    candidates = reports.find(
        {
            "report_type": opposite_type,
            "item_type": report["item_type"],
            "status": ReportStatus.OPEN.value,
        }
    )
    for candidate in candidates:
        lost_report, found_report = (
            (report, candidate)
            if report["report_type"] == ReportType.LOST.value
            else (candidate, report)
        )
        score = calculate_rule_score(lost_report, found_report)
        if score < 0.35:
            continue

        match_id = uuid4().hex
        match = {
            "_id": match_id,
            "lost_report_id": lost_report["_id"],
            "found_report_id": found_report["_id"],
            "confidence_score": score,
            "created_at": _utc_now(),
            "status": MatchStatus.SUGGESTED.value,
        }
        try:
            matches.insert_one(match)
        except DuplicateKeyError:
            continue

        notification_docs = [
            _notification(lost_report["citizen_id"], "MATCH_FOUND", "A possible match was found.", match_id),
            _notification(found_report["citizen_id"], "MATCH_FOUND", "A possible match was found.", match_id),
        ]
        notifications.insert_many(notification_docs)
        publisher.publish(
            "relink.match.suggested",
            {
                "event_id": uuid4().hex,
                "match_id": match_id,
                "lost_report_id": lost_report["_id"],
                "found_report_id": found_report["_id"],
                "confidence_score": score,
                "created_at": match["created_at"],
            },
        )


def create_app(
    config: Settings = settings,
    database: Database | None = None,
    publisher: EventPublisher | None = None,
    clients: ServiceClients | None = None,
) -> FastAPI:
    @asynccontextmanager
    async def lifespan(app: FastAPI):
        client: MongoClient | None = None
        if database is None:
            client = MongoClient(config.mongodb_uri, serverSelectionTimeoutMS=3000)
            try:
                client.admin.command("ping")
                app.state.database = client[config.mongodb_database]
                initialize_indexes(app.state.database)
            except Exception:
                close_mongo_client(client)
                raise
        else:
            app.state.database = database
            initialize_indexes(database)
        app.state.mongo_client = client
        app.state.publisher = publisher or EventPublisher(config)
        app.state.clients = clients or ServiceClients(config)
        registration = EurekaRegistration(config)
        app.state.eureka_registration = registration
        try:
            await registration.start()
            yield
        finally:
            try:
                await registration.stop()
            finally:
                close_mongo_client(client)

    app = FastAPI(
        title="ReLink Lost & Found Service",
        version="0.1.0",
        description="MongoDB-backed lost-and-found reporting with transparent, non-AI match suggestions.",
        lifespan=lifespan,
    )

    @app.get("/health")
    def health(request: Request) -> dict[str, str]:
        try:
            request.app.state.database.command("ping")
        except PyMongoError as error:
            raise HTTPException(status_code=503, detail="MongoDB is unavailable") from error
        return {"status": "UP", "database": "UP"}

    @app.post("/api/reports", status_code=status.HTTP_201_CREATED)
    def create_report(
        payload: ItemReportCreate,
        request: Request,
        authorization: str | None = Header(default=None),
        db: Database = Depends(get_database),
    ) -> dict[str, Any]:
        report_data = payload.model_dump(mode="json")
        clients_for_app: ServiceClients = request.app.state.clients
        if authorization:
            clients_for_app.get_citizen(payload.citizen_id, authorization)

        location = payload.location
        if payload.mobility_place_id is not None:
            place = clients_for_app.get_mobility_place(payload.mobility_place_id)
            if place is not None:
                location = location or place.get("name")
        if not location:
            raise HTTPException(
                status_code=422,
                detail="Provide a location or a mobilityPlaceId whose place can be resolved",
            )

        report_data["location"] = location.strip()
        report_data["photo_url"] = str(payload.photo_url) if payload.photo_url else None
        report_data.update(
            {
                "_id": uuid4().hex,
                "status": ReportStatus.OPEN.value,
                "created_at": _utc_now(),
            }
        )
        _collection(db, "item_reports").insert_one(report_data)
        _create_suggestions(db, report_data, request.app.state.publisher)
        return _public(report_data)

    @app.get("/api/reports")
    def list_reports(
        citizen_id: int | None = Query(default=None, gt=0),
        report_type: ReportType | None = None,
        item_type: ItemType | None = None,
        report_status: ReportStatus | None = Query(default=None, alias="status"),
        db: Database = Depends(get_database),
    ) -> list[dict[str, Any]]:
        filters: dict[str, Any] = {}
        if citizen_id is not None:
            filters["citizen_id"] = citizen_id
        if report_type is not None:
            filters["report_type"] = report_type.value
        if item_type is not None:
            filters["item_type"] = item_type.value
        if report_status is not None:
            filters["status"] = report_status.value
        return [_public(document) for document in _collection(db, "item_reports").find(filters).sort("created_at", -1)]

    @app.get("/api/reports/{report_id}")
    def get_report(report_id: str, db: Database = Depends(get_database)) -> dict[str, Any]:
        return _public(_get_or_404(_collection(db, "item_reports"), report_id, "Report"))

    @app.put("/api/reports/{report_id}")
    def update_report(
        report_id: str,
        payload: ItemReportUpdate,
        request: Request,
        db: Database = Depends(get_database),
    ) -> dict[str, Any]:
        reports = _collection(db, "item_reports")
        existing = _get_or_404(reports, report_id, "Report")
        if existing["status"] != ReportStatus.OPEN.value:
            raise HTTPException(status_code=409, detail="Only open reports can be edited")
        report_data = payload.model_dump(mode="json")
        if payload.location:
            report_data["location"] = payload.location.strip()
        else:
            place = (
                request.app.state.clients.get_mobility_place(payload.mobility_place_id)
                if payload.mobility_place_id is not None
                else None
            )
            if place is None or not place.get("name"):
                raise HTTPException(status_code=422, detail="A usable location is required")
            report_data["location"] = place["name"]
        report_data["photo_url"] = str(payload.photo_url) if payload.photo_url else None
        report_data.update({"_id": report_id, "status": ReportStatus.OPEN.value, "created_at": existing["created_at"]})

        matches = _collection(db, "matches")
        stale_matches = list(
            matches.find(
                {
                    "$or": [{"lost_report_id": report_id}, {"found_report_id": report_id}],
                    "status": MatchStatus.SUGGESTED.value,
                }
            )
        )
        stale_ids = [item["_id"] for item in stale_matches]
        if stale_ids:
            matches.delete_many({"_id": {"$in": stale_ids}})
            _collection(db, "notifications").delete_many(
                {"reference_id": {"$in": stale_ids}, "type": "MATCH_FOUND"}
            )
        reports.replace_one({"_id": report_id}, report_data)
        _create_suggestions(db, report_data, request.app.state.publisher)
        return _public(report_data)

    @app.delete("/api/reports/{report_id}", status_code=status.HTTP_204_NO_CONTENT)
    def delete_report(report_id: str, db: Database = Depends(get_database)) -> None:
        reports = _collection(db, "item_reports")
        report = _get_or_404(reports, report_id, "Report")
        related_matches = _collection(db, "matches")
        confirmed = related_matches.find_one(
            {
                "$or": [{"lost_report_id": report_id}, {"found_report_id": report_id}],
                "status": MatchStatus.CONFIRMED.value,
            }
        )
        if confirmed or report["status"] in {ReportStatus.MATCHED.value, ReportStatus.RETURNED.value}:
            raise HTTPException(status_code=409, detail="A confirmed or returned report cannot be deleted")
        match_ids = [
            item["_id"]
            for item in related_matches.find(
                {"$or": [{"lost_report_id": report_id}, {"found_report_id": report_id}]}
            )
        ]
        if match_ids:
            related_matches.delete_many({"_id": {"$in": match_ids}})
            _collection(db, "notifications").delete_many({"reference_id": {"$in": match_ids}})
        reports.delete_one({"_id": report_id})

    @app.get("/api/matches")
    def list_matches(
        report_id: str | None = None,
        match_status: MatchStatus | None = Query(default=None, alias="status"),
        db: Database = Depends(get_database),
    ) -> list[dict[str, Any]]:
        filters: dict[str, Any] = {}
        if report_id:
            filters["$or"] = [{"lost_report_id": report_id}, {"found_report_id": report_id}]
        if match_status:
            filters["status"] = match_status.value
        return [_public(document) for document in _collection(db, "matches").find(filters).sort("created_at", -1)]

    @app.get("/api/matches/{match_id}")
    def get_match(match_id: str, db: Database = Depends(get_database)) -> dict[str, Any]:
        return _public(_get_or_404(_collection(db, "matches"), match_id, "Match"))

    @app.patch("/api/matches/{match_id}/status")
    def update_match_status(
        match_id: str,
        payload: MatchStatusUpdate,
        request: Request,
        db: Database = Depends(get_database),
    ) -> dict[str, Any]:
        matches = _collection(db, "matches")
        match = _get_or_404(matches, match_id, "Match")
        if match["status"] != MatchStatus.SUGGESTED.value or payload.status == MatchStatus.SUGGESTED:
            raise HTTPException(status_code=409, detail="A match suggestion can only be confirmed or rejected once")
        if payload.status == MatchStatus.CONFIRMED:
            reports = _collection(db, "item_reports")
            lost = _get_or_404(reports, match["lost_report_id"], "Lost report")
            found = _get_or_404(reports, match["found_report_id"], "Found report")
            if lost["status"] != ReportStatus.OPEN.value or found["status"] != ReportStatus.OPEN.value:
                raise HTTPException(status_code=409, detail="Both reports must still be open")
            reports.update_many(
                {"_id": {"$in": [lost["_id"], found["_id"]]}},
                {"$set": {"status": ReportStatus.MATCHED.value}},
            )

        matches.update_one(
            {"_id": match_id},
            {"$set": {"status": payload.status.value, "updated_at": _utc_now()}},
        )
        match["status"] = payload.status.value
        request.app.state.publisher.publish(
            "relink.match.confirmed" if payload.status == MatchStatus.CONFIRMED else "relink.match.rejected",
            {"event_id": uuid4().hex, "match_id": match_id, "status": payload.status.value},
        )
        return _public(match)

    @app.post("/api/returns", status_code=status.HTTP_201_CREATED)
    def create_return(payload: ReturnCreate, db: Database = Depends(get_database)) -> dict[str, Any]:
        matches = _collection(db, "matches")
        match = _get_or_404(matches, payload.match_id, "Match")
        if match["status"] != MatchStatus.CONFIRMED.value:
            raise HTTPException(status_code=409, detail="A return can only be scheduled for a confirmed match")
        returns = _collection(db, "returns")
        existing = returns.find_one({"match_id": payload.match_id})
        if existing and existing["status"] != ReturnStatus.CANCELLED.value:
            raise HTTPException(status_code=409, detail="A return is already scheduled for this match")
        if existing:
            return_id = existing["_id"]
            returns.update_one(
                {"_id": return_id},
                {"$set": {"scheduled_date": payload.scheduled_date, "status": ReturnStatus.SCHEDULED.value}},
            )
            result = returns.find_one({"_id": return_id})
        else:
            result = {
                "_id": uuid4().hex,
                "match_id": payload.match_id,
                "scheduled_date": payload.scheduled_date,
                "status": ReturnStatus.SCHEDULED.value,
                "confirmed_at": None,
            }
            returns.insert_one(result)
        return _public(result)

    @app.get("/api/returns")
    def list_returns(
        match_id: str | None = None,
        return_status: ReturnStatus | None = Query(default=None, alias="status"),
        db: Database = Depends(get_database),
    ) -> list[dict[str, Any]]:
        filters: dict[str, Any] = {}
        if match_id:
            filters["match_id"] = match_id
        if return_status:
            filters["status"] = return_status.value
        return [_public(document) for document in _collection(db, "returns").find(filters).sort("scheduled_date", 1)]

    @app.get("/api/returns/{return_id}")
    def get_return(return_id: str, db: Database = Depends(get_database)) -> dict[str, Any]:
        return _public(_get_or_404(_collection(db, "returns"), return_id, "Return"))

    @app.patch("/api/returns/{return_id}/status")
    def update_return_status(
        return_id: str,
        payload: ReturnStatusUpdate,
        request: Request,
        db: Database = Depends(get_database),
    ) -> dict[str, Any]:
        returns = _collection(db, "returns")
        return_doc = _get_or_404(returns, return_id, "Return")
        if return_doc["status"] != ReturnStatus.SCHEDULED.value:
            raise HTTPException(status_code=409, detail="Only scheduled returns can be completed or cancelled")
        if payload.status == ReturnStatus.SCHEDULED:
            raise HTTPException(status_code=400, detail="Use a return status of COMPLETED or CANCELLED")
        now = _utc_now()
        return_doc["status"] = payload.status.value
        if payload.status == ReturnStatus.COMPLETED:
            return_doc["confirmed_at"] = now
            match = _get_or_404(_collection(db, "matches"), return_doc["match_id"], "Match")
            report_ids = [match["lost_report_id"], match["found_report_id"]]
            _collection(db, "item_reports").update_many(
                {"_id": {"$in": report_ids}},
                {"$set": {"status": ReportStatus.RETURNED.value}},
            )
            citizens = _collection(db, "item_reports").find({"_id": {"$in": report_ids}}, {"citizen_id": 1})
            _collection(db, "notifications").insert_many(
                [
                    _notification(citizen["citizen_id"], "RETURN_CONFIRMED", "The item return was confirmed.", return_id)
                    for citizen in citizens
                ]
            )
            request.app.state.publisher.publish(
                "relink.return.confirmed",
                {"event_id": uuid4().hex, "return_id": return_id, "match_id": return_doc["match_id"]},
            )
        else:
            return_doc["confirmed_at"] = None
            match = _get_or_404(_collection(db, "matches"), return_doc["match_id"], "Match")
            _collection(db, "matches").update_one(
                {"_id": match["_id"]},
                {"$set": {"status": MatchStatus.SUGGESTED.value}},
            )
            _collection(db, "item_reports").update_many(
                {"_id": {"$in": [match["lost_report_id"], match["found_report_id"]]}},
                {"$set": {"status": ReportStatus.OPEN.value}},
            )
        returns.update_one(
            {"_id": return_id},
            {"$set": {"status": return_doc["status"], "confirmed_at": return_doc["confirmed_at"]}},
        )
        return _public(return_doc)

    @app.get("/api/notifications")
    def list_notifications(
        citizen_id: int = Query(gt=0),
        notification_status: NotificationStatus | None = Query(default=None, alias="status"),
        db: Database = Depends(get_database),
    ) -> list[dict[str, Any]]:
        filters: dict[str, Any] = {"citizen_id": citizen_id}
        if notification_status:
            filters["status"] = notification_status.value
        return [
            _public(document)
            for document in _collection(db, "notifications").find(filters).sort("sent_at", -1)
        ]

    @app.patch("/api/notifications/{notification_id}/status")
    def update_notification_status(
        notification_id: str,
        citizen_id: int = Query(gt=0),
        payload: NotificationReadUpdate | None = None,
        db: Database = Depends(get_database),
    ) -> dict[str, Any]:
        if payload is None or payload.status != NotificationStatus.READ:
            raise HTTPException(status_code=400, detail="Notification status can only be changed to READ")
        notifications = _collection(db, "notifications")
        notification = notifications.find_one({"_id": notification_id, "citizen_id": citizen_id})
        if notification is None:
            raise HTTPException(status_code=404, detail="Notification not found")
        notifications.update_one(
            {"_id": notification_id},
            {"$set": {"status": NotificationStatus.READ.value}},
        )
        notification["status"] = NotificationStatus.READ.value
        return _public(notification)

    return app


app = create_app()
