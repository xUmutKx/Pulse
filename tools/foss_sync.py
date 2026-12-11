#!/usr/bin/env python3
"""Bring a vendored FOSS module up to a newer upstream release with a three-way merge.

Each vendored module keeps an UPSTREAM.json next to its sources (see docs/FOSS.md):

    {
      "name": "Supernova Launcher",
      "repo": "https://github.com/tanujnotes/Supernova",
      "license": "AGPL-3.0-only",
      "base": "v0.3.5",                      # upstream tag (or commit) the Pulse copy is built on
      "base_commit": "a358d1c...",          # filled in by this script
      "map": [["app/src/main", "supernova/src/main"]],   # upstream dir -> Pulse dir
      "renames": {"app/src/main/res/xml/file_paths.xml": "supernova/src/main/res/xml/sn_file_paths.xml"},
      "skip": ["app/src/main/res/values-de/*"],          # upstream files Pulse never takes (glob patterns)
      "watch": ["app/build.gradle.kts", "gradle/libs.versions.toml"]  # shown as a diff, merged by hand
    }

For every upstream file that changed between `base` and the new release:
  * Pulse never touched it      -> the new upstream file is copied in
  * Pulse changed it too        -> `git merge-file` (Pulse side first); clashes get <<<<<<< pulse / >>>>>>> upstream markers
  * new upstream file           -> copied in (or reported if Pulse already has a different file there)
  * deleted upstream            -> deleted if Pulse never touched it, otherwise kept and reported
Pulse-only files are never touched. Afterwards `base`/`base_commit` point at the new release.

Usage (from the repository root):
    python3 -I tools/foss_sync.py supernova                # to the newest upstream tag
    python3 -I tools/foss_sync.py supernova --to v0.3.6    # to a given tag or commit
    python3 -I tools/foss_sync.py supernova --check        # only say whether a newer tag exists
    python3 -I tools/foss_sync.py --list                   # every module with an UPSTREAM.json
Needs git. Stdlib only.
"""
import argparse, filecmp, fnmatch, json, os, re, shutil, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def run(*cmd, cwd=None, check=True):
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)
    if check and r.returncode != 0:
        sys.exit(f"failed: {' '.join(cmd)}\n{r.stderr.strip()}")
    return r


def configs():
    out = {}
    for d in sorted(os.listdir(ROOT)):
        p = os.path.join(ROOT, d, "UPSTREAM.json")
        if os.path.isfile(p):
            out[d] = p
    return out


def version_key(tag):
    return [int(x) if x.isdigit() else x for x in re.split(r"(\d+)", tag)]


def remote_tags(repo):
    r = run("git", "ls-remote", "--tags", "--refs", repo)
    tags = [l.split("refs/tags/", 1)[1] for l in r.stdout.splitlines() if "refs/tags/" in l]
    return sorted(tags, key=version_key)


def export(clone, ref, paths, dest):
    """Write upstream files under `paths` at `ref` into dest (keeping their upstream paths)."""
    os.makedirs(dest, exist_ok=True)
    present = [p for p in paths if run("git", "cat-file", "-e", f"{ref}:{p}", cwd=clone, check=False).returncode == 0]
    if not present:
        return
    tar = subprocess.run(["git", "archive", ref, *present], cwd=clone, capture_output=True, check=True).stdout
    subprocess.run(["tar", "-x", "-C", dest], input=tar, check=True)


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
    ap.add_argument("--check", action="store_true", help="only report whether a newer tag exists")
    ap.add_argument("--list", action="store_true")
    ap.add_argument("--dry-run", action="store_true", help="report what would change, write nothing")
    a = ap.parse_args()

    cfgs = configs()
    if a.list or not a.module:
        for d, p in cfgs.items():
            c = json.load(open(p))
            print(f"{d}: {c['name']} {c['base']} ({c['repo']}, {c['license']})")
        return
    if a.module not in cfgs:
        sys.exit(f"{a.module}/UPSTREAM.json not found")
    cfg_path = cfgs[a.module]
    cfg = json.load(open(cfg_path))

    tags = remote_tags(cfg["repo"])
    target = a.to or (tags[-1] if tags else None)
    if not target:
        sys.exit("no upstream tags; pass --to <commit>")
    if a.check:
        newer = [t for t in tags if version_key(t) > version_key(cfg["base"])]
        print(f"{a.module}: on {cfg['base']}, upstream newest {tags[-1] if tags else '?'}"
              + (f" -> update with: python3 -I tools/foss_sync.py {a.module}" if newer else " (up to date)"))
        sys.exit(10 if newer else 0)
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
                    if not a.dry_run:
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
        show("new upstream files", added)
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
