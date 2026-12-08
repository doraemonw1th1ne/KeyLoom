"""CLI entrypoint for KeyLoom: Analyzer Lab."""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Sequence

from keyloom_lab import __version__
from keyloom_lab.corpus.modrinth import fetch_and_analyze_neoforge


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
        help="Fetch and audit top NeoForge .mrpack archives from Modrinth API v2.",
    )
    audit_parser.add_argument("--limit", type=int, default=100, help="Number of top modpacks to query.")
    audit_parser.add_argument(
        "--max-size-mb",
        type=int,
        default=50,
        help="Skip .mrpack archives larger than this size in MB.",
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
        help="Comma-separated Top-K cutoffs to summarize (e.g. 50,100).",
    )
    return parser


def main(argv: Sequence[str] | None = None) -> int:
    """Run the KeyLoom: Analyzer Lab CLI."""
    parser = build_parser()
    args = parser.parse_args(argv)
    if args.command == "modrinth-audit":
        cutoffs = tuple(int(x.strip()) for x in args.cutoffs.split(",") if x.strip())
        fetch_and_analyze_neoforge(
            limit=args.limit,
            max_size_mb=args.max_size_mb,
            cache_dir=args.cache_dir,
            cutoffs=cutoffs,
        )
        return 0

    parser.print_help()
    return 0
