from app.matching import calculate_rule_score


def test_score_rewards_matching_description_and_location():
    lost = {
        "report_type": "LOST",
        "item_type": "BAGS",
        "description": "blue backpack with keychain",
        "location": "City Library",
    }
    found = {
        "report_type": "FOUND",
        "item_type": "BAGS",
        "description": "blue backpack found",
        "location": "city library",
    }

    score = calculate_rule_score(lost, found)

    assert 0.6 <= score <= 1.0


def test_score_is_zero_for_same_report_type_or_different_item_type():
    lost = {"report_type": "LOST", "item_type": "BAGS", "description": "blue bag", "location": "Park"}
    another_lost = {"report_type": "LOST", "item_type": "BAGS", "description": "blue bag", "location": "Park"}
    found_other_type = {"report_type": "FOUND", "item_type": "KEYS", "description": "blue bag", "location": "Park"}

    assert calculate_rule_score(lost, another_lost) == 0.0
    assert calculate_rule_score(lost, found_other_type) == 0.0


def test_score_is_zero_when_description_and_location_do_not_match():
    lost = {"report_type": "LOST", "item_type": "BAGS", "description": "blue backpack", "location": "Park"}
    found = {"report_type": "FOUND", "item_type": "BAGS", "description": "silver wallet", "location": "Station"}

    assert calculate_rule_score(lost, found) == 0.0
