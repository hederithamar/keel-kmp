# Audio (`:foundation:audio`)

The app's audio player: there is only one (`AudioPlayer`, `@SingleIn(AppScope::class)`), so two things never play at
once. It keeps playing with the screen off or outside the app, with its controls in the notification (Android) or on
the lock screen (iPhone). The base doesn't use it on any screen: it is ready for your project's feature that plays
something (a voice message, an episode, a spoken guide).

| Platform | How it plays | Outside the app |
|---|---|---|
| Android | ExoPlayer (Media3) | `KeelAudioService` (`MediaSessionService`): notification with controls, lock screen, headphones |
| iPhone | `AVPlayer` | Lock screen: pause, 15 s back and forward, and skip part. The app needs the `audio` background mode in its `Info.plist` |
| Desktop | It doesn't play: `play` reports `failed` | — |

## How to use it

Inject `AudioPlayer`, build an `AudioTrack` and listen to `state`:

```kotlin
player.play(
    AudioTrack(
        id = "welcome",
        url = "https://example.com/audio/welcome.m4a",
        title = "Welcome",
        artist = "Downtown Branch",
        parts = listOf(AudioPart(0.0, "Introduction"), AudioPart(42.0, "Hours")),
    ),
)
player.state.collect { s -> /* s.playing, s.position, s.duration, s.loading, s.ended, s.failed */ }
```

- `toggle()`, `seekTo(seconds)`, `setSpeed(speed)`, `stop()` and `duck(on)` (lowers the volume while the person
  types, without pausing).
- `AudioTrack.partAt(position)` says which part is playing; `skipTarget(position, forward, duration)`, where
  "previous" and "next" lead.
- `AudioFiles` stores an audio so it can be heard without internet: `download(id, url, session, progress)`, `local(id)` and
  `remove(id)`. `play` uses the stored file (`AudioTrack.file`, by default its `id`) if it exists.
- **Audio that only some people get:** `AudioTrack.session` and the `session` of `download` (null if anyone can download it).
  Android sends it in `Authorization`; the iPhone's player sends it in the `session` cookie, because `AVPlayer` has no public
  way to send headers. The server has to read both, as the [content gate](../../backend/cloudflare/README.md) does.
  `HostedContent.source(path)` gives the address and the session together.
- `AudioSpeeds` are the speeds on offer; `speedLabel` ("1.25×") and `clock` ("3:12") give the bar's texts.

## What each app provides

- **Android:** call `AndroidAudio.init(context)` in `Application.onCreate` and declare `KeelAudioService` and the
  `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permissions in its manifest (see `apps/app-android`,
  which depends on this module just for that).
- **iOS:** the `audio` background mode in the Xcode project.
- **Your feature:** add `projects.foundation.audio` to its `build.gradle.kts`; `AudioBindings` already puts `AudioPlayer` in
  the graph.

## Gotchas

- **Without `AndroidAudio.init`, `play` reports `failed` and doesn't crash.**
- **The position is read every 250 ms** while playing (`AudioState.position`).
- **The parts** (`AudioTrack.parts`) show up in the notification and on the lock screen, and ⏮ ⏭ skip between parts
  (Android: `ChapterPlayer`, a `ForwardingPlayer` in the session; iPhone: `nextTrackCommand`). "Previous" after 3
  seconds goes back to the start of the part, not to the one before.
- **What is stored doesn't go in the cache** but in the app's folder (`filesDir/audio` on Android, Application Support
  on iOS), so the system doesn't delete it.
- **`duration` is 0 while it isn't known.**

## Tests

`./gradlew :foundation:audio:jvmTest` runs `AudioTrackTest`: which part is playing, where "previous" and "next" skip to, the
clock, the speeds and the stored file's name. The real sound is checked on the phone and in the simulator.
