# How Pulse is updated

| What changed | How it goes out | Size for the user |
| --- | --- | --- |
| Kotlin code or `assets/` | small update (patch) | a few MB |
| A game in `extras/src/arcade`, `megagames` or `voxelcraft` | by itself, game by game | only that game |
| `res/`, the manifest, permissions, native code, a library, the version | a new APK | the whole APK |
| The website in `docs/site` | the workflow **Website**, by hand | none |

## Small update (patch)

A patch is made against one exact APK that is already out. It belongs to that APK's version, so `versionName` and `versionCode` stay as they are.

1. Finish the change and push it to `main`. Run the two quick checks first:
   ```sh
   python3 -I scripts/check_api.py
   python3 -I scripts/check_imports.py
   ```
2. Find the number of the **Build APK** run that made the release. It is the number at the end of that run's address on GitHub, after `/actions/runs/`.
3. Write `.github/live.json`:
   ```json
   {
     "v": "2.8.54",
     "runs": [123456789],
     "en": ["Maps: what changed"],
     "tr": ["Haritalar: ne değişti"]
   }
   ```
   - `v`: the version that is out.
   - `runs`: the run from step 2. Several can be listed.
   - `en`, `tr`: the notes. Start each line with the app's name. They are shown in the app under About > Release notes.
4. Push that file to `main`. This starts the workflow **Live**.
5. Wait until it ends in green. It compiles the code, makes one patch for each kind of APK (full, lite, mini, 32bit), signs it with Pulse's key, puts it together again as a phone does and compares the hashes. Only then is it published on the branch `live`.

On the phone, Pulse downloads the patch, checks the signature and the hash, and uses it from the next start. The update before is kept as a spare. Code that fails to start three times in a row is dropped.

To send another update, push the next change and edit `live.json` again. Each patch holds everything since the APK, so nobody needs the ones in between.

### When it stops

| Message | What to do |
| --- | --- |
| `these need a whole APK` | `res/`, the manifest or native code changed: make a new APK |
| `libraries or the version changed` | the same |
| A Kotlin error | fix it, push, then start **Live** again from the Actions page |
| No artifacts found for the run | GitHub has deleted that run's files: make a new APK |

Small updates need Android 10 or newer. The Google Play build does not use them.

## Games

Push a change under `extras/src/arcade/<game>/`. The workflow **Games** packs each game and puts it on the branch `games` with the SHA-256 of every file. Game Hub looks there about every six hours and shows **Update**. Saves are not touched.

A game that is new to the big pack also needs `scripts/arcadepack.py`, and the size and hash it prints go into `HdWalls.fallback` (`InlinePack.kt`).

## New APK

1. Raise `versionName` and `versionCode` in `app/build.gradle.kts`.
2. Write `.github/notes/<version>.md` and `WHATS_NEW` in `Welcome.kt` (English and Turkish).
3. Push, then start **Build APK** on `main` with `release` switched on.
4. Set `.github/live.json` to the new version and run before the next small update.

## Website

Start the workflow **Website** by hand. To see the site first:

```sh
python3 -I docs/site/build.py /tmp/site
python3 -m http.server -d /tmp/site
```
