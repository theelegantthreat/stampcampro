# TimestampCam

[![License: GPL-3.0-or-later](https://img.shields.io/badge/License-GPL--3.0--or--later-blue.svg)](LICENSE)

TimestampCam is an Android camera app that captures photos and stamps them with the date, time, GPS location, street address, and custom memos.

## Features

- Capture photos with the device camera.
- Add date, time, location, street address, and custom memo information to photo stamps.
- Review photos in the in-app gallery and edit stamp details.

Location details depend on device location permission and available location/network services. Review a stamp before sharing a photo containing location information.

## Requirements

- Android Studio with Android SDK Platform 37 installed
- JDK 11 or newer
- Android device or emulator running Android 7.0 (API 24) or newer

## Build

Clone the repository, open it in Android Studio, and allow Gradle to sync. Or build from the command line:

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. Run unit tests with:

```sh
./gradlew test
```

The app requests camera access to take photos and location access for location-based stamps. You can deny location access and still use camera features that do not require location.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for development and contribution guidance. Contributors are expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

TimestampCam is licensed under the GNU General Public License, version 3 or (at your option) any later version. See [LICENSE](LICENSE) for the full text.

Copyright (C) 2026 theelegantthreat.
