"""Stdlib unit tests verifying shared JSON Schemas, example payloads, and negative constraints."""

from __future__ import annotations

import copy
import json
import unittest
from datetime import datetime
from pathlib import Path
from typing import Any

import keyloom_lab

REPO_ROOT = Path(__file__).resolve().parents[2]
SCHEMA_DIR = REPO_ROOT / "schema"
DRAFT_2020_12 = "https://json-schema.org/draft/2020-12/schema"


class SchemaValidationError(AssertionError):
    """Raised when an instance violates a JSON Schema constraint."""


def _matches_type(value: Any, expected_type: str) -> bool:
    if expected_type == "null":
        return value is None
    if expected_type == "boolean":
        return isinstance(value, bool)
    if expected_type == "integer":
        return isinstance(value, int) and not isinstance(value, bool)
    if expected_type == "number":
        return isinstance(value, (int, float)) and not isinstance(value, bool)
    if expected_type == "string":
        return isinstance(value, str)
    if expected_type == "array":
        return isinstance(value, list)
    if expected_type == "object":
        return isinstance(value, dict)
    raise SchemaValidationError(f"Unsupported schema type {expected_type!r}")


def validate_instance(instance: Any, schema: dict[str, Any], path: str = "$") -> None:
    """Validate an in-memory JSON value against a subset of JSON Schema Draft 2020-12."""
    if "const" in schema and instance != schema["const"]:
        raise SchemaValidationError(
            f"{path}: expected const {schema['const']!r}, got {instance!r}"
        )

    if "enum" in schema and instance not in schema["enum"]:
        raise SchemaValidationError(
            f"{path}: value {instance!r} not in enum {schema['enum']!r}"
        )

    if "type" in schema:
        allowed_types = (
            schema["type"] if isinstance(schema["type"], list) else [schema["type"]]
        )
        if not any(_matches_type(instance, t) for t in allowed_types):
            raise SchemaValidationError(
                f"{path}: expected type {allowed_types!r}, got {type(instance).__name__}"
            )

    if isinstance(instance, str):
        if "minLength" in schema and len(instance) < schema["minLength"]:
            raise SchemaValidationError(
                f"{path}: string length {len(instance)} < minLength {schema['minLength']}"
            )
        if schema.get("format") == "date-time":
            try:
                datetime.fromisoformat(instance.replace("Z", "+00:00"))
            except ValueError as exc:
                raise SchemaValidationError(
                    f"{path}: invalid ISO-8601 date-time {instance!r}"
                ) from exc

    if isinstance(instance, (int, float)) and not isinstance(instance, bool):
        if "minimum" in schema and instance < schema["minimum"]:
            raise SchemaValidationError(
                f"{path}: {instance} < minimum {schema['minimum']}"
            )
        if "maximum" in schema and instance > schema["maximum"]:
            raise SchemaValidationError(
                f"{path}: {instance} > maximum {schema['maximum']}"
            )

    if isinstance(instance, list):
        if "minItems" in schema and len(instance) < schema["minItems"]:
            raise SchemaValidationError(
                f"{path}: array length {len(instance)} < minItems {schema['minItems']}"
            )
        item_schema = schema.get("items")
        if isinstance(item_schema, dict):
            for idx, item in enumerate(instance):
                validate_instance(item, item_schema, f"{path}[{idx}]")

    if isinstance(instance, dict):
        for req_key in schema.get("required", []):
            if req_key not in instance:
                raise SchemaValidationError(f"{path}: missing required key {req_key!r}")

        properties = schema.get("properties", {})
        additional = schema.get("additionalProperties", True)

        for key, val in instance.items():
            key_path = f"{path}.{key}"
            if key in properties:
                validate_instance(val, properties[key], key_path)
            elif additional is False:
                raise SchemaValidationError(f"{path}: unexpected property {key!r}")
            elif isinstance(additional, dict):
                validate_instance(val, additional, key_path)


class SchemaAndExampleTests(unittest.TestCase):
    """Validate shared schema contracts, reference examples, and negative cases."""

    @classmethod
    def setUpClass(cls) -> None:
        cls.schemas = {
            name: json.loads((SCHEMA_DIR / f"{name}.schema.json").read_text(encoding="utf-8"))
            for name in ("manifest", "slice", "rebind", "priors")
        }

    def test_package_version(self) -> None:
        self.assertEqual(keyloom_lab.__version__, "0.1.0")

    def test_all_schemas_declare_draft_2020_12(self) -> None:
        expected_required = {
            "manifest": {
                "type",
                "schema",
                "samplerVersion",
                "sessionId",
                "playerId",
                "startedAt",
                "mcVersion",
                "loader",
                "loaderVersion",
                "modCount",
                "mods",
                "keyMappings",
            },
            "slice": {"type", "idx", "activeSec", "wallSec", "endedAt", "keys"},
            "rebind": {"type", "afterSliceIdx", "recordedAt", "changes"},
            "priors": {"schema", "generatedAt", "priors", "archetypeMatrix"},
        }
        for name, required_fields in expected_required.items():
            schema = self.schemas[name]
            self.assertEqual(schema.get("$schema"), DRAFT_2020_12)
            self.assertFalse(schema.get("additionalProperties", True))
            self.assertEqual(set(schema.get("required", [])), required_fields)

    def test_sample_session_jsonl_validates_all_record_types(self) -> None:
        sample_path = SCHEMA_DIR / "examples" / "sample-session.jsonl"
        lines = [
            line
            for line in sample_path.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]
        self.assertEqual(len(lines), 3)

        records = [json.loads(line) for line in lines]
        self.assertEqual([r["type"] for r in records], ["manifest", "slice", "rebind"])

        for record in records:
            validate_instance(record, self.schemas[record["type"]])

        # Verify real-world edge cases are represented in sample manifest
        manifest_keys = {k["id"]: k for k in records[0]["keyMappings"]}
        self.assertEqual(manifest_keys["key.jei.maxTransferRecipeBookmark"]["context"], "CUSTOM")
        self.assertEqual(manifest_keys["key.jei.maxTransferRecipeBookmark"]["boundModifier"], "CONTROL")
        self.assertIsNone(manifest_keys["key.vestalihy.thermal_vision"]["enName"])
        self.assertIsNone(manifest_keys["key.vestalihy.thermal_vision"]["enCategory"])
        self.assertEqual(manifest_keys["key.vestalihy.thermal_vision"]["conflictCount"], 0)

    def test_sample_priors_json_validates(self) -> None:
        priors_path = SCHEMA_DIR / "examples" / "sample-priors.json"
        payload = json.loads(priors_path.read_text(encoding="utf-8"))
        validate_instance(payload, self.schemas["priors"])

    def test_negative_validation_rejects_invalid_payloads(self) -> None:
        sample_lines = [
            json.loads(line)
            for line in (SCHEMA_DIR / "examples" / "sample-session.jsonl")
            .read_text(encoding="utf-8")
            .splitlines()
            if line.strip()
        ]
        manifest = sample_lines[0]
        slice_rec = sample_lines[1]
        rebind_rec = sample_lines[2]

        # 1. Unknown top-level property rejected
        bad_manifest = copy.deepcopy(manifest)
        bad_manifest["unexpectedField"] = True
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_manifest, self.schemas["manifest"])

        # 2. Invalid boundModifier enum rejected
        bad_mod = copy.deepcopy(manifest)
        bad_mod["keyMappings"][0]["boundModifier"] = "META"
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_mod, self.schemas["manifest"])

        # 3. Negative conflictCount rejected
        bad_conflict = copy.deepcopy(rebind_rec)
        bad_conflict["changes"][0]["conflictCount"] = -1
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_conflict, self.schemas["rebind"])

        # 4. Boolean passed for integer field rejected
        bad_bool = copy.deepcopy(slice_rec)
        bad_bool["idx"] = True
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_bool, self.schemas["slice"])

        # 5. Invalid date-time format rejected
        bad_dt = copy.deepcopy(slice_rec)
        bad_dt["endedAt"] = "not-a-timestamp"
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_dt, self.schemas["slice"])

        # 6. Empty rawContext string rejected; valid anonymous binary name accepted
        bad_raw_ctx = copy.deepcopy(manifest)
        bad_raw_ctx["keyMappings"][1]["rawContext"] = ""
        with self.assertRaises(SchemaValidationError):
            validate_instance(bad_raw_ctx, self.schemas["manifest"])

        good_raw_ctx = copy.deepcopy(manifest)
        good_raw_ctx["keyMappings"][1]["rawContext"] = (
            "mod.chloeprime.gunsmithlib.client.input.GunsmithLibInput$KeyConflictContexts$1"
        )
        validate_instance(good_raw_ctx, self.schemas["manifest"])


if __name__ == "__main__":
    unittest.main()
