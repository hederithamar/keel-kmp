# 001 · The base comes through git, it isn't published as a library

**Status:** in force.

## Context

Every project born from the base is independent, but the base keeps improving and projects want to receive that. There
were two paths: publish the base's modules as versioned libraries, or make each project a copy of the base that pulls
in what's new with `git merge`.

## Decision

The project is a clone with history. The base stays as the `base` remote (pull only: its push URL is unusable) and
the version goes up with `tools/update_base.sh vX.Y.Z`, which merges a tag, applies the declared migrations
(`config/migrations.toml`) and regenerates what is generated.

## Why

- A project can change any part of the base when it needs to, without waiting for a version or forking a library.
- There aren't twenty artifacts to publish and version: a tag is a version.
- What the base moves or renames travels as a migration and is applied automatically.

## What it costs

- A merge can conflict. That's why [009](009-project-code-in-its-own-files.md) exists: project code goes in files the
  base doesn't touch, and what is generated is never resolved by hand.
- Nothing stops a project from drifting so far that it can no longer update. That's its decision.
