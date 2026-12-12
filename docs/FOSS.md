# FOSS in Pulse

Pulse builds on other people's open-source work. Every piece keeps its licence and its credit in
[THIRD_PARTY.md](../THIRD_PARTY.md); this page is about keeping each one up to date.

Every upstream has one record in `tools/foss/<name>.json`. `python3 -I tools/foss_sync.py --list` prints them all, and
`python3 -I tools/foss_sync.py --check` asks each upstream for its newest release (or newest commit for `"track": "head"`)
and says which ones are behind (exit code 10 when any is).

| Kind | What it is | How it is updated |
|---|---|---|
| `vendored` | Upstream source kept as its own folder or module, with Pulse's changes on top | `tools/foss_sync.py <name>` (three-way merge) |
| `port` | Parts of an upstream rewritten into Pulse's own package | `tools/foss_sync.py <name>` when the record has a `map` and a `base`; otherwise by hand |
| `apk-mirror` | A separate FOSS app Pulse offers to install | `tools/mirror_foss.py` / the *Mirror FOSS* workflow |
| `release-link` | A separate app Pulse downloads straight from its upstream's newest GitHub release (ArtCraft, CalibRaw) | Nothing: Pulse reads the newest release on the phone. Add icons for new apps by hand |
| `dependency` | A Maven library | Change the version in `app/build.gradle.kts`, run the Kotlin check |
| `native-pin` | Native code fetched at a pinned commit | Change the commit, then a release build (the Kotlin check does not build native code) |
| `data` | Lists, grammars, pictures or fonts taken from an upstream | Copy the new files by hand |
| `reference` | An idea, a protocol or a look Pulse followed; no code taken | Nothing to merge |

A record's fields: `repo`, `license`, `kind`, `pulse` (Pulse's folders or files), `base` and `base_commit` (the upstream
release Pulse is built on), `track` (`tags` or `head`), `map` (upstream folder → Pulse folder), `rewrite` (text replaced in
upstream files first, for example the package name), `renames`, `skip` (glob patterns), `new_files` (`copy`, or `report`
to only list new upstream files), `watch`, `gradle` (the Maven coordinate, for dependencies), `mirror`, and `notes` (what
Pulse changed on purpose and why an update was held back).

A record whose base says "not recorded" cannot be merged yet: compare it by hand once, then write the upstream tag or
commit Pulse matches into `base`, and from then on `--check` follows it.

## Vendored modules (three-way merge)

Today: **Supernova Launcher** in `supernova/` (AGPL-3.0, upstream 0.3.0; 0.3.5 is held back, see its record's notes).

A vendored module (or a port with a `map`) uses these fields of its record:

- `repo`, `license`: where it comes from and under what terms
- `base`, `base_commit`: the upstream release Pulse's copy is built on (the script keeps these current)
- `map`: upstream folder → Pulse folder
- `renames`: single files Pulse keeps under another path or name
- `skip`: upstream files Pulse never takes (glob patterns, for example translations)
- `hold`: why Pulse stays on `base` on purpose; `--check` shows HELD and a plain merge refuses (only `--to <tag>` merges)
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

Adding another upstream: write its record in `tools/foss/` with the upstream tag it came from, and
from then on step 3 updates it. The more of Pulse's changes live in new files (rather than edits to upstream files), the
fewer conflicts each update has.

## Mirrored APKs

`tools/mirror_foss.py` holds the list (`UPSTREAMS`): F-Droid or GitHub release source, pinned signing certificate, names
and licence. The *Mirror FOSS* workflow downloads the newest APK, checks its hash and certificate, and updates
`extras/manifest.json`. Adding an app is one entry in that list.

## Ports

Ported code (YTXTube, Circle to Search, Lucid Alarm, the CD rack of Game Hub and the others in THIRD_PARTY.md) keeps the
upstream file headers. Ports with a `map` and a `base` go through the same three-way merge as a vendored module, with the
package rewritten first. A port that Pulse reshaped a lot can merge with many conflicts: try it with `--dry-run`, and when
the conflicts are many, take upstream's fixes one by one instead and note why in the record's `notes`.
