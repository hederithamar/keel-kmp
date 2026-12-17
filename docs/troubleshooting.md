# Troubleshooting

What has already happened to us while building the base, with its cause and its fix. First run `tools/doctor.sh`: it
checks what is installed.

## When building

| What you see | Why | What to do |
| --- | --- | --- |
| Gradle fails at startup or asks for another Java version | It needs JDK 21 | `export JAVA_HOME=<your JDK 21>` before `./gradlew` |
| `SDK location not found` | `ANDROID_HOME` is missing | `export ANDROID_HOME=$HOME/Library/Android/sdk` (or `sdk.dir` in `local.properties`) |
| `Task 'compileDebugKotlinAndroid' not found` in a module | Multiplatform modules use another name | `./gradlew :foundation:designsystem:compileAndroidMain` |
| Xcode: "does not contain a scheme named "iosApp"" | The scheme is called `App` | Use the `App` scheme of `iosApp/iosApp.xcodeproj` |
| `No space left on device` and nothing runs | The `build` folders of a project like this weigh several GB | Delete the project's `build/` folders and `~/.gradle/caches/build-cache-1` |
| Metro: a binding is missing | Something is injected and nobody provides it | The error says which; check that the module that provides it is in the dependencies of `apps/app-shared` |
| I changed a detekt rule and nothing changes | The Gradle daemon keeps the previous jar | `./gradlew --stop` and run again |
| detekt flags `MaterialOutsideDesignSystem` | A Material component that already has its `Keel*` | Use the one from `foundation/designsystem`; if it really doesn't apply, `@file:Suppress` with the reason |
| `texts.py --check` says there is a loose text | A sentence written in code | Move it to `config/texts/<section>.toml` and run `python3 -I tools/texts.py` |
| `CatalogSnapshotTest` fails | How a component looks changed (or the project's theme did) | Look at `foundation/designsystem/build/snapshot-diffs/`; if it's on purpose, re-record with `KEEL_SNAPSHOTS_RECORD=1` |

## When running

| What you see | Why | What to do |
| --- | --- | --- |
| The app opens with sample data and nothing is saved | Without `local.properties`, it uses the fake backend (in memory) | That's expected for trying things out; for a real server, [`backend/firebase/README.md`](../backend/firebase/README.md) |
| Every launch repeats the welcome | The fake backend forgets everything on close | Same as above |
| Profile › Debug doesn't show up | It only shows in test builds | Android: `debug` build. iOS: Debug configuration. Desktop: `KEEL_DEBUG=1` |
| The rules tests fail with network errors | The emulator is local and the shell goes out through a proxy | `backend/firebase/tests/run.sh` already removes the proxy; run them with that script |
| On old Android (API 30) the status bar time is unreadable | Two ways to ask for light or dark icons | Both are already set (`StatusBarIcons.android.kt`); if you add a screen with a dark header use `LightStatusBarIcons` |
| The keyboard doesn't show up in the iOS simulator | The simulator uses the Mac's keyboard | In the simulator: I/O › Keyboard › Toggle Software Keyboard |
| A changed flag "does nothing" in the store version | On purpose: a store version ignores what was changed in Debug | Change its `default` in the `FeatureFlag` |

## Debugging Kotlin from Xcode

Before setting a breakpoint, what is enough for almost everything:

- Kotlin's `println` shows up in Xcode's console, and a Kotlin failure arrives with its trace.
- Compile the Kotlin side on its own first, which gives clearer errors than Xcode:
  `./gradlew :apps:app-shared:compileKotlinIosSimulatorArm64`.
- Whatever can be tested without iOS, test it in `commonTest`: it runs in seconds and with a debugger in the IDE.

### Breakpoints in Kotlin code

The test app (Debug) carries the Kotlin symbols, so Xcode's debugger (LLDB) understands the `.kt` files without
installing anything. The only thing Xcode doesn't do on its own is let you click in the margin of a `.kt`: the
breakpoint is set by file name and line.

**From Xcode:** run the app (⌘R), pause (the ⏸ button in the debug bar) and in the console below type:

```
breakpoint set --file LoginViewModel.kt --line 49
continue
```

When it gets there Xcode stops, opens the file at that line and shows the stack with the Kotlin frames. To remove it:
`breakpoint delete 1`.

**Without opening Xcode** (the same thing, from the terminal, with the app already open in the simulator through
`tools/ios.sh run`):

```bash
xcrun lldb -p "$(pgrep -f App.app/App)" -o "breakpoint set --file LoginViewModel.kt --line 49" -o continue
```

What you will and won't see:

- **Yes:** the exact line, the file, and the full stack (`bt`) with each Kotlin function by name.
- **No:** the contents of objects. Without a plugin, a Kotlin variable looks like a pointer
  (`(ObjHeader *) intent = 0x…`). Reading them takes a plugin like `xcode-kotlin` (from Touchlab), which also lets you
  set breakpoints with a click. We haven't installed it in this base.
- Debug version only: the store version doesn't carry these symbols.

**Tested this way:** in the simulator, with LLDB from the terminal, the breakpoint at `LoginViewModel.kt:49` was
resolved and the app stopped there when tapping "Sign in", with the full Kotlin stack. From the Xcode window and on a
real iPhone it wasn't tested (they use the same LLDB).
