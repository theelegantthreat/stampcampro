# Contributing to TimestampCam

Thank you for considering a contribution. Bug reports, thoughtful feature proposals, documentation improvements, and code changes are welcome.

## Before you start

- Search existing issues and pull requests so work is not duplicated.
- For a substantial change, open an issue first to discuss the approach.
- Keep changes focused and explain the user-facing impact.

## Development setup

1. Install Android Studio, JDK 11 or newer, and Android SDK Platform 37.
2. Clone this repository and open it in Android Studio, or use the Gradle wrapper from the repository root.
3. Build with `./gradlew assembleDebug` and run unit tests with `./gradlew test`.
4. Test permission-sensitive camera and location behavior on a device or emulator where possible.

Do not commit signing keys, credentials, API keys, or local environment files. Use `.env.example` only as a reference for the documented configuration convention; never put real secrets in it.

## Submitting changes

- Create a focused branch from `main` and make small, clearly described commits.
- Follow the existing Kotlin, Jetpack Compose, and Gradle conventions.
- Add or update tests when changing behavior, and run the relevant tests and build before opening a pull request.
- Update documentation when behavior or setup instructions change.
- In your pull request, summarize the problem and solution, note any related issue, and include steps or screenshots for validating UI changes.
- Be responsive to review feedback and keep the discussion respectful.

By contributing, you agree that your contributions are provided under this project's [GPL-3.0-or-later license](LICENSE). All participants are expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
