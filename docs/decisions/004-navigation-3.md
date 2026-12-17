# 004 · Navigation is Navigation 3

**Status:** in force.

## Context

The base navigated with Navigation Compose (a graph of routes and a `NavController`). Navigation 3 proposes something
else: the stack is a list of routes that the app owns and each route is drawn with its entry.

## Decision

It was migrated to Navigation 3. The stack is moved by the `Navigator` in `foundation/navigation`; a route is a
`@Serializable` that implements `NavKey`; each feature registers its screen with `fun NavScreens.xScreen(...)`.

## Why

- The stack is plain state: it can be read, tested and saved the same way on Android, iOS and desktop.
- A feature doesn't receive the navigator: its exits are callbacks and the app decides where they lead, which was
  already the rule.

## What it costs

- It's newer: fewer examples and APIs that may still move between versions.
