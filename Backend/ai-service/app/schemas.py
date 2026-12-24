from datetime import datetime, timezone
from enum import StrEnum
from typing import Annotated

from pydantic import BaseModel, ConfigDict, Field, HttpUrl, field_validator


class ItemType(StrEnum):
    ELECTRONICS = "ELECTRONICS"
    CLOTHING = "CLOTHING"
    DOCUMENTS = "DOCUMENTS"
    KEYS = "KEYS"
    BAGS = "BAGS"
    ACCESSORIES = "ACCESSORIES"
    OTHER = "OTHER"


class ReportType(StrEnum):
    LOST = "LOST"
    FOUND = "FOUND"


class ReportStatus(StrEnum):
    OPEN = "OPEN"
    MATCHED = "MATCHED"
    RETURNED = "RETURNED"
    CLOSED = "CLOSED"


class MatchStatus(StrEnum):
    SUGGESTED = "SUGGESTED"
    CONFIRMED = "CONFIRMED"
    REJECTED = "REJECTED"


class NotificationType(StrEnum):
    MATCH_FOUND = "MATCH_FOUND"
    RETURN_SCHEDULED = "RETURN_SCHEDULED"
    RETURN_CONFIRMED = "RETURN_CONFIRMED"


class NotificationStatus(StrEnum):
    UNREAD = "UNREAD"
    READ = "READ"


class ReturnStatus(StrEnum):
    SCHEDULED = "SCHEDULED"
    COMPLETED = "COMPLETED"
    CANCELLED = "CANCELLED"


class RequestModel(BaseModel):
    model_config = ConfigDict(extra="forbid")


class ItemReportCreate(RequestModel):
    citizen_id: Annotated[int, Field(gt=0)]
    item_type: ItemType
    description: Annotated[str, Field(min_length=3, max_length=2000)]
    photo_url: HttpUrl | None = None
    location: Annotated[str | None, Field(max_length=250)] = None
    mobility_place_id: Annotated[int | None, Field(gt=0)] = None
    report_type: ReportType


class ItemReportUpdate(ItemReportCreate):
    pass


class MatchStatusUpdate(RequestModel):
    status: MatchStatus


class ReturnCreate(RequestModel):
    match_id: Annotated[str, Field(min_length=1, max_length=64)]
    scheduled_date: datetime

    @field_validator("scheduled_date")
    @classmethod
    def scheduled_date_must_be_future_and_timezone_aware(cls, value: datetime) -> datetime:
        if value.tzinfo is None or value.utcoffset() is None:
            raise ValueError("scheduled_date must include a timezone")
        if value <= datetime.now(timezone.utc):
            raise ValueError("scheduled_date must be in the future")
        return value


class ReturnStatusUpdate(RequestModel):
    status: ReturnStatus


class NotificationReadUpdate(RequestModel):
    status: NotificationStatus
