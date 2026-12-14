from pathlib import Path


def test_behavior_mapping_mentions_routes_states_and_legacy():
    text = Path("specs/005-python-migration/behavior-mapping.md").read_text()
    for required in ("GET", "POST", "PUT", "DELETE", "13", "legacy-java", "sqlite3"):
        assert required in text
