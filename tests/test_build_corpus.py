import json
import tempfile
import unittest
from pathlib import Path

import scripts.build_corpus as build_module
from scripts.build_corpus import build, clean, iter_records, split_for_sarga


class TestBuildCorpus(unittest.TestCase):
    def test_clean_nfc_and_whitespace(self) -> None:
        self.assertEqual(clean("  रामः\n सीता "), "रामः सीता")

    def test_parse_devanagari_and_dot_markers(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "san"
            root.mkdir()
            payload = {
                "ayodhyakanda": {
                    "sanskrit_name": "अयोध्याकाण्डम्",
                    "chapters": [
                        {
                            "chapter_number": 1,
                            "slokas": [
                                "रामः ॥२-१-१॥",
                                "भरतः ।। २.१.२ ।।",
                                "शत्रुघ्नः ॥२-१-३।॥",
                                "लक्ष्मणः ॥ २.१.४",
                                "सीता ॥ २.१.५॥इति",
                                "अमार्कितः श्लोकः ।",
                            ],
                        }
                    ],
                }
            }
            (root / "c.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
            rows = list(iter_records(root))
            self.assertEqual(len(rows), 6)
            self.assertEqual((rows[0]["kanda"], rows[0]["sarga"], rows[0]["verse"]), ("ayodhyakanda", 1, 1))
            self.assertEqual((rows[1]["sarga"], rows[1]["verse"], rows[1]["marker_found"]), (1, 2, True))
            self.assertEqual((rows[2]["sarga"], rows[2]["verse"], rows[2]["marker_found"]), (1, 3, True))
            self.assertEqual((rows[3]["sarga"], rows[3]["verse"], rows[3]["marker_found"]), (1, 4, True))
            self.assertEqual((rows[4]["sarga"], rows[4]["verse"], rows[4]["marker_found"]), (1, 5, True))
            self.assertEqual((rows[5]["sarga"], rows[5]["verse"], rows[5]["marker_found"]), (1, 6, False))
            self.assertEqual(rows[0]["kanda_sanskrit_name"], "अयोध्याकाण्डम्")

    def test_preserves_text_original_and_punctuation(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "san"
            root.mkdir()
            raw_sloka = "तपः  निरतं\nनारदं ॥१-१-१॥"
            payload = {"balakanda": {"chapters": [{"chapter_number": 1, "slokas": [raw_sloka]}]}}
            (root / "c.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
            row = next(iter_records(root))
            self.assertEqual(row["text_original"], raw_sloka)
            self.assertEqual(row["text"], "तपः निरतं नारदं ॥१-१-१॥")

    def test_skips_summary_and_all_aggregates_when_chapters_exist(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "san"
            sub = root / "yuddha_kanda"
            sub.mkdir(parents=True)
            # Invalid SUMMARY.json that must be ignored
            (root / "SUMMARY.json").write_text('{"bad": "\x01"}', encoding="utf-8")
            ch_payload = {"yuddha_kanda": {"chapters": [{"chapter_number": 1, "slokas": ["युद्धं ॥६-१-१॥"]}]}}
            (root / "yudhhakanda_all.json").write_text(json.dumps(ch_payload, ensure_ascii=False), encoding="utf-8")
            (sub / "chapter1.json").write_text(json.dumps(ch_payload, ensure_ascii=False), encoding="utf-8")
            rows = list(iter_records(root))
            self.assertEqual(len(rows), 1)
            self.assertEqual(rows[0]["kanda"], "yuddhakanda")
            self.assertEqual(rows[0]["source_kanda_key"], "yuddha_kanda")
            self.assertEqual(rows[0]["source_file"], "yuddha_kanda/chapter1.json")

    def test_split_deterministic_and_no_cross_split_leakage(self) -> None:
        self.assertEqual(split_for_sarga("ayodhyakanda", 1, 5), split_for_sarga("ayodhyakanda", 1, 5))
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            root = tmp_path / "san"
            root.mkdir()
            # Chapter 1 and Chapter 2 share an identical verse; dedup must prevent leakage
            chapters = [
                {"chapter_number": i, "slokas": [f"श्लोकः {i} ॥२-{i}-१॥", "समानः श्लोकः ॥२-१-२॥"]}
                for i in range(1, 25)
            ]
            (root / "c.json").write_text(json.dumps({"ayodhyakanda": {"chapters": chapters}}, ensure_ascii=False), encoding="utf-8")
            orig_manifests = build_module.MANIFESTS
            try:
                build_module.MANIFESTS = tmp_path / "manifests"
                stats = build(root, tmp_path / "out", validation_percent=25)
                self.assertGreater(stats["train_records"], 0)
                self.assertGreater(stats["validation_records"], 0)
                self.assertEqual(stats["duplicates_removed"], 23)
            finally:
                build_module.MANIFESTS = orig_manifests

    def test_build_dedup_provenance_and_reproducibility(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            root = tmp_path / "san"
            root.mkdir()
            payload = {
                "ayodhyakanda": {
                    "chapters": [
                        {"chapter_number": 1, "slokas": ["रामः ॥२-१-१॥", "रामः ॥२-१-१॥", "", "   "]}
                    ]
                }
            }
            (root / "c.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
            orig_manifests = build_module.MANIFESTS
            try:
                build_module.MANIFESTS = tmp_path / "manifests1"
                s1 = build(root, tmp_path / "out1", 0)
                build_module.MANIFESTS = tmp_path / "manifests2"
                s2 = build(root, tmp_path / "out2", 0)
                self.assertEqual(s1["records_total"], 1)
                self.assertEqual(s1["duplicates_removed"], 1)
                self.assertFalse(s1["training_approved"])
                self.assertEqual(s1["artifacts_sha256"], s2["artifacts_sha256"])
                row = json.loads((tmp_path / "manifests1/train.jsonl").read_text(encoding="utf-8"))
                self.assertEqual(row["source_id"], "venkatreddy_ramayana_book")
                self.assertEqual(len(row["duplicate_provenance"]), 1)
            finally:
                build_module.MANIFESTS = orig_manifests

    def test_empty_and_malformed_inputs(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            missing = tmp_path / "missing"
            with self.assertRaises(FileNotFoundError):
                list(iter_records(missing))

            bad = tmp_path / "bad"
            bad.mkdir()
            (bad / "broken.json").write_text("{not valid json", encoding="utf-8")
            with self.assertRaises(ValueError):
                list(iter_records(bad))

            empty = tmp_path / "empty"
            empty.mkdir()
            (empty / "empty.json").write_text(json.dumps({"balakanda": {"chapters": [{"chapter_number": 1, "slokas": ["", "   "]}]}}), encoding="utf-8")
            with self.assertRaises(ValueError):
                build(empty, tmp_path / "out", 5)


if __name__ == "__main__":
    unittest.main()
