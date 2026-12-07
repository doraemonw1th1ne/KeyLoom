"""Stdlib unit tests verifying shared JSON Schemas, sample JSONL records, and package import."""

from __future__ import annotations

import json
import unittest
from pathlib import Path

import keyloom_lab

REPO_ROOT = Path(__file__).resolve().parents[2]
SCHEMA_DIR = REPO_ROOT / "schema"


class SchemaAndExampleTests(unittest.TestCase):
    """Validate shared schema contracts and example JSONL sessions."""

    def test_package_version(self) -> None:
        self.assertEqual(keyloom_lab.__version__, "0.1.0")

    def test_schema_files_are_valid_json_schemas(self) -> None:
        expected_schemas = {
            "manifest.schema.json": {
                "type",
                "schema",
                "sessionId",
                "playerId",
                "mcVersion",
                "loader",
                "modCount",
                "mods",
                "keyMappings",
            },
            "slice.schema.json": {"type", "idx", "activeSec", "keys"},
            "priors.schema.json": {"schema", "generatedAt", "priors", "archetypeMatrix"},
        }
        for filename, required_fields in expected_schemas.items():
            path = SCHEMA_DIR / filename
            self.assertTrue(path.is_file(), f"Missing schema file: {path}")
            data = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(
                data.get("$schema"),
                "https://json-schema.org/draft/2020-12/schema",
                f"Unexpected $schema in {filename}",
            )
            self.assertEqual(set(data.get("required", [])), required_fields)

    def test_sample_session_jsonl_matches_manifest_and_slice_contracts(self) -> None:
        manifest_schema = json.loads(
            (SCHEMA_DIR / "manifest.schema.json").read_text(encoding="utf-8")
        )
        slice_schema = json.loads(
            (SCHEMA_DIR / "slice.schema.json").read_text(encoding="utf-8")
        )

        sample_path = SCHEMA_DIR / "examples" / "sample-session.jsonl"
        lines = [
            line
            for line in sample_path.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]
        self.assertEqual(len(lines), 2)

        manifest = json.loads(lines[0])
        self.assertEqual(manifest.get("type"), "manifest")
        self.assertTrue(set(manifest_schema["required"]).issubset(manifest.keys()))
        self.assertIn(
            manifest["loader"],
            manifest_schema["properties"]["loader"]["enum"],
        )
        key_mapping_schema = manifest_schema["properties"]["keyMappings"]["items"]
        required_mapping_fields = set(key_mapping_schema["required"])
        allowed_contexts = set(key_mapping_schema["properties"]["context"]["enum"])
        self.assertGreater(len(manifest["keyMappings"]), 0)
        for mapping in manifest["keyMappings"]:
            self.assertTrue(required_mapping_fields.issubset(mapping.keys()))
            self.assertIn(mapping["context"], allowed_contexts)

        slice_record = json.loads(lines[1])
        self.assertEqual(slice_record.get("type"), "slice")
        self.assertTrue(set(slice_schema["required"]).issubset(slice_record.keys()))
        required_metric_fields = set(
            slice_schema["properties"]["keys"]["additionalProperties"]["required"]
        )
        self.assertGreater(len(slice_record["keys"]), 0)
        for metrics in slice_record["keys"].values():
            self.assertTrue(required_metric_fields.issubset(metrics.keys()))
            self.assertIsInstance(metrics["handMods"], dict)


if __name__ == "__main__":
    unittest.main()
