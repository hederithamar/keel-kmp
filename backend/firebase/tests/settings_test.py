"""The settings the server decides (rules/50-settings.rules): `config/flags`, the feature flags. Anyone reads them,
even signed out; only whoever operates the app writes them."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

admin_uid, admin = account("admin@keel.dev", beta=False)
make_admin(admin_uid)
ana_uid, ana = account("ana@keel.dev")
new_uid, new = account("nueva@keel.dev", verified=False, beta=False)

check("without the document, reading it says it does not exist (not that it is forbidden)", read(None, "config/flags"), MISSING)
denied("turning something on without operating the app", commit(ana, write("config/flags", {"theme.curtain": b(False)})))
denied("nor without access", commit(new, write("config/flags", {"theme.curtain": b(False)})))
denied("nor signed out", commit(None, write("config/flags", {"theme.curtain": b(False)})))
allowed("whoever operates the app turns a flag off", commit(admin, write("config/flags", {"theme.curtain": b(False)})))
allowed("whoever is signed in reads it", read(ana, "config/flags"))
allowed("whoever does not have access yet", read(new, "config/flags"))
allowed("and whoever has not signed in (the sign-in screen has flags too)", read(None, "config/flags"))
check("it says what was written", fields(None, "config/flags"), {"theme.curtain": b(False)})
denied("changing it without operating the app", commit(ana, write("config/flags", {"theme.curtain": b(True)})))
denied("deleting it without operating the app", remove(ana, "config/flags"))
allowed("whoever operates the app deletes it: everything goes back to what the code says", remove(admin, "config/flags"))

done("Settings")
