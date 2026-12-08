"""Fetch and analyze NeoForge modpack .mrpack overrides from Modrinth API v2."""

from __future__ import annotations

import io
import json
import re
import shutil
import subprocess
import time
import urllib.parse
import urllib.request
import zipfile
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Any, Callable

USER_AGENT = "KeyLoom-AnalyzerLab/0.1.0 (https://github.com/doraemonw1th1ne/KeyLoom)"
MODRINTH_API = "https://api.modrinth.com/v2"

VANILLA_KEY_PREFIXES = (
    "key.attack",
    "key.use",
    "key.forward",
    "key.left",
    "key.back",
    "key.right",
    "key.jump",
    "key.sneak",
    "key.sprint",
    "key.drop",
    "key.inventory",
    "key.chat",
    "key.playerlist",
    "key.pickItem",
    "key.command",
    "key.socialInteractions",
    "key.screenshot",
    "key.togglePerspective",
    "key.smoothCamera",
    "key.fullscreen",
    "key.spectatorOutlines",
    "key.swapOffhand",
    "key.saveToolbarActivator",
    "key.loadToolbarActivator",
    "key.advancements",
    "key.hotbar.",
    "key.debug.",
    "key.quickActions",
    "key.spectatorHotbar",
    "key.toggleSpectatorShaderEffects",
)

CORE_PHYSICAL_KEYS: tuple[str, ...] = (
    "key.keyboard.w",
    "key.keyboard.a",
    "key.keyboard.s",
    "key.keyboard.d",
    "key.keyboard.space",
    "key.keyboard.e",
    "key.keyboard.f",
    "key.keyboard.q",
    "key.keyboard.tab",
    "key.keyboard.b",
    "key.keyboard.r",
    "key.keyboard.c",
    "key.keyboard.v",
    "key.keyboard.g",
    "key.keyboard.x",
    "key.keyboard.z",
    "key.keyboard.m",
    "key.keyboard.left.shift",
    "key.keyboard.left.control",
    "key.keyboard.left.alt",
    "key.keyboard.grave.accent",
    "key.mouse.left",
    "key.mouse.right",
    "key.mouse.middle",
)

SUPPLY_CANDIDATE_KEYS: tuple[str, ...] = (
    *(f"key.keyboard.{ch}" for ch in "abcdefghijklmnopqrstuvwxyz"),
    "key.keyboard.grave.accent",
    "key.keyboard.minus",
    "key.keyboard.equal",
    "key.keyboard.left.bracket",
    "key.keyboard.right.bracket",
    "key.keyboard.backslash",
    "key.keyboard.semicolon",
    "key.keyboard.apostrophe",
    "key.keyboard.comma",
    "key.keyboard.period",
    "key.keyboard.slash",
    "key.keyboard.caps.lock",
    "key.keyboard.tab",
    "key.keyboard.left.alt",
    "key.keyboard.right.alt",
    "key.keyboard.f6",
    "key.keyboard.f7",
    "key.keyboard.f8",
    "key.keyboard.f9",
    "key.keyboard.f10",
    "key.keyboard.f11",
    "key.keyboard.f12",
)

KEYBIND_TOOL_KEYWORDS = (
    "controlling",
    "keybindsgalore",
    "keybind_bundles",
    "visual_keybinder",
    "keywizard",
    "amecs",
    "nmuk",
    "malilib",
    "litematica",
    "tweakeroo",
    "minihud",
    "itemscroller",
    "imblocker",
    "pingwheel",
    "nowheel",
    "yosbr",
    "defaultoptions",
    "mousetweaks",
)

KEY_OVERRIDE_PATTERNS: tuple[tuple[str, re.Pattern[str]], ...] = (
    ("yosbr", re.compile(r"^(?:client-)?overrides/.*yosbr.*options\.txt$", re.IGNORECASE)),
    (
        "defaultoptions",
        re.compile(
            r"^(?:client-)?overrides/(?:config/)?defaultoptions/(?:options|keybindings|keys).*\.txt$",
            re.IGNORECASE,
        ),
    ),
    ("options.txt", re.compile(r"^(?:client-)?overrides/options\.txt$", re.IGNORECASE)),
)

KEY_LINE_RE = re.compile(r"^key_(.*?):((?:key|scancode)\.[^:]+)(?::(.*))?$")
MC_VERSION_RE = re.compile(r"^(\d+)\.(\d+)(?:\.(\d+))?")


def parse_mc_version(version: str) -> tuple[int, int, int] | None:
    """Parse release-like Minecraft version strings (e.g. 1.16.5, 26.3, 26.4-pre-3) into a 3-tuple."""
    m = MC_VERSION_RE.match(version.strip())
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3) or 0))


def is_mc_version_at_least(version: str, min_version: str) -> bool:
    """Return True if version parses and is >= min_version; snapshots return False."""
    parsed = parse_mc_version(version)
    min_parsed = parse_mc_version(min_version)
    if parsed is None or min_parsed is None:
        return False
    return parsed >= min_parsed


def _find_curl() -> str | None:
    return shutil.which("curl.exe") or shutil.which("curl")


def _retry_delay(attempt: int) -> float:
    return min(6.0, 0.8 * (2**attempt))


def http_get_json(url: str, timeout: int = 30, retries: int = 4) -> Any:
    """Fetch JSON from an HTTPS URL using curl (with urllib fallback) and retry on failure."""
    curl_bin = _find_curl()
    last_err: Exception | None = None
    for attempt in range(retries + 1):
        try:
            if curl_bin:
                proc = subprocess.run(
                    [curl_bin, "-sS", "-L", "--fail", "--max-time", str(timeout), "-A", USER_AGENT, url],
                    capture_output=True,
                    check=True,
                )
                return json.loads(proc.stdout.decode("utf-8"))
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            if attempt < retries:
                time.sleep(_retry_delay(attempt))
    raise RuntimeError(f"GET {url} failed: {last_err}") from last_err


def http_download_file(url: str, dest: Path, timeout: int = 60, retries: int = 4) -> None:
    """Download a binary file atomically via a temporary part file."""
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    curl_bin = _find_curl()
    last_err: Exception | None = None
    for attempt in range(retries + 1):
        try:
            if curl_bin:
                subprocess.run(
                    [
                        curl_bin,
                        "-sS",
                        "-L",
                        "--fail",
                        "--max-time",
                        str(timeout),
                        "-A",
                        USER_AGENT,
                        "-o",
                        str(tmp),
                        url,
                    ],
                    capture_output=True,
                    check=True,
                )
            else:
                req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
                with urllib.request.urlopen(req, timeout=timeout) as resp, tmp.open("wb") as out:
                    shutil.copyfileobj(resp, out)
            tmp.replace(dest)
            return
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            if tmp.exists():
                tmp.unlink(missing_ok=True)
            if attempt < retries:
                time.sleep(_retry_delay(attempt))
    raise RuntimeError(f"Download {url} failed: {last_err}") from last_err


def http_fetch_range(
    url: str,
    start: int,
    end: int,
    timeout: int = 30,
    retries: int = 4,
) -> bytes:
    """Fetch inclusive byte range [start, end] via HTTP Range requests."""
    if start < 0 or end < start:
        raise ValueError(f"Invalid byte range [{start}, {end}]")
    expected_len = end - start + 1
    curl_bin = _find_curl()
    last_err: Exception | None = None
    for attempt in range(retries + 1):
        try:
            if curl_bin:
                proc = subprocess.run(
                    [
                        curl_bin,
                        "-sS",
                        "-L",
                        "--fail",
                        "--max-time",
                        str(timeout),
                        "-A",
                        USER_AGENT,
                        "-r",
                        f"{start}-{end}",
                        url,
                    ],
                    capture_output=True,
                    check=True,
                )
                data = proc.stdout
            else:
                req = urllib.request.Request(
                    url,
                    headers={"User-Agent": USER_AGENT, "Range": f"bytes={start}-{end}"},
                )
                with urllib.request.urlopen(req, timeout=timeout) as resp:
                    data = resp.read()
            if len(data) != expected_len:
                raise RuntimeError(
                    f"Range [{start}, {end}] expected {expected_len} bytes, got {len(data)}"
                )
            return data
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            if attempt < retries:
                time.sleep(_retry_delay(attempt))
    raise RuntimeError(f"Range GET {url} [{start}-{end}] failed: {last_err}") from last_err


class RemoteRangeFile:
    """Seekable read-only file-like adapter over HTTP Range requests with interval caching."""

    def __init__(
        self,
        size: int,
        fetch_range: Callable[[int, int], bytes],
        prefetch_bytes: int = 65536,
        max_cache_bytes: int = 16 * 1024 * 1024,
    ) -> None:
        self._size = size
        self._fetch_range = fetch_range
        self._prefetch_bytes = prefetch_bytes
        self._max_cache_bytes = max_cache_bytes
        self._pos = 0
        self._closed = False
        self._cache: list[tuple[int, int, bytes]] = []
        self._cached_bytes = 0

    def seekable(self) -> bool:
        return True

    def readable(self) -> bool:
        return True

    def writable(self) -> bool:
        return False

    def tell(self) -> int:
        return self._pos

    def close(self) -> None:
        self._closed = True
        self._cache.clear()
        self._cached_bytes = 0

    def seek(self, offset: int, whence: int = io.SEEK_SET) -> int:
        if whence == io.SEEK_SET:
            new_pos = offset
        elif whence == io.SEEK_CUR:
            new_pos = self._pos + offset
        elif whence == io.SEEK_END:
            new_pos = self._size + offset
        else:
            raise ValueError(f"Unsupported whence: {whence}")
        if new_pos < 0:
            raise ValueError(f"Negative seek position: {new_pos}")
        self._pos = new_pos
        return self._pos

    def _lookup_cache(self, start: int, end: int) -> bytes | None:
        for c_start, c_end, data in self._cache:
            if c_start <= start and end <= c_end:
                return data[start - c_start : end - c_start]
        return None

    def _store_cache(self, start: int, end: int, data: bytes) -> None:
        while self._cache and self._cached_bytes + len(data) > self._max_cache_bytes:
            _, _, evicted = self._cache.pop(0)
            self._cached_bytes -= len(evicted)
        self._cache.append((start, end, data))
        self._cached_bytes += len(data)

    def read(self, size: int | None = -1) -> bytes:
        if self._closed:
            raise ValueError("I/O operation on closed file")
        if self._pos >= self._size or size == 0:
            return b""
        end = self._size if size is None or size < 0 else min(self._size, self._pos + size)
        if end <= self._pos:
            return b""

        cached = self._lookup_cache(self._pos, end)
        if cached is not None:
            self._pos = end
            return cached

        if self._size - self._pos <= self._prefetch_bytes:
            req_start = max(0, self._size - self._prefetch_bytes)
            req_end = self._size - 1
        else:
            req_start = self._pos
            req_end = min(self._size - 1, max(end - 1, self._pos + self._prefetch_bytes - 1))

        data = self._fetch_range(req_start, req_end)
        self._store_cache(req_start, req_end + 1, data)
        chunk = data[self._pos - req_start : end - req_start]
        self._pos = end
        return chunk


def search_modpacks(
    loader: str = "neoforge",
    limit: int = 100,
    min_mc_version: str | None = None,
    mc_version: str | None = None,
    cache_dir: Path | None = None,
) -> list[dict[str, Any]]:
    """Query Modrinth API v2 for top downloaded modpacks matching loader and version filters."""
    if cache_dir is not None:
        if mc_version:
            cache_name = f"search_{loader}_mc{mc_version}_top{limit}.json"
        elif min_mc_version:
            cache_name = f"search_{loader}_min{min_mc_version}_top{limit}.json"
        else:
            cache_name = f"search_top{limit}.json" if loader == "neoforge" else f"search_{loader}_top{limit}.json"
        cache_file = cache_dir / cache_name
        if cache_file.is_file():
            cached = json.loads(cache_file.read_text(encoding="utf-8"))
            if isinstance(cached, list) and len(cached) >= limit:
                return cached[:limit]
    else:
        cache_name = ""

    facet_list: list[list[str]] = [["project_type:modpack"], [f"categories:{loader}"]]
    if mc_version:
        facet_list.append([f"versions:{mc_version}"])
    facets = urllib.parse.quote(json.dumps(facet_list))

    hits: list[dict[str, Any]] = []
    offset = 0
    while len(hits) < limit:
        batch = 100 if min_mc_version else min(100, limit - len(hits))
        url = f"{MODRINTH_API}/search?facets={facets}&index=downloads&limit={batch}&offset={offset}"
        data = http_get_json(url)
        page_hits = data.get("hits", [])
        if not page_hits:
            break
        for hit in page_hits:
            if min_mc_version and not any(
                is_mc_version_at_least(str(v), min_mc_version)
                for v in hit.get("versions", [])
            ):
                continue
            hits.append(hit)
            if len(hits) >= limit:
                break
        offset += len(page_hits)
        if len(page_hits) < batch:
            break
        time.sleep(0.15)

    hits = hits[:limit]
    if cache_dir is not None:
        cache_dir.mkdir(parents=True, exist_ok=True)
        (cache_dir / cache_name).write_text(
            json.dumps(hits, ensure_ascii=False, indent=2),
            encoding="utf-8",
        )
    return hits


def search_neoforge_modpacks(limit: int = 100, cache_dir: Path | None = None) -> list[dict[str, Any]]:
    """Backward-compatible wrapper querying top NeoForge modpacks."""
    return search_modpacks(loader="neoforge", limit=limit, cache_dir=cache_dir)


def _select_mrpack_file(files: list[dict[str, Any]]) -> dict[str, Any] | None:
    mrpacks = [f for f in files if str(f.get("filename", "")).lower().endswith(".mrpack")]
    if not mrpacks:
        return None
    for f in mrpacks:
        if f.get("primary"):
            return f
    return mrpacks[0]


def fetch_latest_loader_version(
    project_id: str,
    loader: str,
    cache_dir: Path,
    min_mc_version: str | None = None,
    mc_version: str | None = None,
) -> dict[str, Any] | None:
    """Return newest loader version metadata containing a .mrpack file, using disk cache."""
    versions_dir = cache_dir / "versions"
    versions_dir.mkdir(parents=True, exist_ok=True)
    cache_file = versions_dir / (f"{project_id}_{mc_version}.json" if mc_version else f"{project_id}.json")

    if cache_file.is_file():
        versions = json.loads(cache_file.read_text(encoding="utf-8"))
    else:
        loaders = urllib.parse.quote(json.dumps([loader]))
        url = f"{MODRINTH_API}/project/{project_id}/version?loaders={loaders}"
        if mc_version:
            gv_param = urllib.parse.quote(json.dumps([mc_version]))
            url += f"&game_versions={gv_param}"
        versions = http_get_json(url)
        cache_file.write_text(json.dumps(versions, ensure_ascii=False), encoding="utf-8")
        time.sleep(0.12)

    if not isinstance(versions, list):
        return None

    sorted_versions = sorted(
        versions,
        key=lambda v: str(v.get("date_published", "")),
        reverse=True,
    )
    for ver in sorted_versions:
        gvs = [str(gv) for gv in ver.get("game_versions", [])]
        if mc_version and mc_version not in gvs:
            continue
        if min_mc_version and not any(is_mc_version_at_least(gv, min_mc_version) for gv in gvs):
            continue
        mrpack_file = _select_mrpack_file(ver.get("files", []))
        if mrpack_file is not None:
            return {
                "version_id": ver.get("id"),
                "version_number": ver.get("version_number"),
                "game_versions": ver.get("game_versions", []),
                "file_url": mrpack_file.get("url"),
                "file_size": int(mrpack_file.get("size") or 0),
                "filename": mrpack_file.get("filename"),
            }
    return None


def fetch_latest_neoforge_version(project_id: str, cache_dir: Path) -> dict[str, Any] | None:
    """Backward-compatible wrapper fetching newest NeoForge version."""
    return fetch_latest_loader_version(project_id, loader="neoforge", cache_dir=cache_dir)


def _classify_override_file(zip_entry_name: str) -> str | None:
    for kind, pattern in KEY_OVERRIDE_PATTERNS:
        if pattern.match(zip_entry_name):
            return kind
    return None


def _parse_key_override_text(
    text: str,
    source_file: str,
) -> tuple[dict[str, dict[str, Any]], list[str], list[str]]:
    entries: dict[str, dict[str, Any]] = {}
    unparsed: list[str] = []
    extra_modifier_lines: list[str] = []
    for raw_line in text.splitlines():
        line = raw_line.strip()
        if line.startswith(("key_modifiers_", "amecs", "nmuk")):
            extra_modifier_lines.append(line)
            continue
        if not line.startswith("key_"):
            continue
        m = KEY_LINE_RE.match(line)
        if not m:
            unparsed.append(line)
            continue
        kid, bound_key, raw_mod = m.group(1), m.group(2), m.group(3)
        modifier = raw_mod.strip() if raw_mod and raw_mod.strip() else "NONE"
        entries[kid] = {
            "id": kid,
            "boundKey": bound_key,
            "boundModifier": modifier,
            "sourceFile": source_file,
        }
    return entries, unparsed, extra_modifier_lines


def inspect_mrpack_zip(zf: zipfile.ZipFile) -> dict[str, Any]:
    """Inspect an open .mrpack ZipFile for index metadata, keybind overrides, and configs."""
    mc_version: str | None = None
    neoforge_version: str | None = None
    forge_version: str | None = None
    fabric_version: str | None = None
    loader_dependencies: dict[str, str] = {}
    mod_file_count = 0
    override_mechanisms: set[str] = set()
    key_override_files: list[str] = []
    keybind_tools: set[str] = set()
    merged_entries: dict[str, dict[str, Any]] = {}
    unparsed_lines: list[str] = []
    extra_modifier_lines: list[str] = []

    names = zf.namelist()
    if "modrinth.index.json" in names:
        idx = json.loads(zf.read("modrinth.index.json").decode("utf-8", errors="replace"))
        deps = idx.get("dependencies", {}) or {}
        mc_version = deps.get("minecraft")
        neoforge_version = deps.get("neoforge")
        forge_version = deps.get("forge")
        fabric_version = deps.get("fabric-loader")
        loader_dependencies = {str(k): str(v) for k, v in deps.items() if k != "minecraft"}
        mod_file_count = sum(
            1 for f in idx.get("files", []) if str(f.get("path", "")).startswith("mods/")
        )

    # Sort so base options.txt is processed first, then defaultoptions, then yosbr
    priority = {"options.txt": 0, "defaultoptions": 1, "yosbr": 2}
    candidate_files: list[tuple[int, str, str]] = []
    for name in names:
        lower = name.lower()
        if lower.startswith("overrides/") or lower.startswith("client-overrides/"):
            for kw in KEYBIND_TOOL_KEYWORDS:
                if kw in lower:
                    keybind_tools.add(kw)
            kind = _classify_override_file(name)
            if kind is not None:
                candidate_files.append((priority[kind], kind, name))

    for _, kind, zip_name in sorted(candidate_files):
        override_mechanisms.add(kind)
        key_override_files.append(zip_name)
        text = zf.read(zip_name).decode("utf-8", errors="replace")
        parsed, bad, extra = _parse_key_override_text(text, zip_name)
        merged_entries.update(parsed)
        unparsed_lines.extend(bad)
        extra_modifier_lines.extend(extra)

    modifier_counts: Counter[str] = Counter()
    pair_counts: Counter[tuple[str, str]] = Counter()
    unbound_keys = 0
    for entry in merged_entries.values():
        modifier_counts[entry["boundModifier"]] += 1
        if entry["boundKey"] == "key.keyboard.unknown":
            unbound_keys += 1
        elif not _is_f3_debug_key(entry["id"]):
            pair_counts[(entry["boundKey"], entry["boundModifier"])] += 1

    conflict_pairs_count = sum(1 for cnt in pair_counts.values() if cnt > 1)
    return {
        "mc_version": mc_version,
        "neoforge_version": neoforge_version,
        "forge_version": forge_version,
        "fabric_version": fabric_version,
        "loader_dependencies": loader_dependencies,
        "mod_file_count": mod_file_count,
        "override_mechanisms": sorted(override_mechanisms),
        "key_override_files": key_override_files,
        "keybind_configs_found": sorted(keybind_tools),
        "total_keys": len(merged_entries),
        "bound_keys": len(merged_entries) - unbound_keys,
        "unbound_keys": unbound_keys,
        "modifier_counts": dict(modifier_counts),
        "conflict_pairs_count": conflict_pairs_count,
        "unparsed_lines": unparsed_lines,
        "extra_modifier_lines": extra_modifier_lines,
        "entries": merged_entries,
    }


def inspect_mrpack(mrpack_path: Path) -> dict[str, Any]:
    """Inspect a local .mrpack archive on disk."""
    with zipfile.ZipFile(mrpack_path, "r") as zf:
        return inspect_mrpack_zip(zf)


def inspect_remote_mrpack(url: str, file_size: int) -> dict[str, Any]:
    """Inspect a remote .mrpack archive over HTTP Range requests without full download."""
    rf = RemoteRangeFile(file_size, lambda s, e: http_fetch_range(url, s, e))
    try:
        with zipfile.ZipFile(rf, "r") as zf:
            return inspect_mrpack_zip(zf)
    finally:
        rf.close()


def _is_vanilla_key(key_id: str) -> bool:
    return key_id.startswith(VANILLA_KEY_PREFIXES)


def _is_f3_debug_key(key_id: str) -> bool:
    return key_id.startswith("key.debug.")


def _compute_physical_key_stats(
    packs: list[dict[str, Any]],
    f3_debug_entries_excluded: int,
) -> dict[str, Any]:
    """Compute occupancy, contention, and free-supply stats for bare (NONE-modifier) keys."""
    packs_with_bound = 0
    total_entries: Counter[str] = Counter()
    vanilla_entries: Counter[str] = Counter()
    mod_entries: Counter[str] = Counter()
    mod_packs: Counter[str] = Counter()
    conflict_packs: Counter[str] = Counter()
    all_actions: defaultdict[str, Counter[str]] = defaultdict(Counter)
    mod_actions: defaultdict[str, Counter[str]] = defaultdict(Counter)

    for pack in packs:
        if pack.get("status") != "analyzed":
            continue
        entries = pack.get("entries", {}) or {}
        by_phys: defaultdict[str, list[str]] = defaultdict(list)
        by_phys_mod: set[str] = set()
        for kid, info in entries.items():
            bkey = info["boundKey"]
            if bkey == "key.keyboard.unknown" or info["boundModifier"] != "NONE":
                continue
            if _is_f3_debug_key(kid):
                continue
            by_phys[bkey].append(kid)
            total_entries[bkey] += 1
            all_actions[bkey][kid] += 1
            if _is_vanilla_key(kid):
                vanilla_entries[bkey] += 1
            else:
                mod_entries[bkey] += 1
                by_phys_mod.add(bkey)
                mod_actions[bkey][kid] += 1

        if by_phys:
            packs_with_bound += 1
        for bkey, kids in by_phys.items():
            if len(kids) > 1:
                conflict_packs[bkey] += 1
        for bkey in by_phys_mod:
            mod_packs[bkey] += 1

    top_contested = [
        {
            "boundKey": bkey,
            "mod_entries": cnt,
            "mod_packs": mod_packs[bkey],
            "conflict_packs": conflict_packs[bkey],
            "top_mod_actions": [{"id": k, "packs": c} for k, c in mod_actions[bkey].most_common(4)],
        }
        for bkey, cnt in mod_entries.most_common(20)
    ]

    core_breakdown = [
        {
            "boundKey": bkey,
            "total_entries": total_entries[bkey],
            "vanilla_entries": vanilla_entries[bkey],
            "mod_entries": mod_entries[bkey],
            "conflict_packs": conflict_packs[bkey],
            "top_actions": [{"id": k, "packs": c} for k, c in all_actions[bkey].most_common(5)],
        }
        for bkey in CORE_PHYSICAL_KEYS
    ]

    low_supply = [
        {
            "boundKey": bkey,
            "mod_entries": mod_entries[bkey],
            "total_entries": total_entries[bkey],
            "mod_packs": mod_packs[bkey],
        }
        for bkey in sorted(
            SUPPLY_CANDIDATE_KEYS,
            key=lambda k: (mod_entries[k], total_entries[k], k),
        )[:15]
    ]

    return {
        "f3_debug_entries_excluded": f3_debug_entries_excluded,
        "packs_with_bound_non_modifier_keys": packs_with_bound,
        "top_contested_mod_keys": top_contested,
        "core_physical_keys": core_breakdown,
        "low_contention_supply_keys": low_supply,
    }


def _aggregate_slice(packs: list[dict[str, Any]]) -> dict[str, Any]:
    status_counts: Counter[str] = Counter()
    inspection_mode_counts: Counter[str] = Counter()
    mc_versions: Counter[str] = Counter()
    mechanisms: Counter[str] = Counter()
    tool_configs: Counter[str] = Counter()
    modifier_dist: Counter[str] = Counter()

    packs_with_overrides = 0
    total_entries = 0
    total_unbound = 0
    unique_keys: set[str] = set()

    key_mentions: Counter[str] = Counter()
    key_unbound: Counter[str] = Counter()
    key_mod_bound: Counter[str] = Counter()
    residual_conflicts: Counter[tuple[str, str]] = Counter()
    f3_debug_entries_excluded = 0
    non_key_prefix: Counter[str] = Counter()
    colon_in_key_ids = 0
    scancode_count = 0
    scancode_samples: list[dict[str, str]] = []
    mouse_count = 0
    unexpected_modifiers: Counter[str] = Counter()
    unexpected_modifier_samples: list[dict[str, str]] = []
    unparsed_samples: list[str] = []
    extra_modifier_samples: list[str] = []
    extra_modifier_line_count = 0

    for pack in packs:
        status = pack.get("status", "unknown")
        status_counts[status] += 1

        mc_ver = pack.get("mc_version") or (pack.get("game_versions") or [None])[-1]
        if mc_ver:
            mc_versions[str(mc_ver)] += 1

        if status != "analyzed":
            continue

        mode = pack.get("inspection_mode")
        if mode:
            inspection_mode_counts[str(mode)] += 1

        for mech in pack.get("override_mechanisms", []):
            mechanisms[mech] += 1
        for tool in pack.get("keybind_configs_found", []):
            tool_configs[tool] += 1

        entries = pack.get("entries", {}) or {}
        if pack.get("key_override_files"):
            packs_with_overrides += 1

        unparsed_samples.extend(pack.get("unparsed_lines", []))
        extra_lines = pack.get("extra_modifier_lines", [])
        extra_modifier_line_count += len(extra_lines)
        for ex in extra_lines:
            if len(extra_modifier_samples) < 15:
                extra_modifier_samples.append(ex)

        pack_pairs: defaultdict[tuple[str, str], list[str]] = defaultdict(list)
        for kid, info in entries.items():
            unique_keys.add(kid)
            total_entries += 1
            key_mentions[kid] += 1
            bkey = info["boundKey"]
            bmod = info["boundModifier"]
            modifier_dist[bmod] += 1

            if bmod not in ("NONE", "SHIFT", "CONTROL", "ALT"):
                unexpected_modifiers[bmod] += 1
                if len(unexpected_modifier_samples) < 10:
                    unexpected_modifier_samples.append(
                        {"id": kid, "boundKey": bkey, "boundModifier": bmod}
                    )
            if ":" in kid:
                colon_in_key_ids += 1
            if not kid.startswith("key."):
                non_key_prefix[kid.split(".")[0]] += 1
            if bkey.startswith("scancode."):
                scancode_count += 1
                if len(scancode_samples) < 10:
                    scancode_samples.append({"id": kid, "boundKey": bkey, "boundModifier": bmod})
            if bkey.startswith("key.mouse."):
                mouse_count += 1

            if bkey == "key.keyboard.unknown":
                total_unbound += 1
                key_unbound[kid] += 1
            else:
                if _is_f3_debug_key(kid):
                    f3_debug_entries_excluded += 1
                else:
                    pack_pairs[(bkey, bmod)].append(kid)
                if bmod != "NONE":
                    key_mod_bound[kid] += 1

        for pair, who in pack_pairs.items():
            if len(who) > 1:
                residual_conflicts[pair] += 1

    analyzed_count = status_counts.get("analyzed", 0)
    top_unbound = []
    for kid, ub_cnt in key_unbound.most_common(25):
        mentions = key_mentions[kid]
        top_unbound.append(
            {
                "id": kid,
                "unbound_packs": ub_cnt,
                "total_packs": mentions,
                "unbound_rate": round(ub_cnt / mentions, 4) if mentions else 0.0,
            }
        )

    top_non_vanilla = [
        {"id": kid, "packs": cnt, "unbound_packs": key_unbound[kid]}
        for kid, cnt in key_mentions.most_common()
        if not _is_vanilla_key(kid)
    ][:25]

    return {
        "pack_count": len(packs),
        "status_counts": dict(status_counts),
        "inspection_mode_counts": dict(inspection_mode_counts),
        "mc_version_counts": dict(mc_versions.most_common()),
        "packs_with_key_overrides": packs_with_overrides,
        "packs_with_key_overrides_rate": round(packs_with_overrides / analyzed_count, 4)
        if analyzed_count
        else 0.0,
        "override_mechanism_counts": dict(mechanisms.most_common()),
        "keybind_tool_config_counts": dict(tool_configs.most_common()),
        "unique_keys_seen": len(unique_keys),
        "total_key_entries": total_entries,
        "total_unbound_entries": total_unbound,
        "modifier_distribution": dict(modifier_dist),
        "top_unbound_keys": top_unbound,
        "top_modifier_bound_keys": [
            {"id": kid, "modifier_bound_packs": cnt, "total_packs": key_mentions[kid]}
            for kid, cnt in key_mod_bound.most_common(15)
        ],
        "top_most_mentioned_non_vanilla_keys": top_non_vanilla,
        "top_residual_conflict_pairs": [
            {"boundKey": pair[0], "boundModifier": pair[1], "pack_count": cnt}
            for pair, cnt in residual_conflicts.most_common(15)
        ],
        "physical_key_stats": _compute_physical_key_stats(packs, f3_debug_entries_excluded),
        "key_id_format_stats": {
            "non_key_prefix_entries": sum(non_key_prefix.values()),
            "top_non_key_prefixes": dict(non_key_prefix.most_common(15)),
            "colon_in_key_ids": colon_in_key_ids,
            "scancode_entries": scancode_count,
            "scancode_samples": scancode_samples,
            "mouse_entries": mouse_count,
            "unparsed_line_count": len(unparsed_samples),
            "unparsed_samples": unparsed_samples[:10],
            "extra_modifier_line_count": extra_modifier_line_count,
            "extra_modifier_samples": extra_modifier_samples,
            "unexpected_modifiers": dict(unexpected_modifiers),
            "unexpected_modifier_samples": unexpected_modifier_samples,
        },
    }


def aggregate_corpus(
    pack_results: list[dict[str, Any]],
    cutoffs: tuple[int, ...] = (50, 100),
) -> dict[str, Any]:
    """Aggregate per-pack inspection results at multiple Top-K rank cutoffs."""
    return {
        f"top_{k}": _aggregate_slice(pack_results[:k])
        for k in cutoffs
        if k > 0
    }


def _process_single_hit(
    rank: int,
    hit: dict[str, Any],
    cache_dir: Path,
    max_size_bytes: int,
    loader: str = "neoforge",
    min_mc_version: str | None = None,
    mc_version: str | None = None,
) -> dict[str, Any]:
    project_id = hit["project_id"]
    slug = hit["slug"]
    base_info: dict[str, Any] = {
        "rank": rank,
        "project_id": project_id,
        "slug": slug,
        "title": hit.get("title"),
        "downloads": hit.get("downloads", 0),
    }
    try:
        ver_info = fetch_latest_loader_version(
            project_id,
            loader=loader,
            cache_dir=cache_dir,
            min_mc_version=min_mc_version,
            mc_version=mc_version,
        )
        if ver_info is None:
            return {**base_info, "status": f"no_{loader}_mrpack"}

        base_info.update(
            {
                "version_id": ver_info["version_id"],
                "version_number": ver_info["version_number"],
                "game_versions": ver_info["game_versions"],
                "file_size": ver_info["file_size"],
                "filename": ver_info["filename"],
            }
        )

        inspections_dir = cache_dir / "inspections"
        inspections_dir.mkdir(parents=True, exist_ok=True)
        inspection_cache = inspections_dir / f"{slug}_{ver_info['version_id']}.json"
        if inspection_cache.is_file():
            cached = json.loads(inspection_cache.read_text(encoding="utf-8"))
            return {**base_info, **cached}

        if ver_info["file_size"] > max_size_bytes:
            inspection = inspect_remote_mrpack(ver_info["file_url"], ver_info["file_size"])
            result_payload = {"status": "analyzed", "inspection_mode": "http_range", **inspection}
        else:
            mrpack_path = cache_dir / "mrpacks" / f"{slug}_{ver_info['version_id']}.mrpack"
            if not mrpack_path.is_file():
                http_download_file(ver_info["file_url"], mrpack_path)
                time.sleep(0.15)
            inspection = inspect_mrpack(mrpack_path)
            result_payload = {"status": "analyzed", "inspection_mode": "local_file", **inspection}

        inspection_cache.write_text(
            json.dumps(result_payload, ensure_ascii=False),
            encoding="utf-8",
        )
        return {**base_info, **result_payload}
    except Exception as exc:  # noqa: BLE001
        return {**base_info, "status": "error", "error": str(exc)}


def _print_summary(report: dict[str, Any]) -> None:
    for label, stats in report.items():
        print(f"\n=== {label.upper()} (packs={stats['pack_count']}) ===")
        print(f"Status: {stats['status_counts']} | modes={stats['inspection_mode_counts']}")
        print(f"MC versions: {stats['mc_version_counts']}")
        print(
            f"Packs with key overrides: {stats['packs_with_key_overrides']} "
            f"({stats['packs_with_key_overrides_rate'] * 100:.1f}% of analyzed) | "
            f"mechanisms={stats['override_mechanism_counts']}"
        )
        print(f"Keybind tool configs: {stats['keybind_tool_config_counts']}")
        print(
            f"Unique keys={stats['unique_keys_seen']}, total_entries={stats['total_key_entries']}, "
            f"unbound={stats['total_unbound_entries']}, modifiers={stats['modifier_distribution']}"
        )
        print(f"Format stats: {stats['key_id_format_stats']}")
        print("Top 10 unbound keys:")
        for item in stats["top_unbound_keys"][:10]:
            print(
                f"  {item['id']}: {item['unbound_packs']}/{item['total_packs']} "
                f"({item['unbound_rate'] * 100:.1f}%)"
            )
        print("Top 10 non-vanilla keys in overrides:")
        for item in stats["top_most_mentioned_non_vanilla_keys"][:10]:
            print(
                f"  {item['id']}: packs={item['packs']} (unbound={item['unbound_packs']})"
            )
        pstats = stats.get("physical_key_stats", {})
        print(
            f"Physical key stats (f3_debug_excluded={pstats.get('f3_debug_entries_excluded', 0)}):"
        )
        for item in pstats.get("top_contested_mod_keys", [])[:10]:
            print(
                f"  {item['boundKey']}: mod_entries={item['mod_entries']} "
                f"mod_packs={item['mod_packs']} conflict_packs={item['conflict_packs']}"
            )
        print("Low-contention supply keys:")
        for item in pstats.get("low_contention_supply_keys", [])[:8]:
            print(
                f"  {item['boundKey']}: mod_entries={item['mod_entries']} "
                f"total_entries={item['total_entries']}"
            )


def fetch_and_analyze_modpacks(
    loader: str = "neoforge",
    limit: int = 100,
    min_mc_version: str | None = None,
    mc_version: str | None = None,
    max_size_mb: int = 50,
    cache_dir: Path = Path("analyzer-lab/data/modrinth_neoforge"),
    cutoffs: tuple[int, ...] = (50, 100),
    max_workers: int = 8,
) -> dict[str, Any]:
    """Fetch top modpacks for a loader from Modrinth, inspect .mrpack archives, and export summary."""
    cache_dir = Path(cache_dir)
    cache_dir.mkdir(parents=True, exist_ok=True)
    hits = search_modpacks(
        loader=loader,
        limit=limit,
        min_mc_version=min_mc_version,
        mc_version=mc_version,
        cache_dir=cache_dir,
    )
    max_size_bytes = max_size_mb * 1024 * 1024

    results_by_rank: dict[int, dict[str, Any]] = {}
    with ThreadPoolExecutor(max_workers=max_workers) as pool:
        futures = {
            pool.submit(
                _process_single_hit,
                idx + 1,
                hit,
                cache_dir,
                max_size_bytes,
                loader,
                min_mc_version,
                mc_version,
            ): idx + 1
            for idx, hit in enumerate(hits)
        }
        for fut in as_completed(futures):
            rank = futures[fut]
            results_by_rank[rank] = fut.result()

    pack_results = [results_by_rank[r] for r in sorted(results_by_rank)]
    summary = aggregate_corpus(pack_results, cutoffs=cutoffs)

    slim_packs = [
        {k: v for k, v in p.items() if k != "entries"}
        for p in pack_results
    ]
    output = {"cutoffs": summary, "packs": slim_packs}
    (cache_dir / "summary.json").write_text(
        json.dumps(output, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    _print_summary(summary)
    return output


def _compute_marginal_curve(pack_results: list[dict[str, Any]], cache_dir: Path, step: int = 50) -> list[dict[str, Any]]:
    """Compute cumulative unique key discovery curve every `step` ranks."""
    seen: set[str] = set()
    curve: list[dict[str, Any]] = []
    insp_dir = cache_dir / "inspections"
    for idx, pack in enumerate(pack_results, 1):
        if pack.get("status") == "analyzed":
            entries = pack.get("entries")
            if entries is None:
                insp_path = insp_dir / f"{pack['slug']}_{pack['version_id']}.json"
                if insp_path.is_file():
                    entries = json.loads(insp_path.read_text(encoding="utf-8")).get("entries", {})
            if entries:
                seen.update(entries.keys())
        if idx % step == 0 or idx == len(pack_results):
            curve.append(
                {
                    "rank": idx,
                    "downloads": pack.get("downloads", 0),
                    "cumulative_unique_keys": len(seen),
                }
            )
    return curve


def _collect_stratum_keys(pack_results: list[dict[str, Any]], cache_dir: Path) -> set[str]:
    keys: set[str] = set()
    insp_dir = cache_dir / "inspections"
    for pack in pack_results:
        if pack.get("status") != "analyzed":
            continue
        insp_path = insp_dir / f"{pack['slug']}_{pack['version_id']}.json"
        if insp_path.is_file():
            entries = json.loads(insp_path.read_text(encoding="utf-8")).get("entries", {})
            keys.update(entries.keys())
    return keys


def run_stratified_audit(
    strata: list[tuple[str, str, int, tuple[int, ...]]],
    base_cache_dir: Path = Path("analyzer-lab/data/modrinth_strata"),
    max_size_mb: int = 2,
    max_workers: int = 8,
) -> dict[str, Any]:
    """Run multi-stratum (loader, mc_version, limit) audits and compute cross-stratum overlap."""
    base_cache_dir = Path(base_cache_dir)
    base_cache_dir.mkdir(parents=True, exist_ok=True)
    strata_reports: dict[str, Any] = {}
    stratum_key_sets: dict[str, set[str]] = {}

    for loader, mc_version, limit, cutoffs in strata:
        label = f"{loader}_{mc_version}"
        stratum_dir = base_cache_dir / label
        print(f"\n==================== STRATUM {label} (limit={limit}) ====================")
        res = fetch_and_analyze_modpacks(
            loader=loader,
            limit=limit,
            mc_version=mc_version,
            max_size_mb=max_size_mb,
            cache_dir=stratum_dir,
            cutoffs=cutoffs,
            max_workers=max_workers,
        )
        # Retry once if transient network errors occurred (non-corrupt ZIP)
        transient_errors = [
            p for p in res["packs"]
            if p.get("status") == "error"
            and "zip bomb" not in str(p.get("error", "")).lower()
            and "badzipfile" not in str(p.get("error", "")).lower()
        ]
        if transient_errors:
            print(f"Retrying {len(transient_errors)} transient errors in {label}...")
            res = fetch_and_analyze_modpacks(
                loader=loader,
                limit=limit,
                mc_version=mc_version,
                max_size_mb=max_size_mb,
                cache_dir=stratum_dir,
                cutoffs=cutoffs,
                max_workers=max_workers,
            )

        curve = _compute_marginal_curve(res["packs"], stratum_dir, step=50)
        stratum_key_sets[label] = _collect_stratum_keys(res["packs"], stratum_dir)
        strata_reports[label] = {
            "loader": loader,
            "mc_version": mc_version,
            "limit": limit,
            "cutoffs": res["cutoffs"],
            "marginal_discovery_curve": curve,
            "unique_keys_count": len(stratum_key_sets[label]),
        }

    overlap_matrix: dict[str, dict[str, Any]] = {}
    for src_label, src_keys in stratum_key_sets.items():
        row: dict[str, Any] = {}
        for dst_label, dst_keys in stratum_key_sets.items():
            shared = len(src_keys & dst_keys)
            row[dst_label] = {
                "shared": shared,
                "pct_of_row": round(shared / len(src_keys), 4) if src_keys else 0.0,
            }
        overlap_matrix[src_label] = row

    combined = {
        "strata": strata_reports,
        "cross_stratum_overlap": overlap_matrix,
    }
    (base_cache_dir / "combined_summary.json").write_text(
        json.dumps(combined, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    return combined


def fetch_and_analyze_neoforge(
    limit: int = 100,
    max_size_mb: int = 50,
    cache_dir: Path = Path("analyzer-lab/data/modrinth_neoforge"),
    cutoffs: tuple[int, ...] = (50, 100),
    max_workers: int = 4,
) -> dict[str, Any]:
    """Backward-compatible wrapper for NeoForge modpack audits."""
    return fetch_and_analyze_modpacks(
        loader="neoforge",
        limit=limit,
        min_mc_version=None,
        max_size_mb=max_size_mb,
        cache_dir=cache_dir,
        cutoffs=cutoffs,
        max_workers=max_workers,
    )
