#!/usr/bin/env python3
"""Control de los paquetes de despliegue de deploy/packages/ (DEPLOY_HANDOFF_PACKAGE_V2).

Para cada paquete:

- la copia del esquema (deploy/schema/) tiene la huella fijada en SOURCE.json;
- el paquete cumple el esquema (jsonschema, Draft 2020-12, con formatos);
- identity.repo es este repositorio y identity.commit_sha está en main;
- identity.package_sha256 es la huella canónica del paquete (el JSON con
  package_sha256 = null, claves ordenadas, sin espacios, UTF-8);
- cada migración existe en database.path en ese commit y su checksum es el
  sha256 de ese archivo;
- los huecos (un null o un marcador <...> donde el despliegue necesita un
  valor) son exactamente los que declara deploy/packages/expected_gaps.json;
  un paquete *-dev-* solo puede tener los huecos conocidos que ese archivo
  acepta con su motivo (hoy solo identity.chg: saly-main no tiene registro de
  CHG); cualquier otro hueco en dev falla.

Uso: python3 deploy/tools/check_packages.py [--self-test]
Sale con 0 si todo pasa y con 1 si algo falla. Una línea por comprobación.
"""
from __future__ import annotations

import copy
import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PACKAGES = ROOT / "deploy/packages"
SCHEMA_DIR = ROOT / "deploy/schema"
EXPECTED = PACKAGES / "expected_gaps.json"
REPO = "paulozterra/saly-main"
HOLE = re.compile(r"<[^<>]+>\Z")


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def canonical_sha256(package: dict) -> str:
    clone = copy.deepcopy(package)
    clone["identity"]["package_sha256"] = None
    text = json.dumps(clone, sort_keys=True, separators=(",", ":"), ensure_ascii=False)
    return sha256_bytes(text.encode("utf-8"))


def is_hole(value) -> bool:
    return value is None or (isinstance(value, str) and HOLE.fullmatch(value) is not None)


def holes(package: dict) -> list[str]:
    """Hole field names without indexes (units.build.dockerfile, runtime.health_path)."""
    found = []
    identity = package["identity"]
    for key in ("commit_sha", "pr", "chg", "merged_at", "package_sha256"):
        if is_hole(identity.get(key)):
            found.append(f"identity.{key}")
    runtime = package["runtime"]
    for unit in package["units"]:
        if is_hole(unit["build"].get("dockerfile")):
            found.append("units.build.dockerfile")
        if unit["name"] not in runtime:
            found.append("runtime")
    for spec in runtime.values():
        for key in ("port", "health_path"):
            if is_hole(spec.get(key)):
                found.append(f"runtime.{key}")
    database = package["database"]
    if database["migrations"] and not database.get("path"):
        found.append("database.path")
    for item in database["migrations"]:
        if is_hole(item.get("checksum")):
            found.append("database.migrations.checksum")
    for key in ("ci_run", "integration_tests"):
        if is_hole(package["quality"].get(key)):
            found.append(f"quality.{key}")
    return sorted(found)


def git(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(["git", "-C", str(ROOT), *args], capture_output=True)


def file_at(commit: str, path: str) -> bytes | None:
    done = git("show", f"{commit}:{path}")
    return done.stdout if done.returncode == 0 else None


def schema() -> dict:
    source = json.loads((SCHEMA_DIR / "SOURCE.json").read_text("utf-8"))
    data = (ROOT / source["file"]).read_bytes()
    actual = sha256_bytes(data)
    print(f"SCHEMA_SHA256:{actual}:PINNED:{source['sha256']}:SOURCE:{source['source_repo']}@{source['source_commit'][:12]}")
    if actual != source["sha256"]:
        raise SystemExit("SCHEMA_COPY_CHANGED")
    return json.loads(data)


def check(name: str, package: object, expected: list[str] | None, validator,
          accepted: dict[str, dict]) -> list[str]:
    problems = [f"SCHEMA:{'.'.join(map(str, e.absolute_path)) or '$'}:{e.validator}"
                for e in sorted(validator.iter_errors(package), key=lambda e: list(e.absolute_path))]
    if problems:
        return problems
    identity = package["identity"]
    if identity["repo"].lower() != REPO:
        problems.append(f"REPO_NOT_THIS:{identity['repo']}")
    commit = identity["commit_sha"]
    on_main = not is_hole(commit) and git("merge-base", "--is-ancestor", commit, "origin/main").returncode == 0
    if not is_hole(commit) and not on_main:
        problems.append(f"COMMIT_NOT_ON_MAIN:{commit}")
    declared, actual = identity.get("package_sha256"), canonical_sha256(package)
    if not is_hole(declared) and declared != actual:
        problems.append(f"PACKAGE_SHA256_MISMATCH:{declared}:{actual}")
    database = package["database"]
    for item in database["migrations"]:
        if is_hole(item["checksum"]) or not database.get("path") or not on_main:
            continue
        data = file_at(commit, f"{database['path']}/{item['file']}")
        if data is None:
            problems.append(f"MIGRATION_MISSING:{item['file']}")
        elif sha256_bytes(data) != item["checksum"]:
            problems.append(f"MIGRATION_CHECKSUM_MISMATCH:{item['file']}:{sha256_bytes(data)}")
        else:
            print(f"MIGRATION_CHECKSUM_OK:{name}:{item['file']}:{item['checksum']}")
    found = holes(package)
    print(f"GAPS:{name}:{len(found)}:{','.join(found) or '-'}")
    known = {gap for gap, row in accepted.items() if name in row["applies_to"]}
    unaccepted = [gap for gap in found if gap not in known]
    for gap in found:
        if gap in known:
            print(f"KNOWN_GAP_ACCEPTED:{name}:{gap}")
    if "-dev-" in name and unaccepted:
        problems.append(f"DEV_PACKAGE_HAS_GAPS:{','.join(unaccepted)}")
    if expected is None:
        problems.append("EXPECTED_GAPS_NOT_DECLARED")
    elif found != sorted(expected):
        problems.append(f"GAPS_NOT_EXPECTED:{','.join(found)}:EXPECTED:{','.join(sorted(expected))}")
    return problems


def run(packages: dict[str, object], expected: dict, validator, accepted: dict[str, dict]) -> int:
    failed = 0
    for name, package in sorted(packages.items()):
        problems = check(name, package, expected.get(name), validator, accepted)
        print(f"PACKAGE:{name}:{'OK' if not problems else 'FAIL'}")
        for problem in problems:
            print(f"  {problem}")
        failed += bool(problems)
    return failed


def self_test(packages: dict[str, object], expected: dict, validator, accepted: dict[str, dict]) -> int:
    """The control fails on each broken copy of the dev package (never written)."""
    dev_name = next(n for n in packages if "-dev-" in n)
    dev = packages[dev_name]

    def broken(change):
        clone = copy.deepcopy(dev)
        change(clone)
        clone["identity"]["package_sha256"] = canonical_sha256(clone)
        return clone

    cases = {
        "wrong_checksum": broken(lambda p: p["database"]["migrations"][0].update(checksum="0" * 64)),
        "dev_with_gap": broken(lambda p: p["runtime"]["core"].update(health_path=None)),
        # identity.chg is the only accepted gap: another identity hole still fails.
        "dev_with_pr_gap": broken(lambda p: p["identity"].update(pr=None)),
        "dev_with_merged_at_gap": broken(lambda p: p["identity"].update(merged_at=None)),
        "dev_with_dockerfile_gap": broken(lambda p: p["units"][0]["build"].update(dockerfile=None)),
        "commit_not_on_main": broken(lambda p: p["identity"].update(commit_sha="0" * 40)),
        "stale_package_sha256": copy.deepcopy(dev) | {"project": "saly"},
        "not_schema": broken(lambda p: p["units"][0].update(platform="linux/s390x")),
    }
    cases["stale_package_sha256"]["identity"] = dict(dev["identity"], package_sha256="1" * 64)
    misses = 0
    for case, package in cases.items():
        problems = check(dev_name, package, expected.get(dev_name), validator, accepted)
        print(f"SELF_TEST:{case}:{'REJECTED' if problems else 'NOT_REJECTED'}:{problems[:1]}")
        misses += not problems
    return misses


def main(argv: list[str]) -> int:
    import jsonschema

    validator = jsonschema.Draft202012Validator(
        schema(), format_checker=jsonschema.Draft202012Validator.FORMAT_CHECKER)
    declared = json.loads(EXPECTED.read_text("utf-8"))
    expected = declared["expected_gaps"]
    accepted = declared["known_gaps"]
    for gap, row in accepted.items():
        if not row.get("reason") or not row.get("applies_to"):
            print(f"KNOWN_GAP_WITHOUT_REASON:{gap}")
            return 1
        print(f"KNOWN_GAP:{gap}:{','.join(row['applies_to'])}:{row['reason']}")
    packages = {p.name: json.loads(p.read_text("utf-8"))
                for p in sorted(PACKAGES.glob("*.json")) if p != EXPECTED}
    if not packages:
        print("NO_PACKAGES")
        return 1
    failed = run(packages, expected, validator, accepted)
    if "--self-test" in argv:
        failed += self_test(packages, expected, validator, accepted)
    print(f"CHECK_PACKAGES:{'PASS' if not failed else 'FAIL'}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
