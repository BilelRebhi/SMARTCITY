import re
from collections.abc import Mapping


def _tokens(text: str) -> set[str]:
    return {token for token in re.findall(r"[a-z0-9]+", text.casefold()) if len(token) > 1}


def calculate_rule_score(lost_report: Mapping[str, object], found_report: Mapping[str, object]) -> float:
    """Return a transparent heuristic score; this is not an AI model."""
    if lost_report.get("report_type") != "LOST" or found_report.get("report_type") != "FOUND":
        return 0.0
    if lost_report.get("item_type") != found_report.get("item_type"):
        return 0.0

    lost_tokens = _tokens(str(lost_report.get("description", "")))
    found_tokens = _tokens(str(found_report.get("description", "")))
    union = lost_tokens | found_tokens
    description_similarity = len(lost_tokens & found_tokens) / len(union) if union else 0.0

    lost_location = str(lost_report.get("location") or "").strip().casefold()
    found_location = str(found_report.get("location") or "").strip().casefold()
    location_similarity = float(bool(lost_location and lost_location == found_location))

    if description_similarity == 0.0 and location_similarity == 0.0:
        return 0.0
    return round(0.65 * description_similarity + 0.35 * location_similarity, 4)
