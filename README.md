# Sky VPN

A free, open source VPN app for Android. No account, no sign up, no data limit, and no server of its own.
Sky VPN collects free public VPN servers from several sources and connects to them with one tap.

Made by Anees.

## Free sources inside

| Source | Engine | What you get |
|---|---|---|
| [VPN Gate](https://www.vpngate.net/en/) | OpenVPN | Volunteer servers in many countries, run by the University of Tsukuba, Japan. The list refreshes every 45 minutes. |
| [VPNBook](https://www.vpnbook.com/) | OpenVPN | Free servers in the US, Canada, UK, Germany, France and Poland. The app reads the current password from their page and fills the login for you. |
| [Cloudflare WARP](https://one.one.one.one/) | WireGuard | Cloudflare's free tunnel on the nearest location. Each phone registers its own WireGuard key once. |
| My configs | OpenVPN or WireGuard | Add any `.ovpn` or WireGuard `.conf` file, or paste the text, or paste an https server-list link. Works with ProtonVPN Free, your own server, or any other provider that gives you a config. |

## Features

- One tap 3D power button, with the fastest server picked for you
- Smart connect: if a server does not answer in 25 seconds, the next one in the same country is tried (up to 3)
- Server list with search, source tabs, favorites, ping, speed and signal bars
- Live download and upload speed, data used, connection timer, and the public IP you show the world
- Quick connect row (WARP plus the best countries)
- Import a config from a file or paste it
- Always on and kill switch through Android's own VPN settings
- Connect when the app opens (optional)

## How it is built

This repo holds only the Sky VPN overlay. `setup.sh` clones
[OpenVPN for Android (ics-openvpn)](https://github.com/schwabe/ics-openvpn) by Arne Schwabe at a pinned
commit, copies the overlay in as a separate product flavor named `yourvpn`, and `patch.py` applies the
small changes: the flavor, Jetpack Compose, the WireGuard tunnel library, and OpenVPN 3 / SWIG skipped
for this flavor (only OpenVPN 2 is built). The OpenVPN engine itself is untouched.

```
overlay/main/src/yourvpn/
  AndroidManifest.xml          launcher activity, Sky VPN label/icon, removes unused ics-openvpn parts
  java/com/yourvpn/app/
    App.kt                     Application (extends ICSOpenVPNApplication)
    Model.kt                   Server, Source, settings
    Sources.kt                 VPN Gate, VPNBook, Cloudflare WARP, your own configs
    Repo.kt                    loads every source at the same time, one failing source never hides the others
    Engine.kt                  one state for both engines (OpenVPN through ics-openvpn, WireGuard through wireguard-android)
    MainActivity.kt
    ui/                        Jetpack Compose screens, 3D parts and icons (no icon library)
  res/                         icon, theme
```

## Build

Needs the Android SDK, NDK 30 and CMake 3.22. Or just push: GitHub Actions builds `SkyVPN.apk`.

```
bash setup.sh build-work
cd build-work
./gradlew :main:assembleYourvpnOvpn2Debug
```

The APK is in `main/build/outputs/apk/yourvpnOvpn2/debug/`.

## Good to know

These are free public servers run by other people. They are good for opening blocked sites and for public WiFi.
The server you pick can see your traffic like any VPN can, so keep banking on HTTPS.
VPN Gate asks that its servers are used for fair purposes. Sky VPN keeps no logs and has no backend.

## License

GPL v2, the same as ics-openvpn. The WireGuard library is Apache 2.0.
