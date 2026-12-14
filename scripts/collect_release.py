#!/usr/bin/env python3
"""Collects every Minecraft version's jars into release/ and writes release/builds.json, the list
the MC OS launcher reads to install the jars made for an instance's Minecraft version and loader:

  {"mod_version": "2.0.0-alpha.3", "builds": [{"minecraft": "26.3", "loader": "fabric",
    "files": [{"name": "settlements2-2.0.0-alpha.3+26.3-fabric.jar", "sha512": "..."},
              {"name": "settlements2_roads-0.1.0-alpha.3+26.3-fabric.jar", "sha512": "..."}],
    "modrinth_requires": ["P7dR8mSH"]}]}

Settlements 2.0 and its Roads go in builds.json (client and server). Guards (server only, needs Carpet) is
attached but left out of it. Each version also gets a client zip (Settlements 2.0 + Roads) and a server zip
(+ Guards).

Usage: collect_release.py MOD_VERSION [MODRINTH_PROJECT_ID ...]  (Fabric API is P7dR8mSH)
"""
import hashlib
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path

version = sys.argv[1]
requires = sys.argv[2:]
out = Path("release")
shutil.rmtree(out, ignore_errors=True)
out.mkdir()

name = re.compile(r"^(?P<mod>[a-z0-9_]+)-(?P<ver>[0-9][^+]*)\+(?P<mc>[^-]+)-(?P<loader>[a-z]+)\.jar$")
CLIENT = ("fabric", "roads")  # the modules in builds.json and the client zip
builds = {}
jars = {}
for module in ("fabric", "roads", "guards"):
    for jar in sorted(Path(module).glob("versions/*/build/libs/*.jar")):
        m = name.match(jar.name)
        if not m:
            continue  # -sources.jar and the like
        shutil.copy2(jar, out / jar.name)
        jars.setdefault(m["mc"], []).append((module, jar))
        if module in CLIENT:
            build = builds.setdefault((m["mc"], m["loader"]), {
                "minecraft": m["mc"], "loader": m["loader"], "files": [], "modrinth_requires": requires})
            build["files"].append({"name": jar.name, "sha512": hashlib.sha512(jar.read_bytes()).hexdigest()})

if not builds:
    sys.exit("no jars found under fabric/versions/*/build/libs")

for mc, files in jars.items():
    for kind, modules in (("client", CLIENT), ("server", CLIENT + ("guards",))):
        with zipfile.ZipFile(out / f"Settlements2-{kind}-mc{mc}.zip", "w", zipfile.ZIP_DEFLATED) as z:
            for module, jar in files:
                if module in modules:
                    z.write(jar, jar.name)

def key(b):
    return [int(p) if p.isdigit() else p for p in re.split(r"[.-]", b["minecraft"])]

manifest = {"mod_version": version, "builds": sorted(builds.values(), key=key, reverse=True)}
(out / "builds.json").write_text(json.dumps(manifest, indent=2) + "\n")
print(f"{len(builds)} builds: " + ", ".join(b["minecraft"] for b in manifest["builds"]))
