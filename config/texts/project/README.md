# Your project's texts

This is where **your** app's texts go, in `.toml` files with the same format as the base's (`config/texts/*.toml`;
the details are at the top of `tools/texts.py`). The base does not touch this folder: updating it does not clash with
what is yours.

- **New texts**: create `orders.toml` and you get `Texts.Orders`.
- **Changing the base's wording**: a file with the same name as the base's (`login.toml`) and the same key; yours
  wins.
- **Another language**: add the language key (`fr = "…"`) to the texts, in files with the same name as the base's.
  What you do not translate comes out in English.
- **Fewer languages**: `languages.toml` with `only = ["es"]` keeps only those (the first one is the fallback): the
  app, iOS, Android and the server's notices stop offering the others, and your own texts only need the first one.

After editing: `python3 -I tools/texts.py`.
