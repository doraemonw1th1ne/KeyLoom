"""Static modpack corpus fetchers and analyzers for KeyLoom: Analyzer Lab."""

from keyloom_lab.corpus.modrinth import (
    RemoteRangeFile,
    aggregate_corpus,
    fetch_and_analyze_modpacks,
    fetch_and_analyze_neoforge,
    inspect_mrpack,
    inspect_mrpack_zip,
    inspect_remote_mrpack,
    is_mc_version_at_least,
    parse_mc_version,
    run_stratified_audit,
)

__all__ = [
    "RemoteRangeFile",
    "aggregate_corpus",
    "fetch_and_analyze_modpacks",
    "fetch_and_analyze_neoforge",
    "inspect_mrpack",
    "inspect_mrpack_zip",
    "inspect_remote_mrpack",
    "is_mc_version_at_least",
    "parse_mc_version",
    "run_stratified_audit",
]
