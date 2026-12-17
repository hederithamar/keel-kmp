# 007 · Texts go in TOML, with English as the base

**Status:** in force.

## Context

Texts were written in Spanish inside the code. For the base to serve any project they had to come out of there, be
translated and be changeable without touching screens.

## Decision

Each section is a file in `config/texts/` with each text in all languages; `tools/texts.py` generates `Texts` (and
the server's texts). English is the base language and Spanish the second. A project's go in
`config/texts/project/`.

## Why

- A text on screen that doesn't go through `Texts` is an error the build flags (except what is marked `fixed-text`).
- A text can't be missing a language: the generator fails.
- A project's texts don't conflict with the base's on update: they are in another folder.
- English as the base because it is what whoever arrives at a repo without knowing it expects; the product can ship in
  whatever language.

## What it costs

- Each platform's own text resources aren't used: plurals and formats are resolved in `Texts`.
