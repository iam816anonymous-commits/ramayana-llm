import json
from pathlib import Path
from scripts.build_corpus import build, clean, iter_records, split_for_sarga

def test_clean_nfc_and_whitespace():
    assert clean("  रामः\n सीता ") == "रामः सीता"

def test_parse_coordinates(tmp_path: Path):
    root = tmp_path / "san"; root.mkdir()
    payload = {"ayodhyakanda": {"chapters": [{"chapter_number": 1, "slokas": ["रामः ॥२-१-१॥"]}]}}
    (root / "c.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
    row = next(iter_records(root))
    assert (row["kanda"], row["sarga"], row["verse"]) == ("ayodhyakanda", 1, 1)
    assert row["source_chapter_number"] == 1

def test_split_deterministic():
    assert split_for_sarga("ayodhyakanda", 1, 5) == split_for_sarga("ayodhyakanda", 1, 5)

def test_build_dedup_and_manifests(tmp_path: Path, monkeypatch):
    import scripts.build_corpus as module
    root = tmp_path / "san"; root.mkdir()
    payload = {"ayodhyakanda": {"chapters": [{"chapter_number": 1, "slokas": ["रामः ॥२-१-१॥", "रामः ॥२-१-१॥"]}]}}
    (root / "c.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
    monkeypatch.setattr(module, "MANIFESTS", tmp_path / "manifests")
    stats = build(root, tmp_path / "out", 0)
    assert stats["records_total"] == 1
    row = json.loads((tmp_path / "manifests/train.jsonl").read_text(encoding="utf-8"))
    assert row["source_id"] == "venkatreddy_ramayana_book"
    assert len(row["duplicate_provenance"]) == 1
