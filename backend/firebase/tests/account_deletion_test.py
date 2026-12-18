"""Tests the request to delete another person's account in the emulator (rules/10-account.rules › accountDeletions):
only whoever operates the app asks for it, never for their own account nor another admin's, and nobody changes or
deletes it afterwards. The deletion itself is done by the `account_deletion_requested` function (test_account_deletion.py)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

admin_uid, admin = account("admin@keel.dev", name="Admin")
make_admin(admin_uid)
other_admin_uid, other_admin = account("admin2@keel.dev", name="Admin 2")
make_admin(other_admin_uid)
ana_uid, ana = account("ana@keel.dev")
luis_uid, luis = account("luis@keel.dev", name="Luis")


def ask(token, target, by=None, stamps=("at",), **change):
    """The request, as an admin screen would send it."""
    data = {"uid": s(target), "name": s("Ana"), "reason": s("spam"), "note": s("Fake account"), "by": s(by or admin_uid),
            "byName": s("Admin"), "state": s("pending"), **change}
    return commit(token, write(f"accountDeletions/{target}", {k: v for k, v in data.items() if v is not None},
                               stamps=stamps, exists=False))


denied("a person asking to delete another account", ask(ana, luis_uid, by=ana_uid))
denied("an admin asking for their own account", ask(admin, admin_uid))
denied("an admin asking for another admin's account", ask(admin, other_admin_uid))
denied("on behalf of another admin", ask(admin, luis_uid, by=other_admin_uid))
denied("with a reason that is not on the list", ask(admin, luis_uid, reason=s("boring")))
denied("already done", ask(admin, luis_uid, state=s("done")))
denied("for another uid than the document's", ask(admin, luis_uid, uid=s(ana_uid)))
denied("with an extra field", ask(admin, luis_uid, email=s("luis@keel.dev")))
denied("with a note of 501 characters", ask(admin, luis_uid, note=s("x" * 501)))
denied("with the date written by the app", ask(admin, luis_uid, stamps=(), at=later(0)))
allowed("an admin asking to delete an account", ask(admin, luis_uid))
allowed("without a note", ask(admin, ana_uid, note=None))

allowed("the admin reads the record", read(admin, f"accountDeletions/{luis_uid}"))
denied("the person cannot read it", read(luis, f"accountDeletions/{luis_uid}"))
denied("changing the record", patch(admin, f"accountDeletions/{luis_uid}", {"state": s("done")}))
denied("deleting the record", remove(admin, f"accountDeletions/{luis_uid}"))

done("Account deletion")
