# Number Dots

A counting game for Android 13 and newer. Tap the ten colored dots in order with a finger or stylus. Each correct tap plays a spoken English number and replaces the dot with a check mark.

<img src="docs/ascending.png" width="300" alt="Ten numbered dots in ascending mode"> <img src="docs/descending.png" width="300" alt="Descending mode after tapping ten, nine and eight">

- **1 → 10** counts up. **10 → 1** counts down. Switching directions resets progress on the same board.
- The number line highlights the next number. Misses leave progress intact.
- **New round** shuffles the positions and keeps the selected direction.

The app uses large static controls for color e-ink displays. Speech clips are bundled locally and queued in tap order. No network permissions, accounts, ads or tracking.

## Build

Install JDK 17, Bash, zip, Android SDK Platform 36.1 and Build Tools 37.0.0. Set ANDROID_HOME if the SDK is outside the default macOS location.

Run `./build.sh` to build and verify NumberDots.apk. The script uses the standard Android debug keystore or generates a local development key under build/. Keep the same key for future updates.

## Quick check

Start an ascending round. Tap 2 before 1 and check that the target stays at 1. Tap 1 through 10 and check the audio, number line and completion message. Switch to descending, finish 10 through 1 and start another round. Verify the dots move and the target remains 10.

## Credits

Voice clips synthesized with Kokoro Heart (af_heart) at 0.93× speed. [MIT license](LICENSE).
