# How to contribute to Keel

Keel is a base: whatever lands here reaches every project that starts from it. So a change gets thought through
twice: does it serve any project? what does it ask of whoever already has one?

## Before you start

```bash
tools/doctor.sh
```

It tells you what you still need to install and how. Tool versions are in [`.tool-versions`](.tool-versions).

## While you work

- Read [`CLAUDE.md`](CLAUDE.md): these are the architecture rules, whether you are a person or an assistant.
- Start a new feature with `python3 -I tools/new_feature.py <name> --title "…"`.
- No text for the user goes in code: `config/texts`, in English and Spanish.
- A feature doesn't depend on another: its exits are callbacks and the app decides where they lead.
- Nothing specific to one customer: names, logos, colors and brand texts are set by each project.

## Before opening the PR

```bash
tools/verify.sh
```

It's the same thing GitHub runs on every PR. It must say "All passed.".

- **If a child project has to do something when it updates** (move a file, rename a key), note it in
  [`config/migrations.toml`](config/migrations.toml) and in [`CHANGELOG.md`](CHANGELOG.md), under "Unreleased".
- **If what the app stores on the phone changes**, add a `StoreMigration` so whoever already has it installed
  doesn't lose their data.
- **If you change what a document describes**, update it in the same PR.

## Commits

The title says what changed for the person using the app (or for whoever starts from the base), in English; the
body says why. One commit per change that stands on its own.

## Versions

Versions are `vX.Y.Z` tags ([SemVer](https://semver.org/)). The first number goes up for what forces a child project
to change its code; the second, for what is new and doesn't break; the third, for fixes.
