#!/usr/bin/env python3
"""Assemble a runnable 26.x Forge/NeoForge client from Mojang's and the loader's own metadata.

The fabric tree is assembled by scripts/runtime-2641.py; a loader tree needs the
loader on top of the same vanilla client. This does it the way the official
launcher does: vanilla version json -> client jar, libraries and assets, then the
loader's own installer, then the libraries the installed profile adds.

It writes /tmp/launch-<loader>-<mcver>.sh, which starts the client in
<workdir>/game and passes any extra arguments through to the game.

    python3 scripts/runtime-loader.py <loader> <mcver> <loaderver> <workdir> <modjar>...
"""
import json, os, subprocess, sys, urllib.request, concurrent.futures, zipfile

LOADER, MCVER, LOADERVER, WORK = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
MODJARS = sys.argv[5:]
LIBS = os.path.join(WORK, "libraries")
ASSETS = os.path.join(WORK, "assets")
GAME = os.path.join(WORK, "game")
VERS = os.path.join(WORK, "versions")
for d in (LIBS, ASSETS, GAME, VERS, os.path.join(GAME, "mods")):
    os.makedirs(d, exist_ok=True)

INSTALLER_URL = {
    "forge": "https://maven.minecraftforge.net/net/minecraftforge/forge/%s-%s/forge-%s-%s-installer.jar",
    "neoforge": "https://maven.neoforged.net/releases/net/neoforged/neoforge/%s/neoforge-%s-installer.jar",
}[LOADER]


def fetch(url, path, expect=None):
    if os.path.exists(path) and (expect is None or os.path.getsize(path) == expect):
        return path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    for attempt in range(4):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "apex-record/1.0"})
            with urllib.request.urlopen(req, timeout=90) as r, open(path, "wb") as f:
                f.write(r.read())
            if expect is not None and os.path.getsize(path) != expect:
                raise IOError("size %d != %d" % (os.path.getsize(path), expect))
            return path
        except Exception:
            if attempt == 3:
                raise
    return path


def allowed(rules):
    if not rules:
        return True
    ok = False
    for r in rules:
        match = True
        osr = r.get("os") or {}
        if "name" in osr and osr["name"] != "linux":
            match = False
        if "arch" in osr and osr["arch"] not in ("x86_64", "amd64"):
            match = False
        if r.get("features"):
            match = False
        if match:
            ok = r.get("action") == "allow"
    return ok


def lib_paths(liblist):
    out = []
    for lib in liblist:
        if not allowed(lib.get("rules")):
            continue
        art = (lib.get("downloads") or {}).get("artifact")
        if not art or not art.get("url"):
            continue
        out.append((art["url"], os.path.join(LIBS, art["path"]), art.get("size")))
    return out


# ---- vanilla
man = json.load(urllib.request.urlopen(
    "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", timeout=90))
vurl = next(v["url"] for v in man["versions"] if v["id"] == MCVER)
vj = json.load(urllib.request.urlopen(vurl, timeout=90))
vdir = os.path.join(VERS, MCVER)
os.makedirs(vdir, exist_ok=True)
client = vj["downloads"]["client"]
client_jar = fetch(client["url"], os.path.join(vdir, MCVER + ".jar"), client["size"])
json.dump(vj, open(os.path.join(vdir, MCVER + ".json"), "w"))
print("[loader-runtime] vanilla %s client %d bytes" % (MCVER, os.path.getsize(client_jar)))
json.dump({"profiles": {}, "settings": {}, "version": 3},
          open(os.path.join(WORK, "launcher_profiles.json"), "w"))

want = lib_paths(vj["libraries"])
ai = vj["assetIndex"]
index_path = fetch(ai["url"], os.path.join(ASSETS, "indexes", ai["id"] + ".json"))
index = json.load(open(index_path))
objs = [("https://resources.download.minecraft.net/%s/%s" % (o["hash"][:2], o["hash"]),
         os.path.join(ASSETS, "objects", o["hash"][:2], o["hash"]), o.get("size"))
        for o in index["objects"].values()]
print("[loader-runtime] %d libraries, %d asset objects" % (len(want), len(objs)))
# A build-only run needs the libraries to compile against, not the textures: the
# asset objects are the bulk of the download and nothing reads them until the
# client boots, so a build job skips them with APEX_SKIP_ASSETS=1.
SKIP_ASSETS = bool(os.environ.get("APEX_SKIP_ASSETS"))
if SKIP_ASSETS:
    print("[loader-runtime] APEX_SKIP_ASSETS set: libraries only, no asset objects")
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
    list(ex.map(lambda a: fetch(*a), want + ([] if SKIP_ASSETS else objs)))

# ---- the loader's own installer
if LOADER == "forge":
    url = INSTALLER_URL % (MCVER, LOADERVER, MCVER, LOADERVER)
else:
    url = INSTALLER_URL % (LOADERVER, LOADERVER)
installer = fetch(url, os.path.join(WORK, "installer-%s.jar" % LOADER))
print("[loader-runtime] installer %d bytes" % os.path.getsize(installer))
rc = subprocess.call(["java", "-jar", installer, "--installClient", WORK])
print("[loader-runtime] installer exit %d" % rc)
if rc != 0:
    sys.exit("the %s installer failed" % LOADER)

# ---- the profile it installed
# the installed profile's directory is named by the loader itself (neoforge uses
# neoforge-<version>, forge uses <mc>-forge-<version>), so take whatever the
# installer added next to the vanilla version
profiles = [d for d in os.listdir(VERS) if d != MCVER and os.path.isdir(os.path.join(VERS, d))]
if not profiles:
    sys.exit("no %s profile under %s" % (LOADER, VERS))
prof = max(profiles, key=lambda d: os.path.getmtime(os.path.join(VERS, d)))
print("[loader-runtime] installed profiles: %s -> using %s" % (profiles, prof))
pj = json.load(open(os.path.join(VERS, prof, prof + ".json")))
print("[loader-runtime] profile %s (%d libraries)" % (prof, len(pj.get("libraries", []))))
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
    list(ex.map(lambda a: fetch(*a), lib_paths(pj.get("libraries", []))))

cp = [os.path.join(LIBS, (l.get("downloads") or {})["artifact"]["path"])
      for l in pj.get("libraries", []) + vj["libraries"]
      if allowed(l.get("rules")) and (l.get("downloads") or {}).get("artifact")
      and os.path.exists(os.path.join(LIBS, (l.get("downloads") or {})["artifact"]["path"]))]
cp.append(client_jar)
seen, ordered = set(), []
for p in cp:
    if p not in seen:
        seen.add(p)
        ordered.append(p)

# NeoForge's own profile already carries the patched client, which declares the
# minecraft module. Adding the plain vanilla client jar beside it puts two
# modules that export net.minecraft.server on the path, and the client dies in
# the resolver: "Modules _1._21._1 and minecraft export package
# net.minecraft.server to module neoforge". Drop the plain one when the loader
# brought its own.
# the loader's installer writes its own patched client under the same file name as
# Mojang's (1.21.1.jar), in the profile's own directory. Two jars with that name
# are two modules exporting net.minecraft.client.main - "Modules minecraft and
# _1._21._1 export package net.minecraft.client.main to module mixinextras.neoforge"
# on neoforge 1.21.1 - so the plain one goes whenever the loader brought a copy
# under the same name. Matching on the file name, not on "neoforge" in the path,
# is what catches it: the patched jar carries no loader name at all.
vanilla_name = os.path.basename(client_jar)
# NeoForge's BootstrapLauncher loads its own patched client as module "minecraft"
# from libraryDirectory, and the vanilla jar on the classpath is a second module
# exporting the same packages: "Modules minecraft and _1._21._1 export package
# com.mojang.blaze3d.platform to module mixin_synthetic". Four rules on the
# classpath failed to catch it because the patched jar is never ON the classpath -
# it is on disk, in the loader's own library folder, and absent from the profile's
# library list. So the test is the file, not the classpath: when the loader's
# client jar exists, the vanilla one comes off. Verified by hand: with it removed
# the neoforge 1.21.1 client boots ("Setting user: Apex", texture atlas created).
if LOADER == "neoforge":
    patched = os.path.join(LIBS, "net", "neoforged", "neoforge", LOADERVER,
                           "neoforge-%s-client.jar" % LOADERVER)
    if os.path.exists(patched):
        ordered = [p for p in ordered if p != client_jar]
        print("[loader-runtime] dropped the plain vanilla client jar: neoforge carries %s"
              % patched)
    else:
        print("[loader-runtime] no neoforge client jar at %s - keeping the vanilla one" % patched)

for jar in MODJARS:
    if os.path.exists(jar):
        subprocess.check_call(["cp", jar, os.path.join(GAME, "mods")])
        print("[loader-runtime] mod %s -> %s" % (jar, os.path.join(GAME, "mods")))

W = os.environ.get("APEX_W", "854")
H = os.environ.get("APEX_H", "480")
open(os.path.join(GAME, "options.txt"), "w").write(
    "version:3955\nguiScale:%s\n" % os.environ.get("APEX_GUI_SCALE", "1") + "overrideWidth:%s\noverrideHeight:%s\n" % (W, H) +
    "onboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\n"
    "narrator:0\npauseOnLostFocus:false\n")

main = pj["mainClass"]
natives = os.path.join(WORK, "natives")
os.makedirs(natives, exist_ok=True)

# the profile's own arguments are what the official launcher passes, so use them
# instead of guessing the launch target: both loaders name theirs differently.
subs = {
    "classpath": ":".join(ordered),
    "classpath_separator": ":",
    "library_directory": LIBS,
    "version_name": prof,
    "launcher_name": "apex-record",
    "launcher_version": "1",
    "natives_directory": natives,
    "auth_player_name": "Apex",
    "game_directory": GAME,
    "assets_root": ASSETS,
    "assets_index_name": str(ai["id"]),
    "auth_uuid": "00000000000000000000000000000001",
    "auth_access_token": "0",
    "auth_session": "0",
    "clientid": "0",
    "auth_xuid": "0",
    "user_type": "legacy",
    "version_type": "release",
    "resolution_width": "854",
    "resolution_height": "480",
}


def expand(value):
    for k, v in subs.items():
        value = value.replace("${%s}" % k, v)
    return value


def plain(arglist):
    out = []
    for a in arglist or []:
        if isinstance(a, str):
            out.append(expand(a))
        elif isinstance(a, dict):
            if not allowed(a.get("rules")):
                continue
            v = a.get("value")
            if isinstance(v, str):
                out.append(expand(v))
            elif isinstance(v, list):
                out += [expand(x) for x in v if isinstance(x, str)]
    return out


pargs = pj.get("arguments") or {}
jvm = plain(pargs.get("jvm"))
game = plain(pargs.get("game"))
if not game:
    # the 26.x profiles are small and name only the launch target; fill the rest
    game = ["--username", "Apex", "--version", prof, "--gameDir", GAME,
            "--assetsDir", ASSETS, "--assetIndex", str(ai["id"]),
            "--uuid", "00000000000000000000000000000001", "--accessToken", "0",
            "--clientId", "0", "--xuid", "0", "--userType", "legacy",
            "--versionType", "release"]
# the profile names only the launch target; the launcher normally adds the
# session arguments, so anything missing here is added now
STD = [("--username", "Apex"), ("--version", prof), ("--gameDir", GAME),
       ("--assetsDir", ASSETS), ("--assetIndex", str(ai["id"])),
       ("--uuid", "00000000000000000000000000000001"), ("--accessToken", "0"),
       ("--clientId", "0"), ("--xuid", "0"), ("--userType", "legacy"),
       ("--versionType", "release")]
for flag, value in STD:
    if flag not in game:
        game += [flag, value]
# the window size is a game argument; options.txt override fields are not applied
# on every version, and a still that has to be 1920x1080 needs the real window
game += ["--width", W, "--height", H]
print("[loader-runtime] profile args: %d jvm, %d game" % (len(jvm), len(game)))

# the same JVM flags the fabric rows launch with. This list used to carry two
# extra -D flags that the fabric path does not have and no headless=false, and on
# 26.x that is the difference between a window and "Failed to create window for
# OpenGL context: Couldn't find matching GLX visual": the fabric launcher
# (runtime-2641.py) sets -Djava.awt.headless=false and leaves the natives on the
# classpath, and that client comes up on this runner. Same client, same runner,
# so the environment is the suspect, not the runner.
args = ["java", "-Xmx2G", "-Djava.awt.headless=false"] + jvm + [
    "-cp", ":".join(ordered), main,
] + game

script = "/tmp/launch-%s-%s.sh" % (LOADER, MCVER)
with open(script, "w") as f:
    f.write("#!/bin/bash\ncd %s\nexec %s \"$@\"\n" % (
        GAME, " ".join("'%s'" % a.replace("'", "'\\''") for a in args)))
os.chmod(script, 0o755)
print("[loader-runtime] wrote %s (%d classpath entries)" % (script, len(ordered)))
