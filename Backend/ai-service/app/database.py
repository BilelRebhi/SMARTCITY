from fastapi import Request
from pymongo import MongoClient
from pymongo.database import Database


def get_database(request: Request) -> Database:
    return request.app.state.database


def initialize_indexes(database) -> None:
    database.item_reports.create_index([("report_type", 1), ("item_type", 1), ("status", 1)])
    database.matches.create_index(
        [("lost_report_id", 1), ("found_report_id", 1)],
        unique=True,
    )
    database.notifications.create_index([("citizen_id", 1), ("status", 1), ("created_at", -1)])
    database.returns.create_index("match_id", unique=True)


def close_mongo_client(client: MongoClient | None) -> None:
    if client is not None:
        client.close()
