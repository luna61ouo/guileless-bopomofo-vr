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
   settings page (**on by default** since luna10). (`USER_ENABLE_SINGLE_SHIFT_MODE_SWITCH`.)
6. **Wrong syllables stay visible** — libchewing silently drops a syllable that has no matching
   character when its tone key is pressed; fast typing can lose several in a row. The fork detects
   the swallow and re-feeds the Bopomofo so it stays in the buffer for correction (like Microsoft
   Zhuyin). Dachen layout only. (`ChewingUtil.snapshotSyllable()/restoreSyllableIfSwallowed()`.)
7. **Learned phrases actually get saved** — libchewing only writes the user dictionary on a graceful
   `chewing_delete()`, but Horizon OS kills the IME service without `onDestroy`. The fork flushes
   the dictionary when the keyboard is hidden and something was committed. (`onWindowHidden()`.)
8. **Floating keyboard** — the IME no longer pushes the app window up while the composing /
   candidate rows grow (Quest panels were being shoved off-screen). Switch on the physical-keyboard
   settings page, **on by default**. (`onComputeInsets()`, `USER_ENABLE_FLOATING_IME`.)
9. **Mixed English / Bopomofo typing (中英混打)** — switch on the physical-keyboard settings page,
   **off by default**. Dachen layout, physical keyboard only. Just type; text shows as English
   until the keys spell a syllable:
   - A tone key (`3 4 6 7`) ends a syllable. Keys before it may be in **any order** — each
     Dachen key belongs to exactly one slot (initial / medial / final), so `lc3` = `cl3` = 好.
   - From the tone key the fork walks back, stops when a slot is filled twice (the key nearer the
     tone wins), and takes the longest valid syllable. **Everything before it is dropped** as noise
     (`dcl3`, `asdjakfcl3`, even `hellocl3` → 好).
   - **Space** is both the 1st tone and a word separator: it becomes the 1st tone only if the whole
     pending run is exactly one valid syllable (any order, nothing dropped); otherwise the text is
     sent as English with the space.
   - **Enter** sends the pending text as English.
   - Known trade-offs (Chinese first): a few short English words become Chinese with a trailing
     space (`u`→一, `no`/`on`→塞, `up`→因), and digit runs can spell syllables (`104`→辦) —
     press Enter to keep them as English.
   - Code: `mixed/MixedComposer.kt` (pure Kotlin, unit-tested in `MixedComposerTest`), wired in
     `GuilelessBopomofoService` (`handleMixedChar`, `handleMixedFunctionKey`).
10. Version `4.0.10-luna10` (`versionCode 219`). Since luna6 the package name is
   `org.ghostsinthelab.apps.guilelessbopomofo.vr`, so this fork no longer collides with the
   official F-Droid / Google Play build, and releases are signed with a key used only for this
   fork. **Upgrading from luna5 or earlier:** uninstall the old one first
   (`adb uninstall org.ghostsinthelab.apps.guilelessbopomofo`), install the new one, then enable
   it again in the keyboard settings. luna6 and later upgrade in place.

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
