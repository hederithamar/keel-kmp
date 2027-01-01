# Decisions

Why the base is the way it is. One page per decision: what was decided, what was discarded and what it costs. It helps
us avoid reopening what is already settled and know what would have to change if it ever stops being a good fit.

A new decision is one more file (`NNN-title.md`, with the next number) and its row here. One that changes isn't
deleted: it is marked **Replaced by NNN** and the new one says why.

| # | Decision | Status |
| --- | --- | --- |
| [001](001-the-base-comes-through-git.md) | The base comes through git, it isn't published as a library | In force |
| [002](002-roles-in-one-file.md) | Roles and permissions come from a file, not from code | In force |
| [003](003-optional-modules-in-the-same-repo.md) | Optional modules live in the same repo, turned off | In force |
| [004](004-navigation-3.md) | Navigation is Navigation 3 | In force |
| [005](005-payments-the-server-decides.md) | In payments, the server decides access and the provider is a plug | In force |
| [006](006-sqldelight.md) | The local database is SQLDelight | In force |
| [007](007-texts-in-toml.md) | Texts go in TOML, with English as the base | In force |
| [008](008-one-module-per-provider.md) | One module per external provider, with its version that does nothing | In force |
| [009](009-project-code-in-its-own-files.md) | Project code goes in files the base doesn't ship | In force |
| [010](010-changing-a-role.md) | Someone's role is changed only where they already have another | In force |
| [011](011-the-base-lives-in-foundation.md) | The base's modules live in `foundation/`; `core/` is the project's | In force |
| [012](012-several-apps-from-the-same-code.md) | Several apps from the same code, each with its identity | In force |
| [013](013-the-server-decides-who-gets-content.md) | The server decides who gets private content | In force |
| [014](014-screens-can-be-replaced.md) | A screen can be replaced; what it does stays in the base | In force |
