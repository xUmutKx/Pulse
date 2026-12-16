# Linux launcher looks: wallpaper credits

The launcher's Kali, Debian, Ubuntu and Linux Mint looks fetch these pictures from this folder the first time the look shows
(they are not inside the APK). Each file is the original artwork, only scaled or cropped to a phone's shape.

| File | Source | Original file | Author | License |
|---|---|---|---|---|
| kali.webp, kali_land.webp | https://gitlab.com/kalilinux/packages/kali-wallpapers | 2019.4/backgrounds/kali/kali-dark-16x9.png | Offensive Security (Kali Linux) | GPL-3.0-or-later (debian/copyright of the package). The Kali name and dragon are trademarks of OffSec: https://www.kali.org/trademark-policy/ |
| mint.webp, mint_land.webp | https://github.com/392781/mint-backgrounds (mirror of Linux Mint's mint-backgrounds) | mint-backgrounds/wallpapers/sayantan_mountains.jpg | Sayantan Chaudhuri, https://www.flickr.com/photos/55253462@N03 | CC BY-SA 2.0, https://creativecommons.org/licenses/by-sa/2.0/ (Credits_wallpapers of the package) |

## Not bundled (licensing or source gap)

- **Ubuntu**: the official ubuntu-wallpapers source (Launchpad, archive.ubuntu.com) could not be reached from the build machine and no
  verified mirror was found, so no Ubuntu picture is bundled. The look draws its own aubergine-to-orange gradient. The Circle of Friends
  logo is a Canonical trademark and is not used.
- **Debian**: Debian's desktop-base (salsa.debian.org, deb.debian.org) could not be reached and no verified mirror was found, so no Debian
  picture is bundled. The look draws a charcoal gradient with Debian's red. The Debian swirl is not used.

No logo was drawn or invented for any look; the menu buttons use Pulse's own Fluent icons.
