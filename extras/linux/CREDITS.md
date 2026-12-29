# Linux launcher looks: wallpaper credits

The launcher's Kali, Debian, Ubuntu and Linux Mint looks fetch these pictures from this folder the first time the look shows
(they are not inside the APK). Each file is the original artwork, only scaled or cropped to a phone's shape.

| File | Source | Original file | Author | License |
|---|---|---|---|---|
| kali.webp, kali_land.webp | https://gitlab.com/kalilinux/packages/kali-wallpapers | 2019.4/backgrounds/kali/kali-dark-16x9.png | Offensive Security (Kali Linux) | GPL-3.0-or-later (debian/copyright of the package). The Kali name and dragon are trademarks of OffSec: https://www.kali.org/trademark-policy/ |
| mint.webp, mint_land.webp | https://github.com/392781/mint-backgrounds (mirror of Linux Mint's mint-backgrounds) | mint-backgrounds/wallpapers/sayantan_mountains.jpg | Sayantan Chaudhuri, https://www.flickr.com/photos/55253462@N03 | CC BY-SA 2.0, https://creativecommons.org/licenses/by-sa/2.0/ (Credits_wallpapers of the package) |
| debian.webp, debian_land.webp | the Debian wallpaper the owner supplied (Debian swirl on blue stripes) | owner's picture | Debian (the swirl is a Debian trademark) | used as the owner's own pick for the Debian look |
| ubuntu.webp, ubuntu_land.webp | drawn for Pulse (scripts in the commit): Ubuntu's orange-to-aubergine colours with thin network lines, no logo or mascot | — | Pulse | same as Pulse |
| kali.webp (tall) | the blue neon Kali dragon the owner supplied | owner's picture | Kali Linux (OffSec trademark) | used as the owner's own pick for the Kali look |

## The official sets (pictures 2 to 5 of each look, 2 to 9 for Kali; wide, and tall: the original cut at its middle around the logo, or, where the logo or text is wider than a phone, the picture smaller with the rest in its own background colour (no blur))

| Files | Source | License |
|---|---|---|
| kali_1..8 | kali-wallpapers (gitlab.com/kalilinux/packages/kali-wallpapers): kali-neon, kali-legacy (2020.4), kali-red-sticker (2023), kali-ascii (2022), kali-aqua, kali-ferrofluid (2024), kali-waves, kali-tiles-purple (2025) | GPL-3.0-or-later; the Kali name and dragon are OffSec trademarks |
| kali_9 | Pulse's own scene (scripts/kali_cubes.py, rendered with Blender) | GPL-3.0-or-later |
| debian_1..4 | Debian desktop-base 13.0.4 (deb.debian.org): ceratopsian (Debian 13 "trixie", the Debian look's default, its own tall picture), emerald (Debian 12), homeworld (11), futureprototype (9) | GPL-2+/CC BY-SA as listed in desktop-base's copyright file |
| ubuntu_1..4 | ubuntu-wallpapers (ports.ubuntu.com): warty-final-ubuntu (26.04), Numbat dimmed (24.04), jj_dark by Hiking93 (22.04), Focal Fossa grey (20.04) | CC BY-SA 3.0 (the package's copyright file) |
| mint_1..4 | mint-artwork 2.0.1 (linuxmint.jpg, sele_ring_center_green.jpg) and mint-backgrounds-wilma 1.1 (mfakurian_abstract, jcorl_eclipse) from packages.linuxmint.com | as listed by Linux Mint for each picture (CC BY-SA / free to use) |

The Linux Mint look starts on mint_2 (sele_ring_center_green, the default of Linux Mint 22); the others stay in the wallpaper picker.

The menu buttons use Pulse's own Fluent icons.

The Debian logo pictures in app/src/main/assets/debian (logo.png, swirl.png, swirl_white.png) are cut out of debian.webp above. The Debian logo is a trademark of Software in the Public Interest, Inc. (Debian Open Use Logo terms: https://www.debian.org/trademark).

The space station over the Linux desktops (app/src/main/assets/space/station.webp) is cut out of NASA photo S130E012188, taken from the space shuttle Endeavour in February 2010 (public domain; NASA does not endorse Pulse). scripts/station_cut.py makes it.
