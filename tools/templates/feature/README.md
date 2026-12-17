# Templates for a new feature

This is where what `python3 -I tools/new_feature.py <name> --title …` creates comes from: each `.tmpl` file is a file
of the feature, at the same path where it will end up.

- In the paths, `__name__` is the name (`orders`) and `__Name__` the same with a capital letter (`Orders`).
- Inside the files: `{{name}}`, `{{Name}}`, `{{title}}` and `{{title_es}}` (the titles as they are) and
  `{{title_quoted}}` and `{{title_es_quoted}}` (in quotes, ready for a `.toml`).
- `texts/__name__.toml.tmpl` is its texts: in a project they go to `config/texts/project/`, in the base to `config/texts/`.

**In your project do not edit this folder** (it belongs to the base and would clash when updating): copy
`tools/templates/feature` to `tools/templates/project/feature` and change the copy. If that folder exists, the
generator uses yours.

To see what would be created without writing anything: `--dry-run`.
