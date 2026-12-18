# Pulse Watch

The Wear OS app of Pulse: a project of its own (`wear/`), built as its own APK (`PulseWatch.apk` in each release), signed with Pulse's key. Wear OS 3 and newer.
Version 1.3.0.

It works on its own, and with Pulse on the phone it becomes the phone's companion: the two talk over Bluetooth (no Google Play services), big files go over Wi-Fi.
Turn the link on in Pulse on the phone: Device manager > Watch > Pulse Watch link. What needs the phone says so on its page and waits for it.

Made for a round screen: black background, the time curved along the top edge, lists that bend to the circle, rings round the edge for progress.
The crown (or the rotating bezel) scrolls every list and turns every value; a swipe to the right goes back.

## Home

Three pages. The middle one is the watch face; swipe right for quick buttons (music, YouTube, games, remote, phone, calendar, flashlight, maps, notifications, stopwatch, settings), left for every app.
A tap on the face changes it. Ten faces: Glow, Classic, Ultra, Modular, Orbit, Neon, and four in Pulse's Windows looks: **Windows 11** (taskbar along the bottom), **Windows 95** (a grey window on teal), **Windows XP** (Bliss and the Luna taskbar), **Windows 7** (the Aero gadget clock).

Launcher icons of their own: Music, Video, YouTube, Toolkit, Phone, Maps, Games.

Tiles (swipe from the face): **Pulse** (music, YouTube, games, remote, calendar, files), **Pulse · Today** (watch battery, steps, heart rate, phone battery), **Pulse · Phone** (phone battery, maps, notifications, controls, now playing).

## With the phone

- **Maps**: a map for the round screen (drag it, the crown or a double tap zooms; dark, light or satellite), the dot is the watch's own location (its GPS) or the phone's.
  When Pulse Maps navigates on the phone, the next turn shows on the watch (an arrow, the distance, what to do, time and distance left) and the watch buzzes at each turn.
  Search by voice or keyboard (Pulse's map search on the phone, OpenStreetMap when the phone is not there), the kept and recent places of Pulse Maps,
  and for a place: see it on the map, **walk or cycle there with the watch** (the phone plans the route, the watch follows it with its own location), **navigate there on the phone**, keep it as a star.
- **Notifications**: the phone's notifications, a buzz for a new one; open one to answer it by voice or keyboard (messaging apps), open it on the phone, or clear it; clear all.
  Needs notification access for Pulse on the phone.
- **Phone controls**: Wi-Fi, Bluetooth, mobile data, do not disturb, rotation, battery saver; lock the phone, a screenshot, home, wake the screen.
  Most switches need Pulse's root or Shizuku mode on the phone; the page says when one could not be changed.
- **Phone**: battery and storage, find my phone (rings even when silent), flashlight, ringer.
- **Now playing**: any app's music on the phone, cover, position ring, previous / play / next, the crown is the phone's volume, and the line of the lyrics being sung (Pulse's live lyrics).
- **Phone files**: browse the phone, copy to the watch (fast over Wi-Fi, resumes after a drop).
- **Messages**: the phone's SMS, answer by voice or keyboard.
- **Remote**: the phone's music, volume, camera shutter, slides.
- **Calendar**: the month and the day's events.
- **YouTube**: search through the phone, play on the phone, or save the audio to the watch.

## On the watch alone

Music and Video (files on the watch, the watch speaker or earbuds), Files (explorer, send to the phone, install APKs), Games (five games for the round screen), Toolkit,
Stopwatch (laps), Timer, World clock, Pomodoro, Heart rate, Steps, Breathe, Compass, Battery & device, Calculator, Notes (voice or keyboard), Counter, Dice & coin,
Metronome, Flashlight, Water, Tip, Reaction, Convert, Apps, Settings (accent, glow, font, crown ticks).

Timers and the metronome run while their page is open (the screen stays on); so does Maps while a route is followed.

## Building

`wear/` is a Gradle project of its own; CI builds it (`.github/workflows/watch-shots.yml` renders every page as a round PNG with Robolectric). The plan and what is left: [PLAN.md](PLAN.md).
