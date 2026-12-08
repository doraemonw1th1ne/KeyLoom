"""CLI entrypoint for KeyLoom: Analyzer Lab."""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Sequence

from keyloom_lab import __version__
from keyloom_lab.corpus.modrinth import fetch_and_analyze_modpacks, run_stratified_audit


def _parse_strata_spec(spec: str) -> list[tuple[str, str, int, tuple[int, ...]]]:
    """Parse 'loader:mc_version:limit,...' into stratified audit specifications."""
    strata: list[tuple[str, str, int, tuple[int, ...]]] = []
    for raw in spec.split(","):
        item = raw.strip()
        if not item:
            continue
        parts = item.split(":")
        if len(parts) != 3:
            raise ValueError(f"Invalid stratum spec {item!r}; expected loader:mc_version:limit")
        loader, mc_ver, limit_str = parts
        limit = int(limit_str)
        cutoffs = tuple(c for c in (50, 100, 150, 200, 300, 400, 450, 500) if c < limit) + (limit,)
        strata.append((loader.strip(), mc_ver.strip(), limit, cutoffs))
    return strata


def build_parser() -> argparse.ArgumentParser:
    """Create the CLI argument parser."""
    parser = argparse.ArgumentParser(
        prog="keyloom-lab",
        description="KeyLoom: Analyzer Lab — offline keybind slice analysis & prior export.",
    )
    parser.add_argument(
        "--version",
        action="version",
        version=f"keyloom-analyzer-lab {__version__}",
    )

    subparsers = parser.add_subparsers(dest="command")
    audit_parser = subparsers.add_parser(
        "modrinth-audit",
        help="Fetch and audit top .mrpack archives from Modrinth API v2.",
    )
    audit_parser.add_argument(
        "--loader",
        type=str,
        default="neoforge",
        choices=["neoforge", "forge", "fabric", "quilt"],
        help="Mod loader category to query on Modrinth.",
    )
    audit_parser.add_argument(
        "--min-mc-version",
        type=str,
        default=None,
        help="Minimum Minecraft release version filter (e.g. 1.16.5).",
    )
    audit_parser.add_argument(
        "--mc-version",
        type=str,
        default=None,
        help="Exact Minecraft release version filter (e.g. 1.20.1).",
    )
    audit_parser.add_argument("--limit", type=int, default=100, help="Number of top modpacks to query.")
    audit_parser.add_argument(
        "--max-size-mb",
        type=int,
        default=50,
        help="Inspect .mrpack archives larger than this size in MB via HTTP Range.",
    )
    audit_parser.add_argument(
        "--cache-dir",
        type=Path,
        default=Path("analyzer-lab/data/modrinth_neoforge"),
        help="Local cache and output directory (gitignored).",
    )
    audit_parser.add_argument(
        "--cutoffs",
        type=str,
        default="50,100",
        help="Comma-separated Top-K cutoffs to summarize (e.g. 50,100,200).",
    )
    audit_parser.add_argument("--workers", type=int, default=8, help="Concurrent worker threads.")

    strat_parser = subparsers.add_parser(
        "stratified-audit",
        help="Run multi-stratum loader:mc_version:limit audits and compute cross-stratum overlap.",
    )
    strat_parser.add_argument(
        "--strata",
        type=str,
        required=True,
        help="Comma-separated loader:mc_version:limit specs.",
    )
    strat_parser.add_argument(
        "--max-size-mb",
        type=int,
        default=2,
        help="Inspect .mrpack archives larger than this size in MB via HTTP Range.",
    )
    strat_parser.add_argument(
        "--cache-dir",
        type=Path,
        default=Path("analyzer-lab/data/modrinth_strata"),
        help="Base cache and output directory (gitignored).",
    )
    strat_parser.add_argument("--workers", type=int, default=8, help="Concurrent worker threads.")
    return parser


def main(argv: Sequence[str] | None = None) -> int:
    """Run the KeyLoom: Analyzer Lab CLI."""
    parser = build_parser()
    args = parser.parse_args(argv)
    if args.command == "modrinth-audit":
        cutoffs = tuple(int(x.strip()) for x in args.cutoffs.split(",") if x.strip())
        fetch_and_analyze_modpacks(
            loader=args.loader,
            limit=args.limit,
            min_mc_version=args.min_mc_version,
            mc_version=args.mc_version,
            max_size_mb=args.max_size_mb,
            cache_dir=args.cache_dir,
            cutoffs=cutoffs,
            max_workers=args.workers,
        )
        return 0
    if args.command == "stratified-audit":
        strata = _parse_strata_spec(args.strata)
        run_stratified_audit(
            strata=strata,
            base_cache_dir=args.cache_dir,
            max_size_mb=args.max_size_mb,
            max_workers=args.workers,
        )
        return 0

    parser.print_help()
    return 0
