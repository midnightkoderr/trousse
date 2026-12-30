# Trousse

An all-in-one hardware and sensor toolkit for Android. Trousse brings everyday utilities into one lightweight, ad-free, privacy-first app with a Material 3 interface. It is a spiritual successor to the classic Windows Phone "#1 ToolKit" app.

> **Status:** Early development. The current scope is the specification in [trousse.md](trousse.md). All of its tools are in place.

## Tools

**Measure and geometry**
- Calibrated screen ruler (mm and inch ticks, caliper cursors)
- 2-axis bubble and surface level
- Camera protractor and plumb bob
- Tilt compass and clinometer (true north with a declination that you enter, so no location is needed)

**Light and vision**
- Pro flashlight and screen light (SOS and strobe modes)
- Magnifier and high-contrast reader
- Pocket mirror
- Live color picker (HEX, RGB, HSL)

**Sound and audio**
- Decibel (dB) sound meter (estimates that you can calibrate)
- Pitch tuner and spectrum analyzer

**Converters, time and alarms**
- Offline multi-unit converter
- QR alarms (scan a chosen QR code or barcode to stop the alarm, or type a long sentence if you can't)

## Privacy

- No `INTERNET` or `ACCESS_NETWORK_STATE` permission is declared.
- Permissions are requested only when the user opens a tool that needs them, never at launch.
- Camera pictures, including frozen ones, only exist in memory and are never saved.
- Audio is processed in memory only and is never saved to storage.
- QR alarms store only a salted hash of their code. The image of a new QR code is only saved if you choose that.
- No Google Play Services, ML Kit cloud dependencies or analytics SDKs.

## Requirements

- An Android device. Hardware-dependent tools fall back gracefully when a sensor is missing.
- Minimum Android version: Android 13.
- Target Android version: Android 17.

## Building

Builds run in CI/CD (for example, GitHub Actions) for reproducible results. Do not build locally as part of the normal workflow.

## Contributing

Follow the commit, branch and release rules in [../git_rules.md](../git_rules.md). Commits use Conventional Commits.

## License

Licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).

---

Disclaimer: AI-assisted tools were used during the development and documentation of this project.
