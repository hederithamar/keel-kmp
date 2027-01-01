# 014 · A screen can be replaced; what it does stays in the base

**Status:** in force.

## Context

Every project born from the base ends up with its own design system, and it keeps changing. With `AppLook` the base's screens
take its colors and typefaces, but not its shape: for another sign-in, or another Profile, the base had to be edited, and every update
brought conflicts.

## Decision

- Each screen of the base is two things: what it does (its ViewModel and what connects it) and how it is drawn. In between there is a
  contract in the feature's `api`: a `…State` with what there is to show and `…Actions` with what the person can do. It knows
  nothing about colors or components.
- A project draws it with its `…Design`, contributed as a `ScreenDesign`. Without one, the base's is drawn, which receives
  exactly the same.
- Whole screens are replaced, not components. `AppLook` stays for whoever only wants to change the look.

## Why

- Replacing components (a button, a field) ties every project to the base's list of pieces and their parameters. A screen asks for
  much less: what it shows and what it does changes far less often than how it looks.
- The contract is checked by the base's own screen, which goes through it too: nothing can work only in the base.

## What it costs

- The state and the actions are public names: changing them follows the rules in [the migrations](../../config/migrations.toml).
  What is added carries a default value.
- A project with its own screen does not get what the base's adds later: `CHANGELOG.md` says when a state or an action is added.
- The sheets and notices the shell puts on top ("Update the app", "Not available", the tour) follow `AppLook` and cannot be
  replaced yet.
