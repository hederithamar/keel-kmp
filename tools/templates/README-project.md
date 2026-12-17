# {{name}}

<!-- This README belongs to your project: the base does not touch it again. What the base brings is in BASE.md. -->

What {{name}} is and who it is for, in two or three lines. *(Write it yourself.)*

App for Android, iOS and desktop (`{{id}}`), built on the [Keel](BASE.md) base.

## Getting started

You need JDK 21 and, for iOS, a Mac with Xcode. `tools/doctor.sh` tells you what is missing.

```bash
./gradlew :apps:app-android:installDebug
```

```bash
tools/ios.sh run
```

```bash
./gradlew :apps:app-desktop:run
```

Without `local.properties` the app runs in demo mode, with no server. To connect it to yours, copy
`local.properties.example` to `local.properties` and fill in the keys.

## Where everything is

| What | Where |
| --- | --- |
| Name, id, version and colors | `identity.properties` |
| The logo | `config/brand.toml` |
| Roles and permissions | `config/roles.toml` |
| The project's texts, in each language | `config/texts/project/` |
| What the app sells | `config/plans.toml` |
| The optional modules it uses and the modules that go into the app | `project.properties` |
| Your screens, connected to the app | `apps/app-shared/.../ProjectScreens.kt` |
| Your screens | `feature/` (a new one: `python3 -I tools/new_feature.py`) |
| The rules for your collections | `backend/firebase/rules/90-project.rules` |

## Before every commit

```bash
tools/verify.sh
```

## License

*(Choose the license for {{name}} and put it in `LICENSE`; while there is none, nobody else can use this code.)* The
base it is born from is Apache-2.0: its license is in [`LICENSE-BASE`](LICENSE-BASE) and its notice in [`NOTICE`](NOTICE),
and both are kept. It does not oblige you to publish what is yours or to use the same license.

## Publishing

*(Write here how {{name}} is published: to which Firebase project, with which store accounts and who does it.)*

## Bringing in what is new in the base

```bash
tools/update_base.sh v0.2.0
```

What each version brings: `CHANGELOG.md`. This file does not change when updating; `BASE.md` does, so that it always
says what the base you have brings.

## More

- [What the base brings](BASE.md) and its [recipes](docs/recipes.md).
- [Who owns each file](docs/ownership.md): what you edit and what comes from the base.
- [How it is tested](docs/testing.md) and [troubleshooting](docs/troubleshooting.md).
