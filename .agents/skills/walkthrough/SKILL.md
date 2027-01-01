---
name: walkthrough
description: Guided walkthrough of a project just created from the base (tools/new_project.py), step by step and checking each one, until the app runs with its identity, its logo, its roles and its first feature. Use it when someone has just set up a project, asks "where do I start?" or "what's next?", or wants to get to know the base.
---

# Walkthrough of a newly created project

Take the person from "I just created the project" to "my app runs with my stuff". One step at a time: say what it is
and what it is for, do it (or tell them what to do if it's theirs to do), **check that it worked** and ask whether to
continue. Don't skip ahead or explain everything at once. Answer in the person's language.

Before starting:

- Read `README.md` (the project's), `BASE.md` (what the base brings) and `docs/ownership.md`. What belongs to the base
  isn't edited: the project's goes in `project.properties`, `ProjectScreens.kt`, `config/` and `feature/<its own>/`.
- If `project.toml` doesn't exist, this isn't a project but the base: say so and offer to create one with
  `python3 -I tools/new_project.py <folder> --name "…" --id com.company.app`.
- Ask what the app will do in one sentence. With that you propose roles, optional modules and the first feature.

## The steps

1. **Is everything installed?** `tools/doctor.sh`. It says what is missing and how to get it. What asks for a password
   or an account (Xcode, Apple and Google accounts) the person does.
2. **See it run.** Without `local.properties` the app runs in demo mode, with no server: that's expected. Android:
   `./gradlew :apps:app-android:installDebug`; iOS: `tools/ios.sh run`; desktop:
   `./gradlew :apps:app-desktop:run`. Done when it opens and signs in with the demo account the screen shows.
3. **Its identity.** Go over `identity.properties` together: name, id (it doesn't change after publishing), site, email,
   owner and time zone. Whatever still has the example value (`example.com`, "Owner's name"), point it out.
4. **Its brand.** Colors in `identity.properties`; logo in `config/brand.toml` (shapes with SVG strokes in a 120
   square). Then `python3 -I tools/brand.py`, which warns if the factory logo or colors are still there, and
   re-record the catalog snapshots (`KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`).
   Done when the icon and the sign-in screen look like theirs.
5. **Its tagline and its texts.** `config/texts/project/` (the sign-in tagline is in `config/texts/brand.toml`). Then
   `python3 -I tools/texts.py`. Every text goes in all of the base's languages.
6. **Who can do what.** `config/roles.toml`: roles, levels (organization → branch → group) and permissions. Propose a
   model based on what the app does and confirm it before writing it: it's the person's decision. Then
   `python3 -I tools/roles.py && python3 -I tools/rules.py`.
7. **The optional modules.** `extras/README.md` says what there is (branches, local database, drawing, payments). They are turned
   on in `project.properties` and checked with `python3 -I tools/combinations.py --check`. Don't turn on what they
   won't use.
8. **Its first feature.** `python3 -I tools/new_feature.py <name> --title "…" --title-es "…"` and wire it in with the
   three lines it prints (all in project files). Done when `./gradlew :feature:<name>:impl:jvmTest` passes and the
   screen opens in the app.
9. **Its server.** Creating the Firebase project, downloading its files and filling in `local.properties` is done by
   the person (`backend/firebase/README.md` says how). You don't write keys or secrets. Done when the app signs in with
   a real account.
10. **Make everything pass.** `tools/verify.sh` until "All passed.". Then, their repository: `git remote add origin <url>`.
    Don't push anything unless they ask.

## When you finish

Summarize what got done, what is left with an example value and what the person has to do (accounts, keys,
publishing). Tell them that to pull in what's new from the base later it's `tools/update_base.sh <version>` and that
`CHANGELOG.md` says what each one brings.

## What you don't do

- You don't edit base files (`foundation/`, `apps/shell`, `tools/`, `KeelApp.kt`…): if something there is in the way, say so.
- You don't decide scope: roles, what gets charged, the license and what gets published are the person's.
- You don't accept permission or install prompts on their devices, and you don't type passwords or keys.
