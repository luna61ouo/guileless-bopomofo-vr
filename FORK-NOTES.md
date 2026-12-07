# Fork notes — GuilelessBopomofo for Meta Quest (VR)

This is a **fork of [GuilelessBopomofo (樸實注音)](https://github.com/hiroshiyui/GuilelessBopomofo)
v4.0.10** by **YOU, Hui-Hong** (`hiroshi@miyabi-hiroshi.com`), licensed **GPL-3.0**.
All credit for the original input method — and its libchewing-powered engine — goes to the
upstream author. This fork only adds **Meta Quest / Horizon OS (VR) adaptations**.

License is unchanged: **GPL-3.0** (see [LICENSE](LICENSE)). Original copyright headers are
preserved; modified files are marked with `// Luna ...` comments.

## What this fork changes (vs upstream 4.0.10)

Meant for a **physical (Bluetooth) keyboard** used inside a Quest headset:

1. **Keyboard height in VR** — Quest runs Android apps in a narrow compat window whose height is
   ambiguous; the keyboard's inner `ConstraintLayout` (`match_parent`) collapsed to a single row.
   Changed to `wrap_content` so all rows lay out. (`res/layout/keyboard_*_layout.xml`,
   `compact_layout.xml` widened to `match_parent`.)
2. **Newline passthrough** — `ALT/SHIFT/CTRL + ENTER` is passed through to the app (editor =
   newline; terminal/TUI = its own convention) instead of committing a literal `\n`. Plain ENTER
   unchanged. (`GuilelessBopomofoService.onKeyDown`.)
3. **Punctuation on CTRL** — `CTRL + symbol/number` produces full-width Chinese punctuation
   (in addition to the implicit SHIFT+symbol path). `CTRL+A/C/V/X/Z/R` editing shortcuts still
   work (guarded by `!isLetter`). (`onPrintingKeyDown`.)
4. **Single-tap SHIFT toggles 中/英** — a quick tap (&lt;200ms, no other key) on left **or** right
   SHIFT toggles Chinese/English. Right-SHIFT long-press still opens frequent candidates
   (time-distinguished). (`onKeyDown`/`onKeyUp` + a `shiftConsumed` flag.)
5. **Setting for #4** — a "Single-tap Shift toggles Chinese/English" switch on the physical-keyboard
   settings page (off by default). (`USER_ENABLE_SINGLE_SHIFT_MODE_SWITCH`.)
6. Version `4.0.10-luna6` (`versionCode 215`). Since luna6 the package name is
   `org.ghostsinthelab.apps.guilelessbopomofo.vr`, so this fork no longer collides with the
   official F-Droid / Google Play build, and releases are signed with a key used only for this
   fork. **Upgrading from luna5 or earlier:** uninstall the old one first
   (`adb uninstall org.ghostsinthelab.apps.guilelessbopomofo`), install luna6, then enable it
   again in the keyboard settings.

## Building without the NDK / Rust toolchain (jniLibs-swap)

Upstream builds libchewing from source via CMake + NDK + Rust (dictionary generation). To build
the app layer only, this fork **ships the prebuilt native libraries and dictionary data** and
removes the native build wiring:

- Prebuilt `libchewing.so` + `liblibchewing_android_jni.so` for all ABIs live under
  `app/src/main/jniLibs/<abi>/` (taken from the upstream release APK).
- Dictionary data (`tsi.dat`, `word.dat`, `swkb.dat`, `symbols.dat`, `word.csv`) under
  `app/src/main/assets/`.
- `app/build.gradle.kts` has the `externalNativeBuild`/`ndkVersion`/Rust `preBuild` tasks removed.

> **libchewing** is a separate project (LGPL-2.1). Its source is at
> <https://codeberg.org/chewing/libchewing>. To rebuild the native `.so` yourself, use upstream's
> original build system.

### Build

```bash
# needs: Android SDK (platforms;android-37.0, build-tools;37.0.0), JDK 17+
echo "sdk.dir=/path/to/Android/Sdk" > local.properties
./gradlew :app:assembleRelease   # -> app/build/outputs/apk/release/*-unsigned.apk (sign it yourself)
# or assembleDebug for a self-signed debug build
```

## Upstream

<https://github.com/hiroshiyui/GuilelessBopomofo> — please support the original project.
