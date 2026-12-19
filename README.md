# Number Dots

> **Archived standalone app.** This game is now maintained in [ALL (Amos Labs Learning)](https://github.com/edwinavalos/ALL). See the [current game source](https://github.com/edwinavalos/ALL/tree/main/src/number-dots) and use the ALL repository for issues and updates.

A counting game for Android 13 and newer. Tap the colored dots in order with a finger or stylus. Each correct tap plays a spoken English number and replaces the dot with a check mark.

<img src="docs/ascending.png" width="300" alt="Ten numbered dots in ascending mode"> <img src="docs/descending.png" width="300" alt="Descending mode after tapping ten">

- The default **1 → 10** counts up. **10 → 1** counts down. Switching directions resets progress on the same board.
- The number line highlights the next number. Tap the prompt above the dots to hear “Find the number…” again. Misses leave progress intact.
- **New round** shuffles both the numbers and their locations. The board stays still during play and when switching direction.

Tap **10 on the bottom number line** to open Parent mode. Choose the lowest and highest numbers from 0 through 20, then tap **Start round**. The range is saved locally. Smaller sets have larger dots. If 10 falls outside the range, a separate circled 10 remains at the right of the line.

The app uses large static controls for color e-ink displays. Speech clips are bundled locally and queued in tap order. No network permissions, accounts, ads or tracking.

## Build

Install JDK 17, Bash, zip, Android SDK Platform 36.1 and Build Tools 37.0.0. Set ANDROID_HOME if the SDK is outside the default macOS location.

Run `./build.sh` to build and verify NumberDots.apk. The script uses the standard Android debug keystore or generates a local development key under build/. Keep the same key for future updates.

## Quick check

Start an ascending round. Tap 2 before 1 and check that the target stays at 1. Tap 1 through 10 and check the audio, number line and completion message. Switch to descending, finish 10 through 1 and start another round. Verify the dots move and the target remains 10.

## Credits

Voice clips synthesized with Kokoro Heart (af_heart) at 0.93× and 0.95× speed. [MIT license](LICENSE).

## Layout checks

Run these commands from the repository root to verify spacing, bounds and reproducibility for 20,000 boards.

```sh
javac -d build/test DotLayout.java tests/LayoutTest.java
java -ea -cp build/test local.numberdots.LayoutTest
```
