"""Tests in the emulator the sections turned off from Firestore and who may see them (rules/60-sections.rules): only
whoever operates the app sets them and makes the lists; each person only learns which lists they are on."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

admin_uid, admin = account("admin@keel.dev", name="Admin")
make_admin(admin_uid)
ana_uid, ana = account("ana@keel.dev")
luis_uid, luis = account("luis@keel.dev", name="Luis")
new_uid, new = account("new@keel.dev", beta=False)


def put(token, path, data, stamps=("at",), **change):
    return commit(token, write(path, {k: v for k, v in {**data, **change}.items() if v is not None}, stamps=stamps))


def section(token, sid="screen~gifts", stamps=("at",), **change):
    return put(token, f"sections/{sid}", {"key": s("screen/gifts"), "title": s("Gifts"), "message": s("Soon"), "hidden": b(True),
                                          "by": s(admin_uid), "byName": s("Admin")}, stamps, **change)


# ---------- Turning a section off ----------
denied("turning a section off without operating the app", section(ana, by=s(ana_uid)))
denied("on behalf of someone else", section(admin, by=s(ana_uid)))
denied("with an id that is not its key", section(admin, sid="gifts"))
denied("without a title", section(admin, title=s("")))
denied("with a message of 301 characters", section(admin, message=s("x" * 301)))
denied("with an extra field", section(admin, email=s("ana@keel.dev")))
denied("with the date written by the app", section(admin, stamps=(), at=later(0)))
denied("with an end date already past", section(admin, until=later(-1)))
denied("for no list at all", section(admin, openTo=arr()))
denied("for a list and with an end date: it would open to everyone", section(admin, openTo=arr(s("team")), until=later(1)))
allowed("with an end date", section(admin, until=later(1)))
allowed("only for a list", section(admin, openTo=arr(s("team"))))
allowed("whoever is signed in reads them", query(ana, "sections")[0])
allowed("also without access yet", query(new, "sections")[0])
denied("signed out, no", query(None, "sections")[0])
denied("removing one without operating the app", remove(ana, "sections/screen~gifts"))
allowed("whoever operates the app removes it", remove(admin, "sections/screen~gifts"))

# ---------- The lists ----------
LIST = {"name": s("Team"), "by": s(admin_uid), "byName": s("Admin")}
denied("making a list without operating the app", put(ana, "viewerLists/team", LIST, by=s(ana_uid)))
denied("a list without a name", put(admin, "viewerLists/team", LIST, name=s("")))
allowed("whoever operates the app makes one", put(admin, "viewerLists/team", LIST))
denied("a person reads what a list is called", read(ana, "viewerLists/team"))

VIEWER = {"uid": s(ana_uid), "name": s("Ana"), "lists": arr(s("team")), "by": s(admin_uid)}
denied("adding myself to a list", put(ana, f"viewers/{ana_uid}", VIEWER, by=s(ana_uid)))
denied("with another person's uid", put(admin, f"viewers/{luis_uid}", VIEWER))
denied("on no list", put(admin, f"viewers/{ana_uid}", VIEWER, lists=arr()))
allowed("whoever operates the app adds a person", put(admin, f"viewers/{ana_uid}", VIEWER))
allowed("the person reads which ones they are on", read(ana, f"viewers/{ana_uid}"))
denied("another person does not", read(luis, f"viewers/{ana_uid}"))
check("whoever is on none learns that, not that it is forbidden", read(luis, f"viewers/{luis_uid}"), MISSING)
denied("a person asks who is on them", query(ana, "viewers")[0])
allowed("whoever operates the app does", query(admin, "viewers")[0])
denied("deleting another person's", remove(luis, f"viewers/{ana_uid}"))
allowed("deleting my own, with my account", remove(ana, f"viewers/{ana_uid}"))

done("Sections")
