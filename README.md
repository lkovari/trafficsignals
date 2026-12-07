# Hungarian Traffic Signals

Kotlin + Jetpack Compose rewrite of the 2011 Eclipse app (`trafficsignals-e`). Application id `com.lkovari.mobile.apps.trafficsignals`.

**Version:** 2.0.0 (versionCode 2)  
**SDK:** minSdk 24 · targetSdk 36 · compileSdk 36  
**UI:** English by default; Hungarian when the device locale is Hungarian. Material 3.

A catalog of Hungarian KRESZ traffic signs, grouped in nine categories on a 3×3 home grid. Open a category, search, then tap a sign for a full-size image and description. The first-run Acknowledge screen and About fit on one phone screen.

**Privacy policy:** https://lkovari.github.io/KLHome/assets/bigfiles/trafficsignals-privacy-policy.html — Hungarian when the browser locale is Hungarian, English otherwise (EN/HU toggle on the page). Source: [docs/privacy-policy.html](docs/privacy-policy.html).

## Legal basis

The catalog follows **1/1975. (II. 5.) KPM–BM** (the KRESZ in force). **Government Decree 682/2026. (XII. 4.)** adds motor scooters and is in force from **1 January 2027**. That text is already the catalog text: one English sentence and one Hungarian sentence, “In force from 1 January 2027.” / “2027. január 1-jétől hatályos.” There is no follow-up catalog change scheduled for that day.

What the decree adds here:

- **No entry for motor scooters** (figure 49/a, KRESZ 14. § (1) v/1.) in the existing regulatory-sign category, directly after no entry for pedal cycles. The home grid does not gain a category; traffic lights stay alone on the last row. The drawing is Magyar Közút’s [119.svg](https://internet.kozut.hu/kresz-tablak-jelzeskepei/svg/119.svg), snapped to SignRed, not a hand drawing. The square draft plate 489.svg is not used.
- Overtaking bans (figures 32, 33 and 33/a) and the cyclists warning (figure 95/b) keep their drawings. Their descriptions, in both languages, include motor scooters. The cyclists sign keeps its name.
- The sign description states the full riding rules of the decree: the standing, mechanically powered definition, that it is not a motor vehicle, where each class may ride, helmets, alcohol, lights, the 25 km/h and hired 20 km/h caps, the moped 40 km/h cap, category M and medical-validity expiry, passengers and towing. The decree does not require a plate, a roadworthiness test, or compulsory insurance. The unpublished draft ages, speeds and watt limit are not included.

The unpublished full KRESZ draft is not in the catalog: no school zone, kindergarten zone, cycle street, new road markings, new police signals, micromobility signs, or an “except motor scooters” plate. The cross-traffic plate and the give-way-for-cycles sign in the catalog are not figures 95/c and 10/a, so their drawings and titles are unchanged; crossing scooter traffic is stated on the cyclists warning.

Every new or changed string the phone shows is in `values/strings.xml` (English) and `values-hu/strings.xml` (Hungarian).

---

## Open in Android Studio

1. File → Open → this `trafficsignals` folder.
2. Let Gradle sync (AGP 9.2.1, Gradle 9.4.1, Kotlin 2.2.10).
3. Run the `app` configuration on an emulator or device.

## Locale

- `app/src/main/res/values/strings.xml` is English (default for every non-Hungarian locale).
- `app/src/main/res/values-hu/strings.xml` is Hungarian.
- There is no in-app language switcher.

## Release signing

Play App Signing upload key (not the old EKL delivery key): copy `keystore.properties` from `/Users/kovarilaszlo/android-keystores/y2026/trafficsignals/` (alias `trafficsignalsupload`). The file is gitignored.

```bash
./gradlew assembleRelease   # signed APK: app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease     # Play App Bundle
```

## Artwork

Matched signs use Wikimedia Commons files named `Hungary road sign {KRESZ-code}.svg`, rasterized to 1024px in `drawable-xxhdpi` and snapped to **SignBlue** `#0050A0`, **SignRed** `#C8102E`, and **SignYellow** `#F5C400`. Road markings, traffic-light photos, and unmatched signs keep the original rasters (JPEG originals converted to PNG). Category tiles are vectors except Additional signs (mandatory sign + time plate) and Type of route (main-road diamond + motorway).

Replacement SVGs are attributed to Wikimedia Commons on the About screen.

### `tools/sign-art` Python scripts

These scripts are a **developer-only** artwork pipeline. They are not compiled into the app, not copied into `assets`, and **do not ship in the release APK or Play bundle**. The phone runs only the PNG/XML already under `app/src/main/res/`. `assembleDebug` / `assembleRelease` do not run Python.

**What they were for:** one-time (and repeatable) migration from the 2011 Eclipse catalog (`trafficsignals-e`): copy sign ids and strings into Compose, import the original rasters, then replace as many diagrams as possible with Wikimedia KRESZ SVGs and a shared palette. Low-resolution JPEGs and `(c) KL ☺` watermarks were cleaned or redrawn in the same pass.

**What they are for now:** regenerate or fix catalog images, category tiles, and the launcher icon without editing hundreds of bitmaps by hand. Optional Gradle wrapper: `./gradlew unifySignArt` (venv + Pillow/NumPy; does not run on every build). Cache and `.venv` are gitignored (`tools/sign-art/cache/`, `tools/sign-art/.venv/`).

| Script | Role |
|---|---|
| `generate_catalog.py` | **Was:** import Eclipse Java category lists, EN/HU strings, and ldpi rasters into `SignCatalog.kt`, `values/`, and `drawable-xxhdpi`. **Now:** re-run only if you rebuild the catalog from `trafficsignals-e`. |
| `kresz_map.py` | Sign resource id → KRESZ code (`E-005`, …) used by fetch/unify. |
| `inventory.csv` | Catalog inventory (id, category, file, titles, Wikimedia match). Written by `generate_catalog.py`, read by the other scripts. |
| `fetch_wikimedia.py` | Download `Hungary road sign {code}.svg` from Wikimedia Commons into the local cache. |
| `palette.py` | Shared SignBlue / SignRed / SignYellow, SVG hex snap, 1024px rasterize, write PNG into `drawable-xxhdpi`. |
| `unify_palette.py` | Snap cached SVGs and remaining photos onto the palette; strip watermarks on photo originals. |
| `remove_watermark.py` | Fill the top-left `(c) KL ☺` band on blue (and similar) photo rasters. Used by unify. |
| `redraw_originals.py` | Replace signs that have no usable photo: Wikimedia SVG (e.g. E-005) or drawn composites (plates, P+R, bus-and-cycle lane, …). |
| `render_category_icons.py` | The nine home-grid tiles in `res/drawable/` (seven vectors, two PNG composites). |
| `render_launcher.py` | Launcher foreground / mipmaps and `docs/icon.png` from `launcher.svg`. |
| `launcher.svg` | Source drawing for the launcher, not a Python script. |

Typical regenerate order (needs the sibling `trafficsignals-e` tree only for `generate_catalog.py`):

```bash
python3 tools/sign-art/generate_catalog.py
python3 tools/sign-art/fetch_wikimedia.py
python3 tools/sign-art/unify_palette.py
python3 tools/sign-art/redraw_originals.py
python3 tools/sign-art/render_category_icons.py
python3 tools/sign-art/render_launcher.py
```

---

## Documents

| Document | What it is |
|---|---|
| [CHANGELOG.md](CHANGELOG.md) | Version history |
| [docs/privacy-policy.html](docs/privacy-policy.html) | Privacy policy source (locale: Hungarian if `hu`, otherwise English). Live: https://lkovari.github.io/KLHome/assets/bigfiles/trafficsignals-privacy-policy.html |
| [docs/play-console/privacy-policy.html](docs/play-console/privacy-policy.html) | Same policy, Play Console folder |
| [docs/RELEASE-NOTES-en.md](docs/RELEASE-NOTES-en.md) | Initial release notes (English) |
| [docs/RELEASE-NOTES-hu.md](docs/RELEASE-NOTES-hu.md) | Kezdeti kiadási megjegyzések (magyar) |
| [docs/play-console/store-listing.txt](docs/play-console/store-listing.txt) | Play default listing: EN/HU name, short/full description, screenshot order |
| [docs/play-console/whatsnew.txt](docs/play-console/whatsnew.txt) | Play Console EN/HU what’s-new |
| [docs/play-console/icon.png](docs/play-console/icon.png) | Play high-res icon (512×512) |
| [docs/icon.png](docs/icon.png) | Same icon |
| [docs/play-console/feature-graphic.png](docs/play-console/feature-graphic.png) | Play feature graphic (1024×500) |
| [docs/feature-graphic.png](docs/feature-graphic.png) | Same feature graphic |
| [docs/play-console/screenshots/](docs/play-console/screenshots/) | Phone screenshots 1080×1920 (en/ and hu/, 01–04) |
