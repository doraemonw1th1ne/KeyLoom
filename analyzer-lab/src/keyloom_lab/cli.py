"""Minimal CLI entrypoint for KeyLoom: Analyzer Lab."""

from __future__ import annotations

import argparse
from typing import Sequence

from keyloom_lab import __version__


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
    return parser


def main(argv: Sequence[str] | None = None) -> int:
    """Run the KeyLoom: Analyzer Lab CLI."""
    parser = build_parser()
    parser.parse_args(argv)
    parser.print_help()
    return 0
