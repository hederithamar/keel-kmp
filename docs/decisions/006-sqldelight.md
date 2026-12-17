# 006 · The local database is SQLDelight

**Status:** in force.

## Context

To store lists and work offline we needed a local database on all four platforms. The options were Room (already
multiplatform) and SQLDelight.

## Decision

SQLDelight, as an optional module (`extras/database`), with the asynchronous API (`generateAsync`), each version's
schema saved in the repo and `verifyMigrations` turned on.

## Why

- **Reach:** it also covers web (wasm), which Room doesn't.
- Queries are SQL that the build checks: a column mistake shows up at compile time.
- Migrations verify themselves: the build takes each saved schema up to today's and fails if they don't match.

## What it costs

- SQL is written by hand, and a new column goes at the end of the table so the migration matches the schema.
- On web the database lives in memory: what is saved doesn't survive a page reload.
