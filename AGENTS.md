# For coding assistants

This repository's instructions are in [`CLAUDE.md`](CLAUDE.md): how to build and test, the architecture rules, and what
you must not touch. They apply to any assistant, not just Claude. Read them before changing anything.

The bare minimum, in case this is all you read:

- Everything in English: commented code, documentation and commits. The app's texts come from `config/texts`, in
  English and Spanish.
- Before calling something done: `tools/verify.sh` until "All passed." (on a Mac: elsewhere it skips iOS; GitHub only
  runs it on Linux), and anything that shows on screen, seen on a
  device or stated as not seen ([Testing](docs/testing.md)).
- `feature:*:impl` never depends on another `impl`. Nothing about a specific line of business goes into `foundation/`,
  `apps/shell` or the base's features.
- In a project born from this base, project code goes in its own files ([Who owns each file](docs/ownership.md)).
- Don't push, publish or delete anything unless asked. Don't write keys or secrets.

## Skills

Guided procedures live in [`.agents/skills/`](.agents/skills), one folder per skill with its `SKILL.md`. It is a single
folder for all tools: `.claude/skills` is a link to it; if your assistant looks for its skills elsewhere, link it the
same way (`ln -s ../.agents/skills <path>`).

| Skill | What it is for |
| --- | --- |
| [`walkthrough`](.agents/skills/walkthrough/SKILL.md) | Guide someone step by step right after they create a project from the base |
