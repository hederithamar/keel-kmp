"""Tests access in the emulator while the app is closed (rules/10-account.rules and hasAccess() in 00-common.rules):
who is admin, who creates an access code, how it is redeemed (only once, valid, in the same commit that grants
access) and what can be done signed in but without access or without a confirmed email."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

admin_uid, admin = account("admin@keel.dev", beta=False)
make_admin(admin_uid)
ana_uid, ana = account("ana@keel.dev")                              # already has access
newcomer_uid, newcomer = account("newcomer@keel.dev", verified=False, beta=False)  # just created
other_uid, other = account("other@keel.dev", beta=False)

# ---------- Whoever operates the app ----------
allowed("asking whether I am admin (I am)", read(admin, f"admins/{admin_uid}"))
check("asking whether I am admin (I am not): 404, not 403", read(ana, f"admins/{ana_uid}"), MISSING)
denied("asking whether another account is admin", read(ana, f"admins/{admin_uid}"))
denied("listing the admins", query(ana, "admins")[0])
denied("making myself admin", commit(ana, write(f"admins/{ana_uid}", {"uid": s(ana_uid)})))
denied("making myself admin without access", commit(newcomer, write(f"admins/{newcomer_uid}", {"uid": s(newcomer_uid)})))
denied("an admin makes another account admin from the app", commit(admin, write(f"admins/{ana_uid}", {"uid": s(ana_uid)})))
denied("an admin removes themselves from the app", remove(admin, f"admins/{admin_uid}"))

# ---------- Creating access codes ----------


def invite(token, uid, code, days=7, exists=False, **extra):
    data = {"kind": s("beta"), "createdBy": s(uid), "createdByName": s("Admin"), "expiresAt": later(days), "usedBy": NULL, **extra}
    return commit(token, write(f"invites/{code}", {k: v for k, v in data.items() if v is not None}, stamps=["createdAt"], exists=exists))


allowed("the admin creates an access code", invite(admin, admin_uid, "ACCESS0001"))
allowed("the admin creates another", invite(admin, admin_uid, "ACCESS0002"))
allowed("the admin creates one more", invite(admin, admin_uid, "ACCESS0003"))
denied("creating a code without being admin", invite(ana, ana_uid, "ACCESS0099"))
denied("creating a code without access", invite(newcomer, newcomer_uid, "ACCESS0099"))
denied("creating a code signed out", invite(None, "nobody", "ACCESS0099"))
denied("a code in another account's name", invite(admin, ana_uid, "ACCESS0099"))
denied("a code of more than 14 days", invite(admin, admin_uid, "ACCESS0099", days=15))
denied("an already expired code", invite(admin, admin_uid, "ACCESS0099", days=-1))
denied("a code with no expiry", invite(admin, admin_uid, "ACCESS0099", expiresAt=None))
denied("a code born used", invite(admin, admin_uid, "ACCESS0099", usedBy=s(ana_uid)))
denied("a 7-character code", invite(admin, admin_uid, "ACCESS1"))
denied("a code with lowercase letters", invite(admin, admin_uid, "access0099"))
denied("an access code with a scope", invite(admin, admin_uid, "ACCESS0099", branch=s("centro")))
denied("a code of a kind nobody defined", invite(admin, admin_uid, "ACCESS0099", kind=s("superadmin")))
denied("a code without the server date", commit(admin, write("invites/ACCESS0099", {
    "kind": s("beta"), "createdBy": s(admin_uid), "expiresAt": later(7), "usedBy": NULL}, exists=False)))
denied("rewriting a code that already exists", invite(admin, admin_uid, "ACCESS0001", exists=None))

status, docs = query(admin, "invites")
check("the admin lists the codes", (status, len(docs)), (OK, 3))
denied("listing the codes without being admin", query(ana, "invites")[0])
allowed("seeing a code I hold (to know what I redeem), even without access", read(newcomer, "invites/ACCESS0001"))
check("a code that does not exist: 404", read(newcomer, "invites/NOSUCH0001"), MISSING)
denied("seeing a code signed out", read(None, "invites/ACCESS0001"))

# ---------- Without access ----------
seed("reactions/notice~a1", {"count": i(3)})
seed("retired/news~n1", {"kind": s("news"), "id": s("n1"), "purge": b(False)})
seed("notices/a1", {"title": s("Aviso"), "createdBy": s(ana_uid)})
check("without access, my betaTesters does not exist: 404, not 403", read(newcomer, f"betaTesters/{newcomer_uid}"), MISSING)
denied("seeing whether another account has access", read(newcomer, f"betaTesters/{ana_uid}"))
denied("without access I do not read what the app shares (counts)", read(newcomer, "reactions/notice~a1"))
denied("without access I do not read what is retired", query(newcomer, "retired")[0])
allowed("with access I do read the counts", read(ana, "reactions/notice~a1"))
allowed("with access I do read what is retired", query(ana, "retired")[0])
allowed("the admin gets in without betaTesters", read(admin, "reactions/notice~a1"))

# ---------- Redeeming ----------


def redeem(token, uid, code, tester=True, mark=True, used_by=None, stamp_used=True, tester_fields=None):
    """Like FirestoreAccessRepository.redeem: creates betaTesters/{uid} and marks the code, in one commit."""
    writes = []
    if tester:
        writes.append(write(f"betaTesters/{uid}", tester_fields or {"uid": s(uid), "invite": s(code)}, stamps=["createdAt"], exists=False))
    if mark:
        writes.append(write(f"invites/{code}", {"usedBy": s(used_by or uid)}, mask=["usedBy"], stamps=["usedAt"] if stamp_used else []))
    return commit(token, *writes)


denied("giving myself access without a code", commit(newcomer, write(f"betaTesters/{newcomer_uid}", {"uid": s(newcomer_uid)}, stamps=["createdAt"], exists=False)))
denied("giving myself access without marking the code", redeem(newcomer, newcomer_uid, "ACCESS0001", mark=False))
denied("marking the code without giving myself access (burning it)", redeem(newcomer, newcomer_uid, "ACCESS0001", tester=False))
denied("giving myself access with a code that does not exist", redeem(newcomer, newcomer_uid, "NOSUCH0001"))
denied("marking the code in another account's name", redeem(newcomer, newcomer_uid, "ACCESS0001", used_by=other_uid))
denied("giving another account access with my session", commit(newcomer,
       write(f"betaTesters/{other_uid}", {"uid": s(other_uid), "invite": s("ACCESS0001")}, stamps=["createdAt"], exists=False),
       write("invites/ACCESS0001", {"usedBy": s(newcomer_uid)}, mask=["usedBy"], stamps=["usedAt"])))
denied("redeeming without the server time on the code", redeem(newcomer, newcomer_uid, "ACCESS0001", stamp_used=False))
denied("redeeming with an extra field in the access", redeem(newcomer, newcomer_uid, "ACCESS0001",
       tester_fields={"uid": s(newcomer_uid), "invite": s("ACCESS0001"), "via": s("existing")}))
denied("redeeming pointing the access at another code", commit(newcomer,
       write(f"betaTesters/{newcomer_uid}", {"uid": s(newcomer_uid), "invite": s("ACCESS0002")}, stamps=["createdAt"], exists=False),
       write("invites/ACCESS0001", {"usedBy": s(newcomer_uid)}, mask=["usedBy"], stamps=["usedAt"])))
denied("redeeming and changing the code's expiry along the way", commit(newcomer,
       write(f"betaTesters/{newcomer_uid}", {"uid": s(newcomer_uid), "invite": s("ACCESS0001")}, stamps=["createdAt"], exists=False),
       write("invites/ACCESS0001", {"usedBy": s(newcomer_uid), "expiresAt": later(300)}, mask=["usedBy", "expiresAt"], stamps=["usedAt"])))

seed("invites/EXPIRED001", {"kind": s("beta"), "createdBy": s(admin_uid), "expiresAt": later(-1), "usedBy": NULL})
denied("redeeming an expired code", redeem(newcomer, newcomer_uid, "EXPIRED001"))
# A code of another kind (role codes, added by 30-roles.rules) does not give app access.
seed("invites/ROLECODE01", {"kind": s("staff"), "createdBy": s(admin_uid), "expiresAt": later(7), "usedBy": NULL})
denied("getting into the app with a code that is not an access code", redeem(newcomer, newcomer_uid, "ROLECODE01"))

allowed("redeeming a valid code, without a confirmed email", redeem(newcomer, newcomer_uid, "ACCESS0001"))
used = fields(newcomer, "invites/ACCESS0001")
check("the code ends up in my name", used.get("usedBy", {}).get("stringValue"), newcomer_uid)
check("and with the time it was used", "timestampValue" in used.get("usedAt", {}), True)
allowed("with access now I read my betaTesters", read(newcomer, f"betaTesters/{newcomer_uid}"))
allowed("with access now I read what the app shares", read(newcomer, "reactions/notice~a1"))
denied("another account redeems the same code", redeem(other, other_uid, "ACCESS0001"))
check("redeeming again myself does not go through: my access already exists", redeem(newcomer, newcomer_uid, "ACCESS0002") in (DENIED, CONFLICT), True)
check("and that code is still free", "nullValue" in fields(admin, "invites/ACCESS0002").get("usedBy", {}), True)
denied("burning another code while already having access", redeem(newcomer, newcomer_uid, "ACCESS0002", tester=False))
denied("freeing a used code", commit(newcomer, write("invites/ACCESS0001", {"usedBy": NULL}, mask=["usedBy"])))
denied("changing my access afterwards", commit(newcomer, write(f"betaTesters/{newcomer_uid}", {"uid": s(newcomer_uid), "invite": s("ACCESS0001"), "vip": b(True)})))
allowed("another account redeems a different code", redeem(other, other_uid, "ACCESS0002"))

# ---------- Confirmed email: for what others see ----------


def report(token, uid):
    """A report (something others see): requires access and a confirmed email."""
    return commit(token, write(f"reports/{uid}_notices_a1", {
        "kind": s("notice"), "targetPath": s("notices/a1"), "title": s("Aviso"), "author": s("Ana"), "authorUid": s(ana_uid),
        "reason": s("spam"), "reporterUid": s(uid), "status": s("pending")}, stamps=["createdAt"], exists=False))


denied("with access but without a confirmed email I cannot publish", report(newcomer, newcomer_uid))
newcomer = verify(newcomer_uid, "newcomer@keel.dev")
allowed("with access and a confirmed email I can", report(newcomer, newcomer_uid))
bare_uid, bare = account("bare@keel.dev", beta=False)
denied("with a confirmed email but without access I cannot publish", report(bare, bare_uid))
# Google and Apple already confirmed the email, even if the token does not say so (Apple with a hidden email).
for uid, provider in (("apple-1", "apple.com"), ("google-1", "google.com"), ("password-1", "password")):
    seed(f"betaTesters/{uid}", {"uid": s(uid)})
allowed("with Apple and a hidden email I can publish", report(provider_token("apple-1", "x@privaterelay.appleid.com", "apple.com"), "apple-1"))
allowed("with Google I can publish", report(provider_token("google-1", "g@keel.dev", "google.com", verified=False), "google-1"))
denied("with a password and unconfirmed I cannot", report(provider_token("password-1", "c@keel.dev", "password", verified=False), "password-1"))

# ---------- Removing access and deleting codes ----------
denied("removing another account's access", remove(ana, f"betaTesters/{newcomer_uid}"))
allowed("the admin removes someone's access", remove(admin, f"betaTesters/{other_uid}"))
denied("without access again, I no longer read the app's content", read(other, "reactions/notice~a1"))
allowed("the admin sees who has access", read(admin, f"betaTesters/{newcomer_uid}"))
allowed("the admin lists who has access", query(admin, "betaTesters")[0])
denied("listing who has access without being admin", query(ana, "betaTesters")[0])
denied("deleting a code without being admin", remove(ana, "invites/ACCESS0003"))
allowed("the admin deletes a code", remove(admin, "invites/ACCESS0003"))

done("Access")
