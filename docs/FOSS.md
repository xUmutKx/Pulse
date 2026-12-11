# FOSS in Pulse

Pulse builds on other people's open-source work. Every piece keeps its licence and its credit in
[THIRD_PARTY.md](../THIRD_PARTY.md); this page is about keeping each one up to date.

There are three kinds:

| Kind | What it is | How it is updated |
|---|---|---|
| Vendored module | Upstream source kept as its own Gradle module, with Pulse's changes on top | `tools/foss_sync.py` (three-way merge) |
| Mirrored APK | A separate FOSS app Pulse offers to install | `tools/mirror_foss.py` / the *Mirror FOSS* workflow |
| Port | Parts of an upstream rewritten into Pulse's own code | By hand, from the upstream changelog |

## Vendored modules (three-way merge)

Today: **Supernova Launcher** in `supernova/` (AGPL-3.0, upstream 0.3.5).

A vendored module has an `UPSTREAM.json` next to its sources:

- `repo`, `license`: where it comes from and under what terms
- `base`, `base_commit`: the upstream release Pulse's copy is built on (the script keeps these current)
- `map`: upstream folder → Pulse folder
- `renames`: single files Pulse keeps under another path or name
- `skip`: upstream files Pulse never takes (glob patterns, for example translations)
- `watch`: upstream build files that are only shown as a diff, because Pulse's Gradle files are its own
- `notes`: what Pulse changed on purpose, for whoever does the next merge

Update steps:

1. `python3 -I tools/foss_sync.py --list` shows each module and its base.
2. `python3 -I tools/foss_sync.py supernova --check` says whether a newer upstream tag exists.
3. On a new branch, `python3 -I tools/foss_sync.py supernova` (or `--to v0.3.6`) brings the module to the newest tag:
   files Pulse never changed are copied in, files both sides changed are merged with `git merge-file`, new upstream
   files are added, files upstream deleted are removed when Pulse never touched them. `--dry-run` only prints the plan.
4. Fix the files it lists under conflicts (`<<<<<<< pulse` / `>>>>>>> upstream` markers), keeping Pulse's behaviour and
   taking upstream's fixes. Read the `watch` diff and carry any new dependency into `supernova/build.gradle.kts` by hand.
5. Run the *Kotlin check* workflow on the branch, fix what it reports, and update the version line in THIRD_PARTY.md.

Adding another vendored project: copy it in as a module, write its `UPSTREAM.json` with the upstream tag it came from, and
from then on step 3 updates it. The more of Pulse's changes live in new files (rather than edits to upstream files), the
fewer conflicts each update has.

## Mirrored APKs

`tools/mirror_foss.py` holds the list (`UPSTREAMS`): F-Droid or GitHub release source, pinned signing certificate, names
and licence. The *Mirror FOSS* workflow downloads the newest APK, checks its hash and certificate, and updates
`extras/manifest.json`. Adding an app is one entry in that list.

## Ports

Ported code (YTXTube, Circle to Search, the code editor and the others in THIRD_PARTY.md) keeps the upstream file headers.
There is no automatic merge: compare the upstream changelog since the version named in THIRD_PARTY.md and carry over
what applies.
