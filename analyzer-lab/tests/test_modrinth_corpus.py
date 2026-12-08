"""Offline unit tests for .mrpack inspection and corpus aggregation."""

from __future__ import annotations

import json
import tempfile
import unittest
import zipfile
from pathlib import Path

from keyloom_lab.corpus.modrinth import (
    RemoteRangeFile,
    aggregate_corpus,
    inspect_mrpack,
    inspect_mrpack_zip,
    is_mc_version_at_least,
    parse_mc_version,
)


def _build_synthetic_mrpack(path: Path, files: dict[str, str]) -> None:
    with zipfile.ZipFile(path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for entry_name, content in files.items():
            zf.writestr(entry_name, content)


class ModrinthCorpusTests(unittest.TestCase):
    """Verify .mrpack archive parsing and Top-K corpus aggregation."""

    def test_inspect_mrpack_handles_overrides_yosbr_and_defaultoptions(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            tmp = Path(tmpdir)
            pack1 = tmp / "pack1.mrpack"
            pack2 = tmp / "pack2.mrpack"

            _build_synthetic_mrpack(
                pack1,
                {
                    "modrinth.index.json": json.dumps(
                        {
                            "dependencies": {"minecraft": "1.21.1", "neoforge": "21.1.200"},
                            "files": [
                                {"path": "mods/create.jar"},
                                {"path": "mods/tacz.jar"},
                                {"path": "resourcepacks/foo.zip"},
                            ],
                        }
                    ),
                    "overrides/options.txt": "\n".join(
                        [
                            "key_key.attack:key.mouse.left",
                            "key_key.tacz.reload.desc:key.keyboard.r",
                            "key_gui.xaero_enlarge_map:key.keyboard.unknown",
                        ]
                    ),
                    "overrides/config/yosbr/options.txt": "\n".join(
                        [
                            "key_key.tacz.reload.desc:key.keyboard.r",
                            "key_key.jei.showRecipe:key.keyboard.r",
                            "key_key.jei.maxTransferRecipeBookmark:key.mouse.left:CONTROL",
                        ]
                    ),
                    "overrides/config/controlling-client.toml": "# config",
                },
            )

            _build_synthetic_mrpack(
                pack2,
                {
                    "modrinth.index.json": json.dumps(
                        {
                            "dependencies": {"minecraft": "1.21.1", "neoforge": "21.1.210"},
                            "files": [{"path": "mods/jei.jar"}],
                        }
                    ),
                    "client-overrides/defaultoptions/keybindings.txt": "\n".join(
                        [
                            "key_gui.xaero_enlarge_map:key.keyboard.unknown",
                            "key_key.jei.showRecipe:key.keyboard.u:SHIFT",
                        ]
                    ),
                    "overrides/config/keybindsgalore.json": "{}",
                },
            )

            res1 = inspect_mrpack(pack1)
            self.assertEqual(res1["mc_version"], "1.21.1")
            self.assertEqual(res1["neoforge_version"], "21.1.200")
            self.assertEqual(res1["mod_file_count"], 2)
            self.assertEqual(res1["override_mechanisms"], ["options.txt", "yosbr"])
            self.assertEqual(res1["total_keys"], 5)
            self.assertEqual(res1["unbound_keys"], 1)
            self.assertEqual(res1["conflict_pairs_count"], 1)  # key.keyboard.r has 2 actions
            self.assertIn("controlling", res1["keybind_configs_found"])
            self.assertIn("yosbr", res1["keybind_configs_found"])

            res2 = inspect_mrpack(pack2)
            self.assertEqual(res2["override_mechanisms"], ["defaultoptions"])
            self.assertEqual(res2["modifier_counts"], {"NONE": 1, "SHIFT": 1})
            self.assertIn("keybindsgalore", res2["keybind_configs_found"])

            agg = aggregate_corpus(
                [
                    {"status": "analyzed", **res1},
                    {"status": "analyzed", **res2},
                ],
                cutoffs=(1, 2),
            )
            top1 = agg["top_1"]
            top2 = agg["top_2"]
            self.assertEqual(top1["pack_count"], 1)
            self.assertEqual(top2["pack_count"], 2)
            self.assertEqual(top2["packs_with_key_overrides"], 2)
            self.assertEqual(top2["unique_keys_seen"], 5)
            self.assertEqual(top2["total_unbound_entries"], 2)

            unbound_map = {item["id"]: item for item in top2["top_unbound_keys"]}
            self.assertEqual(unbound_map["gui.xaero_enlarge_map"]["unbound_packs"], 2)
            self.assertEqual(unbound_map["gui.xaero_enlarge_map"]["unbound_rate"], 1.0)

    def test_remote_range_file_matches_local_inspect_mrpack(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            pack_path = Path(tmpdir) / "large-pack.mrpack"
            _build_synthetic_mrpack(
                pack_path,
                {
                    "modrinth.index.json": json.dumps(
                        {
                            "dependencies": {"minecraft": "1.21.1", "neoforge": "21.1.250"},
                            "files": [{"path": "mods/create.jar"}],
                        }
                    ),
                    "overrides/resourcepacks/big_dummy.bin": "X" * 120000,
                    "overrides/options.txt": (
                        "key_key.attack:key.mouse.left\n"
                        "key_key.jei.showRecipe:key.keyboard.r:SHIFT\n"
                        "key_key.modernfix.config:key.keyboard.unknown\n"
                    ),
                    "overrides/config/yosbr/options.txt": "key_key.modernfix.config:key.keyboard.unknown\n",
                },
            )
            local_res = inspect_mrpack(pack_path)
            raw_bytes = pack_path.read_bytes()

            range_calls: list[tuple[int, int]] = []

            def fake_fetch(start: int, end: int) -> bytes:
                range_calls.append((start, end))
                return raw_bytes[start : end + 1]

            rf = RemoteRangeFile(len(raw_bytes), fake_fetch, prefetch_bytes=4096)
            try:
                with zipfile.ZipFile(rf, "r") as zf:
                    remote_res = inspect_mrpack_zip(zf)
            finally:
                rf.close()

            self.assertEqual(remote_res, local_res)
            self.assertLessEqual(len(range_calls), 6)

    def test_f3_debug_keys_excluded_and_physical_key_stats_computed(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            tmp = Path(tmpdir)
            pack_debug_only = tmp / "debug_only.mrpack"
            pack_with_mod = tmp / "with_mod.mrpack"

            _build_synthetic_mrpack(
                pack_debug_only,
                {
                    "modrinth.index.json": json.dumps(
                        {"dependencies": {"minecraft": "26.3", "neoforge": "26.3.0"}, "files": []}
                    ),
                    "overrides/options.txt": (
                        "key_key.left:key.keyboard.a\n"
                        "key_key.debug.reloadChunk:key.keyboard.a\n"
                        "key_key.inventory:key.keyboard.e\n"
                    ),
                },
            )
            _build_synthetic_mrpack(
                pack_with_mod,
                {
                    "modrinth.index.json": json.dumps(
                        {"dependencies": {"minecraft": "26.3", "neoforge": "26.3.0"}, "files": []}
                    ),
                    "overrides/options.txt": (
                        "key_key.left:key.keyboard.a\n"
                        "key_key.debug.reloadChunk:key.keyboard.a\n"
                        "key_key.jei.bookmark:key.keyboard.a\n"
                        "key_key.tacz.reload.desc:key.keyboard.r\n"
                        "key_key.jei.showRecipe:key.keyboard.r\n"
                    ),
                },
            )

            res_debug = inspect_mrpack(pack_debug_only)
            self.assertEqual(res_debug["conflict_pairs_count"], 0)

            res_mod = inspect_mrpack(pack_with_mod)
            self.assertEqual(res_mod["conflict_pairs_count"], 2)

            agg = aggregate_corpus(
                [
                    {"status": "analyzed", **res_debug},
                    {"status": "analyzed", **res_mod},
                ],
                cutoffs=(2,),
            )
            top2 = agg["top_2"]
            pstats = top2["physical_key_stats"]
            self.assertEqual(pstats["f3_debug_entries_excluded"], 2)
            self.assertEqual(pstats["packs_with_bound_non_modifier_keys"], 2)

            conflicts = {(c["boundKey"], c["boundModifier"]): c["pack_count"] for c in top2["top_residual_conflict_pairs"]}
            self.assertEqual(conflicts[("key.keyboard.a", "NONE")], 1)
            self.assertEqual(conflicts[("key.keyboard.r", "NONE")], 1)

            contested = {c["boundKey"]: c for c in pstats["top_contested_mod_keys"]}
            self.assertEqual(contested["key.keyboard.r"]["mod_entries"], 2)
            self.assertEqual(contested["key.keyboard.r"]["conflict_packs"], 1)
            self.assertEqual(contested["key.keyboard.a"]["mod_entries"], 1)

            core = {c["boundKey"]: c for c in pstats["core_physical_keys"]}
            self.assertEqual(core["key.keyboard.e"]["vanilla_entries"], 1)
            self.assertEqual(core["key.keyboard.e"]["mod_entries"], 0)
            self.assertEqual(core["key.keyboard.a"]["vanilla_entries"], 2)
            self.assertEqual(core["key.keyboard.a"]["mod_entries"], 1)

            supply_keys = [c["boundKey"] for c in pstats["low_contention_supply_keys"]]
            self.assertEqual(len(supply_keys), 15)
            self.assertEqual(pstats["low_contention_supply_keys"][0]["mod_entries"], 0)
            self.assertNotIn("key.keyboard.r", supply_keys)
            self.assertNotIn("key.keyboard.a", supply_keys)

    def test_mc_version_filtering_and_forge_format_anomaly_tracking(self) -> None:
        self.assertEqual(parse_mc_version("1.16.5"), (1, 16, 5))
        self.assertEqual(parse_mc_version("26.4-pre-3"), (26, 4, 0))
        self.assertIsNone(parse_mc_version("24w14a"))

        self.assertFalse(is_mc_version_at_least("1.12.2", "1.16.5"))
        self.assertFalse(is_mc_version_at_least("1.16.4", "1.16.5"))
        self.assertTrue(is_mc_version_at_least("1.16.5", "1.16.5"))
        self.assertTrue(is_mc_version_at_least("1.20.1", "1.16.5"))
        self.assertTrue(is_mc_version_at_least("26.3", "1.16.5"))
        self.assertTrue(is_mc_version_at_least("26.4-pre-3", "1.16.5"))
        self.assertFalse(is_mc_version_at_least("24w14a", "1.16.5"))

        with tempfile.TemporaryDirectory() as tmpdir:
            forge_pack = Path(tmpdir) / "forge.mrpack"
            _build_synthetic_mrpack(
                forge_pack,
                {
                    "modrinth.index.json": json.dumps(
                        {
                            "dependencies": {"minecraft": "1.20.1", "forge": "47.3.0"},
                            "files": [{"path": "mods/tacz.jar"}],
                        }
                    ),
                    "overrides/options.txt": (
                        "key_key.tacz.reload.desc:key.keyboard.r\n"
                        "key_custom:colon.id:key.keyboard.k:WEIRD_MOD\n"
                    ),
                },
            )
            res = inspect_mrpack(forge_pack)
            self.assertEqual(res["forge_version"], "47.3.0")
            self.assertEqual(res["loader_dependencies"], {"forge": "47.3.0"})
            agg = aggregate_corpus([{"status": "analyzed", **res}], cutoffs=(1,))
            fmt = agg["top_1"]["key_id_format_stats"]
            self.assertEqual(fmt["colon_in_key_ids"], 1)
            self.assertEqual(fmt["unexpected_modifiers"], {"WEIRD_MOD": 1})
            self.assertEqual(len(fmt["unexpected_modifier_samples"]), 1)

    def test_fabric_malilib_and_amecs_extra_modifier_lines(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            fabric_pack = Path(tmpdir) / "fabric.mrpack"
            _build_synthetic_mrpack(
                fabric_pack,
                {
                    "modrinth.index.json": json.dumps(
                        {
                            "dependencies": {"minecraft": "1.21.1", "fabric-loader": "0.16.5"},
                            "files": [{"path": "mods/litematica.jar"}],
                        }
                    ),
                    "overrides/options.txt": (
                        "key_key.attack:key.mouse.left\n"
                        "key_modifiers_key.rei.recipe:0,1,0\n"
                        "amecs.alt:true\n"
                    ),
                    "overrides/config/litematica/litematica.json": "{}",
                    "overrides/config/tweakeroo.json": "{}",
                },
            )
            res = inspect_mrpack(fabric_pack)
            self.assertEqual(res["fabric_version"], "0.16.5")
            self.assertIn("litematica", res["keybind_configs_found"])
            self.assertIn("tweakeroo", res["keybind_configs_found"])
            self.assertEqual(res["unparsed_lines"], [])
            self.assertEqual(len(res["extra_modifier_lines"]), 2)

            agg = aggregate_corpus([{"status": "analyzed", **res}], cutoffs=(1,))
            fmt = agg["top_1"]["key_id_format_stats"]
            self.assertEqual(fmt["unparsed_line_count"], 0)
            self.assertEqual(fmt["extra_modifier_line_count"], 2)


if __name__ == "__main__":
    unittest.main()
