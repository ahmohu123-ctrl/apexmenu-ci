#!/usr/bin/env python3
"""Assemble a runnable 26.x Fabric client from Mojang's own metadata.

26.x has no Loom support, so the game is assembled the way the official launcher
does it: version json -> client jar, the libraries whose rules allow linux, the
asset index and its objects. It then writes /tmp/launch-2641.sh, which record-
client.sh runs in place of `gradle runClient`.

    python3 scripts/runtime-2641.py <version> <workdir> <modsdir> <jardir>
"""
import json, os, sys, urllib.request, concurrent.futures, zipfile

MCVER, WORK, MODS, JARDIR = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
LIBS = os.path.join(WORK, "libs")
ASSETS = os.path.join(WORK, "assets")
os.makedirs(LIBS, exist_ok=True)
os.makedirs(os.path.join(ASSETS, "objects"), exist_ok=True)

def fetch(url, path, expect=None):
    if os.path.exists(path) and (expect is None or os.path.getsize(path) == expect):
        return path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    for attempt in range(3):
        try:
            with urllib.request.urlopen(url, timeout=60) as r, open(path, "wb") as f:
                f.write(r.read())
            if expect is not None and os.path.getsize(path) != expect:
                raise IOError("size %d != %d" % (os.path.getsize(path), expect))
            return path
        except Exception as e:
            if attempt == 2:
                raise
    return path

def allowed(rules):
    if not rules:
        return True
    ok = False
    for r in rules:
        action = r.get("action")
        osr = r.get("os")
        feats = r.get("features")
        match = True
        if osr:
            if "name" in osr and osr["name"] != "linux":
                match = False
            if "arch" in osr and osr["arch"] not in ("x86_64", "amd64"):
                match = False
        if feats:
            # a feature-gated argument is for a session this is not: --demo is the
            # one that matters, and passing it makes the game run in demo mode
            match = False
        if match:
            ok = (action == "allow")
    return ok

def download_version():
    man = json.load(urllib.request.urlopen(
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", timeout=60))
    url = next(v["url"] for v in man["versions"] if v["id"] == MCVER)
    vj = json.load(urllib.request.urlopen(url, timeout=60))
    json.dump(vj, open(os.path.join(WORK, "version.json"), "w"))
    return vj

vj = download_version()
client = vj["downloads"]["client"]
client_jar = fetch(client["url"], os.path.join(LIBS, "client.jar"), client["size"])
print("[runtime %s] client jar %d bytes" % (MCVER, os.path.getsize(client_jar)))

# ---- libraries the rules allow on linux
want = []
for lib in vj["libraries"]:
    if not allowed(lib.get("rules")):
        continue
    art = lib.get("downloads", {}).get("artifact")
    if not art or not art.get("url"):
        # a few entries are name-only (natives metadata or a bundled resource):
        # nothing to download, and the game finds them in the jar it has
        print("[runtime %s] skipped a library with no download: %s" % (MCVER, lib.get("name")))
        continue
    want.append((art["url"], os.path.join(LIBS, art["path"]), art.get("size")))
with concurrent.futures.ThreadPoolExecutor(max_workers=16) as ex:
    paths = list(ex.map(lambda a: fetch(*a), want))
print("[runtime %s] libraries: %d" % (MCVER, len(paths)))

# ---- assets
ai = vj["assetIndex"]
index_path = fetch(ai["url"], os.path.join(ASSETS, "indexes", ai["id"] + ".json"))
index = json.load(open(index_path))
# the index carries a hash and a size, not a url: the object url is derived
objs = [("https://resources.download.minecraft.net/%s/%s" % (o["hash"][:2], o["hash"]),
         os.path.join(ASSETS, "objects", o["hash"][:2], o["hash"]), o.get("size"))
        for o in index["objects"].values()]
print("[runtime %s] assets: %d objects" % (MCVER, len(objs)))
with concurrent.futures.ThreadPoolExecutor(max_workers=32) as ex:
    list(ex.map(lambda a: fetch(*a), objs))

# ---- fabric
FAB = {
 "https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar": "fabric-loader.jar",
 "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar": "sponge-mixin.jar",
 "https://maven.fabricmc.net/net/fabricmc/intermediary/0.0.0/intermediary-0.0.0.jar": "intermediary.jar",
 "https://repo1.maven.org/maven2/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar": "asm.jar",
 "https://repo1.maven.org/maven2/org/ow2/asm/asm-analysis/9.10.1/asm-analysis-9.10.1.jar": "asm-analysis.jar",
 "https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.10.1/asm-commons-9.10.1.jar": "asm-commons.jar",
 "https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.10.1/asm-tree-9.10.1.jar": "asm-tree.jar",
 "https://repo1.maven.org/maven2/org/ow2/asm/asm-util/9.10.1/asm-util-9.10.1.jar": "asm-util.jar",
}
fabric_jars = [fetch(u, os.path.join(LIBS, n)) for u, n in FAB.items()]

cp = [client_jar] + paths + fabric_jars
gamedir = os.path.abspath(os.path.join(WORK, "game"))
os.makedirs(os.path.join(gamedir, "mods"), exist_ok=True)
# the mod under test
if os.path.isdir(MODS):
    for f in sorted(os.listdir(MODS)):
        if f.endswith(".jar"):
            import shutil
            shutil.copy(os.path.join(MODS, f), os.path.join(gamedir, "mods", f))
            print("[runtime %s] mod: %s" % (MCVER, f))

subs = {
    "auth_player_name": "QA", "version_name": MCVER, "game_directory": gamedir,
    "assets_root": ASSETS, "assets_index_name": str(ai["id"]),
    "auth_uuid": "00000000000000000000000000000001", "auth_access_token": "0",
    "clientid": "0", "auth_xuid": "0", "version_type": "release",
    "user_type": "legacy", "resolution_width": "854", "resolution_height": "480",
}
def expand(arg):
    if isinstance(arg, dict):
        if not allowed(arg.get("rules")):
            return []
        val = arg.get("value")
        return val if isinstance(val, list) else [val]
    return [arg]

game_args = []
for a in vj["arguments"]["game"]:
    for piece in expand(a):
        for k, v in subs.items():
            piece = piece.replace("${%s}" % k, v)
        game_args.append(piece)

jvm_args = []
for a in vj["arguments"]["jvm"]:
    for piece in expand(a):
        if piece.startswith("-XstartOnFirstThread"):
            continue
        if piece == "-cp":
            # the classpath flag comes from the version json, and the launcher line
            # below writes its own -cp: keeping both produced "Error: -cp requires
            # class path specification" and a client that never started
            continue
        if "${" in piece:
            # the natives placeholders are for a launcher that unpacks them into a
            # directory; here the natives jars are on the classpath already
            continue
        jvm_args.append(piece)

launcher = os.path.join("/tmp", "launch-%s.sh" % MCVER.replace(".", ""))
with open(launcher, "w") as f:
    f.write("#!/bin/bash\ncd %s\n" % gamedir)
    f.write("exec java -Xmx2G -Djava.awt.headless=false -Dfabric.gameJarPath=%s %s -cp '%s' net.fabricmc.loader.impl.launch.knot.KnotClient %s \"$@\"\n"
            % (client_jar, " ".join(jvm_args), ":".join(cp), " ".join(game_args)))
os.chmod(launcher, 0o755)
print("[runtime %s] launcher written: %s (classpath %d entries)" % (MCVER, launcher, len(cp)))
