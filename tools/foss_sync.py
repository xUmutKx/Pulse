#!/usr/bin/env python3
"""Keep Pulse's FOSS parts in step with their upstream projects.

Every FOSS project Pulse takes code, data or an APK from has a record in tools/foss/<id>.json (see docs/FOSS.md):

    {
      "name": "YTXTube", "repo": "https://github.com/Koustubh12345/YTXTube", "license": "GPL-3.0-only",
      "kind": "port",                 # vendored | port | apk-mirror | release-link | dependency | native-pin | data | reference
      "pulse": ["app/src/main/java/com/umutk/pulse/extras/ytx"],   # where it lives in Pulse
      "base": "v2.2.0",               # upstream tag (or commit) the Pulse copy is built on
      "base_commit": "...",           # filled in by this script
      "track": "tags",                # tags (default) or head, for a project with no releases
      "map": [["app/src/main/java/com/tensei/ytxtube", "app/src/main/java/com/umutk/pulse/extras/ytx"]],
      "renames": {"upstream/path": "pulse/path"},
      "rewrite": [["com.tensei.ytxtube", "com.umutk.pulse.extras.ytx"]],   # applied to upstream text before merging
      "skip": ["app/src/main/res/values-de/*"],    # upstream files Pulse never takes (glob patterns)
      "new_files": "copy",            # copy (default) or report: whether new upstream files come in by themselves
      "watch": ["app/build.gradle.kts"],           # upstream build files, shown as a diff, merged by hand
      "gradle": "group:artifact",     # kind dependency: the version is read from app/build.gradle.kts
      "mirror": "fossify-messages",   # kind apk-mirror: the id in tools/mirror_foss.py and extras/manifest.json
      "hold": "why",                  # kept on `base` on purpose: --check says HELD, a plain merge refuses (only --to merges)
      "notes": ["what Pulse changed on purpose"]
    }

A record with "map" can be merged. For every upstream file that changed between `base` and the new release:
  * Pulse never touched it      -> the new upstream file is copied in
  * Pulse changed it too        -> `git merge-file` (Pulse side first); clashes get <<<<<<< pulse / >>>>>>> upstream markers
  * new upstream file           -> copied in (or only listed, with "new_files": "report")
  * deleted upstream            -> deleted if Pulse never touched it, otherwise kept and reported
Pulse-only files are never touched. Afterwards `base`/`base_commit` point at the new release.

Usage (from the repository root):
    python3 -I tools/foss_sync.py --list                    # every FOSS part, its kind and the version Pulse is on
    python3 -I tools/foss_sync.py --check                   # every FOSS part: Pulse's version and upstream's newest
    python3 -I tools/foss_sync.py ytxtube --check           # one of them
    python3 -I tools/foss_sync.py supernova                 # merge the newest upstream tag in
    python3 -I tools/foss_sync.py supernova --to v0.3.6     # or a given tag or commit
    python3 -I tools/foss_sync.py supernova --dry-run       # only print what would change
Needs git. Stdlib only.
"""
import argparse, filecmp, fnmatch, json, os, re, shutil, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def run(*cmd, cwd=None, check=True):
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)
    if check and r.returncode != 0:
        sys.exit(f"failed: {' '.join(cmd)}\n{r.stderr.strip()}")
    return r


FOSS_DIR = os.path.join(ROOT, "tools", "foss")
PRE_RELEASE = re.compile(r"(alpha|beta|rc|pre|dev|nightly|snapshot|test)", re.I)


def configs():
    out = {}
    if os.path.isdir(FOSS_DIR):
        for f in sorted(os.listdir(FOSS_DIR)):
            if f.endswith(".json"):
                out[f[:-5]] = os.path.join(FOSS_DIR, f)
    return out


def current_version(cfg):
    """The version Pulse is on: from the build file for a dependency, the mirror manifest for an APK, else base."""
    if cfg.get("gradle"):
        build = open(os.path.join(ROOT, cfg.get("gradle_file", "app/build.gradle.kts"))).read()
        m = re.search(re.escape(cfg["gradle"]) + r":([^\"\s]+)\"", build)
        return m.group(1) if m else "?"
    if cfg.get("mirror"):
        try:
            man = json.load(open(os.path.join(ROOT, "extras", "manifest.json")))
            for e in man.get("moduller", []):
                if e.get("id") == cfg["mirror"]:
                    return str(e.get("surum", "?"))
        except (OSError, ValueError):
            pass
        return "?"
    return cfg.get("base", "?")


def newest(cfg):
    """Upstream's newest release tag (pre-releases left out), or its newest commit for track=head."""
    if cfg.get("kind") == "reference" or not cfg["repo"].startswith("https://") or cfg["repo"].count("/") < 4:
        return "-"
    if cfg.get("track") == "head":
        r = run("git", "ls-remote", cfg["repo"], "HEAD", check=False)
        return r.stdout.split()[0][:8] if r.returncode == 0 and r.stdout else "?"
    every = remote_tags(cfg["repo"], check=False)
    tags = [t for t in every if not PRE_RELEASE.search(t)] or every
    return tags[-1] if tags else "?"


def short(v):
    return v[:8] if re.fullmatch(r"[0-9a-f]{40}", v) else v


def norm(v):
    return v[1:] if v[:1] in "vV" and v[1:2].isdigit() else v


def is_newer(cfg, cur, new):
    # a release-link is read from the upstream's newest release by Pulse itself, on the phone: nothing to bump
    if cfg.get("kind") == "release-link":
        return False
    if "?" in (cur, new) or "-" == new or cur == "not recorded":
        return False
    if cfg.get("track") == "head":
        return not (cur.startswith(new) or new.startswith(cur[:8]))
    return version_key(norm(new)) > version_key(norm(cur))


def version_key(tag):
    return [int(x) if x.isdigit() else x for x in re.split(r"(\d+)", tag)]


def remote_tags(repo, check=True):
    r = run("git", "ls-remote", "--tags", "--refs", repo, check=check)
    tags = [l.split("refs/tags/", 1)[1] for l in r.stdout.splitlines() if "refs/tags/" in l]
    return sorted(tags, key=lambda t: version_key(norm(t)))


def export(clone, ref, paths, dest):
    """Write upstream files under `paths` at `ref` into dest (keeping their upstream paths)."""
    os.makedirs(dest, exist_ok=True)
    present = [p for p in paths if run("git", "cat-file", "-e", f"{ref}:{p}", cwd=clone, check=False).returncode == 0]
    if not present:
        return
    tar = subprocess.run(["git", "archive", ref, *present], cwd=clone, capture_output=True, check=True).stdout
    subprocess.run(["tar", "-x", "-C", dest], input=tar, check=True)


def rewrite_tree(cfg, d):
    """Apply the record's text rewrites (package names and the like) to an exported upstream tree."""
    pairs = cfg.get("rewrite", [])
    if not pairs:
        return
    for dp, _, fs in os.walk(d):
        for f in fs:
            p = os.path.join(dp, f)
            if not is_text(p):
                continue
            t = open(p, encoding="utf-8", errors="surrogateescape").read()
            u = t
            for a_, b_ in pairs:
                u = u.replace(a_, b_)
            if u != t:
                open(p, "w", encoding="utf-8", errors="surrogateescape").write(u)


def files_under(base_dir):
    out = set()
    for dp, _, fs in os.walk(base_dir):
        for f in fs:
            out.add(os.path.relpath(os.path.join(dp, f), base_dir).replace(os.sep, "/"))
    return out


def to_pulse(cfg, up_path):
    if up_path in cfg.get("renames", {}):
        return cfg["renames"][up_path]
    for src, dst in cfg["map"]:
        if up_path == src or up_path.startswith(src + "/"):
            return dst + up_path[len(src):]
    return None


def is_text(path):
    try:
        with open(path, "rb") as f:
            return b"\0" not in f.read(8192)
    except OSError:
        return False


def same(a, b):
    return os.path.exists(a) and os.path.exists(b) and filecmp.cmp(a, b, shallow=False)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("module", nargs="?")
    ap.add_argument("--to", help="upstream tag or commit (default: newest tag)")
    ap.add_argument("--check", action="store_true", help="report Pulse's version and upstream's newest (all records without a module)")
    ap.add_argument("--list", action="store_true")
    ap.add_argument("--dry-run", action="store_true", help="report what would change, write nothing")
    a = ap.parse_args()

    cfgs = configs()
    if a.list or (not a.module and not a.check):
        for d, p in cfgs.items():
            c = json.load(open(p))
            print(f"{d:22} {c.get('kind', 'vendored'):11} {short(current_version(c)):14} {c['name']} ({c['license']})")
        return
    if a.check:
        names = [a.module] if a.module else list(cfgs)
        behind = 0
        for d in names:
            if d not in cfgs:
                sys.exit(f"tools/foss/{d}.json not found")
            c = json.load(open(cfgs[d]))
            cur, new = current_version(c), newest(c)
            old = is_newer(c, cur, new)
            held = bool(old and c.get("hold"))
            old = old and not held
            behind += old
            how = ""
            if old:
                how = {"vendored": f"python3 -I tools/foss_sync.py {d}", "port": f"python3 -I tools/foss_sync.py {d}",
                       "dependency": "raise the version in the build file", "apk-mirror": "run the Mirror FOSS workflow",
                       "native-pin": "move the pinned commit and rebuild the JNI"}.get(c.get("kind", "vendored"), "compare by hand")
                if c.get("kind") == "port" and not c.get("map"):
                    how = "compare by hand"
            state = ("HELD: " + c["hold"]) if held else ("UPDATE: " + how) if old else ("Pulse reads the newest release itself" if c.get("kind") == "release-link" else"base not recorded: compare by hand" if cur == "not recorded" and new != "-"
                                                     else "nothing to merge" if new == "-" else "up to date")
            print(f"{d:22} {short(cur):14} newest {short(new):14} {state}")
        sys.exit(10 if behind else 0)
    if a.module not in cfgs:
        sys.exit(f"tools/foss/{a.module}.json not found")
    cfg_path = cfgs[a.module]
    cfg = json.load(open(cfg_path))
    if not cfg.get("map"):
        sys.exit(f"{a.module} is a {cfg.get('kind')} record with no map: update it as docs/FOSS.md says for that kind")

    if cfg.get("hold") and not a.to:
        sys.exit(f"{a.module} is held on {cfg['base']}: {cfg['hold']}\nMerge a given release by hand with --to <tag> only when the owner asks.")
    if a.to:
        target = a.to
    elif cfg.get("track") == "head":
        target = run("git", "ls-remote", cfg["repo"], "HEAD").stdout.split()[0]
    else:
        target = newest(cfg)
    if target == "?":
        sys.exit("no upstream release found; pass --to <tag or commit>")
    if target == cfg["base"]:
        print(f"{a.module} is already on {target}")
        return

    tmp = tempfile.mkdtemp(prefix="foss-sync-")
    try:
        clone = os.path.join(tmp, "up")
        run("git", "init", "-q", clone)
        run("git", "remote", "add", "origin", cfg["repo"], cwd=clone)
        env_ref = cfg.get("base_commit") or cfg["base"]
        for ref in {env_ref, target}:
            spec = ref if re.fullmatch(r"[0-9a-f]{7,40}", ref) else f"refs/tags/{ref}:refs/tags/{ref}"
            run("git", "fetch", "-q", "--depth=1", "origin", spec, cwd=clone)
        base_commit = run("git", "rev-parse", f"{env_ref}^{{commit}}", cwd=clone).stdout.strip()
        new_commit = run("git", "rev-parse", f"{target}^{{commit}}", cwd=clone).stdout.strip()

        paths = [m[0] for m in cfg["map"]] + list(cfg.get("renames", {}).keys())
        base_dir, new_dir = os.path.join(tmp, "base"), os.path.join(tmp, "new")
        export(clone, base_commit, paths, base_dir)
        export(clone, new_commit, paths, new_dir)
        rewrite_tree(cfg, base_dir)
        rewrite_tree(cfg, new_dir)
        watch_diff = ""
        for w in cfg.get("watch", []):
            d = run("git", "diff", base_commit, new_commit, "--", w, cwd=clone, check=False)
            watch_diff += d.stdout

        skip = cfg.get("skip", [])
        base_files, new_files = files_under(base_dir), files_under(new_dir)
        copied, merged, conflicts, added, deleted, kept, clashing_new, unmapped = ([] for _ in range(8))
        for up in sorted(base_files | new_files):
            if any(fnmatch.fnmatchcase(up, pat) for pat in skip):
                continue
            pp = to_pulse(cfg, up)
            if pp is None:
                unmapped.append(up)
                continue
            pulse, b, n = os.path.join(ROOT, pp), os.path.join(base_dir, up), os.path.join(new_dir, up)
            in_b, in_n, in_p = up in base_files, up in new_files, os.path.exists(pulse)
            if in_b and in_n:
                if same(b, n):
                    continue
                if not in_p:
                    kept.append(pp + " (removed in Pulse, changed upstream)")
                elif same(pulse, b):
                    copied.append(pp)
                    if not a.dry_run:
                        shutil.copyfile(n, pulse)
                elif same(pulse, n):
                    continue
                elif is_text(pulse) and is_text(b) and is_text(n):
                    if a.dry_run:
                        merged.append(pp)
                        continue
                    r = subprocess.run(["git", "merge-file", "-L", "pulse", "-L", "base", "-L", "upstream", pulse, b, n])
                    (conflicts if r.returncode != 0 else merged).append(pp)
                else:
                    conflicts.append(pp + " (binary: Pulse copy kept, upstream at " + up + ")")
            elif in_n:  # new upstream
                if in_p and not same(pulse, n):
                    clashing_new.append(pp)
                elif not in_p:
                    added.append(pp)
                    if not a.dry_run and cfg.get("new_files", "copy") == "copy":
                        os.makedirs(os.path.dirname(pulse), exist_ok=True)
                        shutil.copyfile(n, pulse)
            else:  # deleted upstream
                if in_p and same(pulse, b):
                    deleted.append(pp)
                    if not a.dry_run:
                        os.remove(pulse)
                elif in_p:
                    kept.append(pp + " (deleted upstream, changed in Pulse)")

        if not a.dry_run:
            cfg["base"], cfg["base_commit"] = target, new_commit
            with open(cfg_path, "w") as f:
                json.dump(cfg, f, indent=2, ensure_ascii=False)
                f.write("\n")

        def show(title, items):
            if items:
                print(f"\n{title} ({len(items)}):")
                for i in items:
                    print("  " + i)
        print(f"{a.module}: {env_ref} ({base_commit[:8]}) -> {target} ({new_commit[:8]})")
        show("taken from upstream", copied)
        show("merged cleanly", merged)
        show("new upstream files" + (" (not copied: new_files is report)" if cfg.get("new_files") == "report" else ""), added)
        show("deleted (unchanged in Pulse)", deleted)
        show("CONFLICTS - fix the <<<<<<< pulse / >>>>>>> upstream blocks", conflicts)
        show("new upstream file, Pulse already has a different one (left as is)", clashing_new)
        show("left as is, check by hand", kept)
        show("upstream files with no Pulse path (add to map/renames/skip)", unmapped)
        if watch_diff:
            print("\nbuild files changed upstream (carry over by hand: dependencies, SDK levels):\n" + watch_diff)
        sys.exit(1 if conflicts else 0)
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
