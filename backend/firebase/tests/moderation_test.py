"""Tests moderation in the emulator (rules/20-moderation.rules): who reports, reads and resolves a report; the
trash (removing leaves the exact copy in the same commit, and only whoever operates the app sees it, restores it or
deletes it for good); and what is retired from the app (`retired`). As ReportsRemote, TrashRemote and RetiredContentRemote send it."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

admin_uid, admin = account("admin@keel.dev", name="Admin")
make_admin(admin_uid)
author_uid, author = account("author@keel.dev", name="Autor")
ana_uid, ana = account("ana@keel.dev")
luis_uid, luis = account("luis@keel.dev", name="Luis")
outside_uid, outside = account("outside@keel.dev", beta=False)
unverified_uid, unverified = account("unverified@keel.dev", verified=False)

# Notices are published by whoever holds the role (notice rules); here they are put in place with owner permissions.
NOTICE = {"title": s("Cerramos el lunes"), "text": s("Por inventario."), "createdBy": s(author_uid), "branch": s("centro")}
for nid in ("a1", "a2", "a3", "a4"):
    seed(f"notices/{nid}", NOTICE)

# ---------- Reporting ----------


def report(token, uid, nid="a1", rid=None, stamps=("createdAt",), exists=False, **change):
    """Like ReportsRemote.report."""
    data = {"kind": s("notice"), "targetPath": s(f"notices/{nid}"), "title": s("Cerramos el lunes"), "author": s("Autor"),
            "authorUid": s(author_uid), "reason": s("false"), "note": s("No es cierto"), "reporterUid": s(uid), "status": s("pending"), **change}
    return commit(token, write(f"reports/{rid or uid + '_notices_' + nid}", {k: v for k, v in data.items() if v is not None},
                               stamps=stamps, exists=exists))


denied("reporting without access", report(outside, outside_uid))
denied("reporting without a confirmed email", report(unverified, unverified_uid))
denied("reporting signed out", report(None, "nobody"))
denied("reporting on behalf of another account", report(ana, luis_uid))
denied("reporting with an id that is not mine", report(ana, ana_uid, rid="other_notices_a1"))
denied("reporting what I published", report(author, author_uid))
denied("naming as author someone who did not publish it", report(ana, ana_uid, authorUid=s(luis_uid)))
denied("reporting something that does not exist", report(ana, ana_uid, nid="missing"))
denied("reporting something that is not a notice (someone's profile)", report(ana, ana_uid, rid=f"{ana_uid}_users_{luis_uid}",
       targetPath=s(f"users/{luis_uid}"), authorUid=s("")))
denied("reporting with a kind that does not exist", report(ana, ana_uid, kind=s("profile")))
denied("reporting with a reason that does not exist", report(ana, ana_uid, reason=s("just because")))
denied("reporting with a 501-character note", report(ana, ana_uid, note=s("n" * 501)))
denied("reporting with a 201-character title", report(ana, ana_uid, title=s("t" * 201)))
denied("a report born resolved", report(ana, ana_uid, status=s("dismissed")))
denied("a report with who resolved it", report(ana, ana_uid, resolvedBy=s(ana_uid)))
denied("a report without the server date", report(ana, ana_uid, stamps=()))
allowed("reporting a notice", report(ana, ana_uid))
check("reporting it again: it already existed (the app counts it as sent)", report(ana, ana_uid), CONFLICT)
denied("rewriting my report", report(ana, ana_uid, exists=None, note=s("Something else")))
allowed("reporting without a note", report(luis, luis_uid, note=None))
allowed("reporting without knowing who published it", report(luis, luis_uid, nid="a2", authorUid=s("")))
allowed("reporting another notice", report(ana, ana_uid, nid="a2"))
allowed("reporting one more", report(ana, ana_uid, nid="a3"))

# ---------- Reading ----------
MINE = f"reports/{ana_uid}_notices_a1"
allowed("reading my report", read(ana, MINE))
denied("reading another person's report", read(luis, MINE))
denied("the author reads who reported it", read(author, MINE))
status, docs = query(admin, "reports", where=("status", "EQUAL", s("pending")))
check("the admin fetches the pending ones", (status, len(docs)), (OK, 5))
denied("fetching the pending ones without being admin", query(ana, "reports", where=("status", "EQUAL", s("pending")))[0])
denied("fetching all the reports without being admin", query(ana, "reports")[0])
status, docs = query(ana, "reports", where=("reporterUid", "EQUAL", s(ana_uid)))
check("fetching my own (to delete them with my account)", (status, len(docs)), (OK, 3))
denied("fetching another person's", query(ana, "reports", where=("reporterUid", "EQUAL", s(luis_uid)))[0])
allowed("the admin reads the reported notice", read(admin, "notices/a1"))

# ---------- Trash: removing ----------


def trash(uid, nid, data=None, name="Admin", **change):
    """Like TrashRemote.writes: the copy in the trash and the deletion of the original."""
    copy = {"path": s(f"notices/{nid}"), "kind": s("notice"), "title": s("Cerramos el lunes"), "where": s("Sucursal Centro"),
            "data": m(**(data if data is not None else NOTICE)), "removedBy": s(uid), "removedByName": s(name), **change}
    return [write(f"trash/notices~{nid}", copy, stamps=["removedAt"]), delete(f"notices/{nid}")]


denied("deleting a notice without leaving it in the trash", remove(admin, "notices/a4"))
denied("leaving a copy in the trash without removing the original", commit(admin, trash(admin_uid, "a4")[0]))
denied("removing with a copy different from the original", commit(admin, *trash(admin_uid, "a4", data={**NOTICE, "title": s("Otro")})))
denied("removing on behalf of another person", commit(admin, *trash(ana_uid, "a4")))
denied("removing with the trash id changed", commit(admin, write("trash/other", trash(admin_uid, "a4")[0]["update"]["fields"], stamps=["removedAt"]), delete("notices/a4")))
denied("removing with another kind", commit(admin, *trash(admin_uid, "a4", kind=s("post"))))
denied("removing with an extra field", commit(admin, *trash(admin_uid, "a4", note=s("x"))))
denied("removing without the server time", commit(admin, write("trash/notices~a4", trash(admin_uid, "a4")[0]["update"]["fields"]), delete("notices/a4")))
denied("removing a notice without being a moderator", commit(ana, *trash(ana_uid, "a4", name="Ana")))
denied("its author removes it (that goes in the notice rules)", commit(author, *trash(author_uid, "a4", name="Autor")))
denied("sending to the trash something that is not a notice (my profile)", commit(ana,
       write(f"trash/users~{ana_uid}", {"path": s(f"users/{ana_uid}"), "kind": s("users"), "title": s("x"), "where": s("x"),
                                           "data": m(**fields(ana, f"users/{ana_uid}")), "removedBy": s(ana_uid), "removedByName": s("Ana")},
             stamps=["removedAt"]), delete(f"users/{ana_uid}")))
allowed("my profile is still there", read(ana, f"users/{ana_uid}"))
allowed("the admin removes a notice: it goes to the trash", commit(admin, *trash(admin_uid, "a4")))
check("the notice is gone", read(admin, "notices/a4"), MISSING)

# ---------- Handling a report ----------


def closing(rid, uid, status="removed", name="Admin", stamps=("resolvedAt",), **change):
    """Like ReportsRemote.resolve: only the status, who and when."""
    data = {"status": s(status), "resolvedBy": s(uid), "resolvedByName": s(name), **change}
    return write(f"reports/{rid}", data, mask=list(data), stamps=stamps, exists=True)


R1, R1B = f"{ana_uid}_notices_a1", f"{luis_uid}_notices_a1"
denied("resolving a report without being admin", commit(ana, closing(R1, ana_uid, "dismissed", name="Ana")))
denied("whoever reported resolves their own", commit(luis, closing(R1B, luis_uid, "dismissed", name="Luis")))
denied("the author dismisses the report against them", commit(author, closing(R1, author_uid, "dismissed", name="Autor")))
denied("resolving on behalf of another person", commit(admin, closing(R1, ana_uid)))
denied("resolving without the server time", commit(admin, closing(R1, admin_uid, stamps=())))
denied("resolving with a status that does not exist", commit(admin, closing(R1, admin_uid, status="deleted")))
denied("resolving leaving it pending", commit(admin, closing(R1, admin_uid, status="pending")))
denied("when resolving, changing what was reported", commit(admin, closing(R1, admin_uid, note=s("edited"))))
denied("when resolving, changing who reported it", commit(admin, closing(R1, admin_uid, reporterUid=s(luis_uid))))
allowed("the admin removes the notice and closes its reports in one commit",
        commit(admin, *trash(admin_uid, "a1"), closing(R1, admin_uid), closing(R1B, admin_uid)))
check("the reported notice is gone", read(admin, "notices/a1"), MISSING)
check("the report ended up as removed", fields(ana, f"reports/{R1}").get("status", {}).get("stringValue"), "removed")
denied("resolving twice", commit(admin, closing(R1, admin_uid, "dismissed")))
allowed("the admin dismisses a report without removing anything", commit(admin, closing(f"{ana_uid}_notices_a2", admin_uid, "dismissed")))
allowed("the dismissed notice is still there", read(admin, "notices/a2"))
status, docs = query(admin, "reports", where=("status", "EQUAL", s("pending")))
check("two are left pending", (status, len(docs)), (OK, 2))
denied("once the notice is removed, it cannot be reported", report(unverified := verify(unverified_uid, "unverified@keel.dev"), unverified_uid))
denied("deleting another person's report", remove(luis, f"reports/{R1}"))
denied("the admin deletes a report", remove(admin, f"reports/{R1}"))
allowed("deleting my report (when deleting my account)", remove(ana, f"reports/{R1}"))

# ---------- Trash: viewing, restoring and deleting for good ----------
status, docs = query(admin, "trash", order="removedAt", select=["path", "kind", "title", "where", "removedAt", "removedByName"])
check("the admin sees the trash", (status, len(docs)), (OK, 2))
denied("viewing the trash without being admin", query(ana, "trash", order="removedAt")[0])
denied("reading a copy without being admin", read(ana, "trash/notices~a1"))
denied("the author reads the copy of what was removed from them", read(author, "trash/notices~a1"))
allowed("the admin reads a copy", read(admin, "trash/notices~a1"))


def restore(token, nid, data=None, drop=True):
    """Like TrashRemote.restore: recreates the original from the copy and removes it from the trash."""
    writes = [write(f"notices/{nid}", data if data is not None else NOTICE, exists=False)]
    if drop:
        writes.append(delete(f"trash/notices~{nid}"))
    return commit(token, *writes)


denied("restoring without being admin", restore(ana, "a1"))
denied("restoring with other content", restore(admin, "a1", data={**NOTICE, "title": s("Otro aviso")}))
denied("restoring leaving the copy in the trash", restore(admin, "a1", drop=False))
denied("creating a notice that was not in the trash", restore(admin, "fresh"))
allowed("the admin restores a notice", restore(admin, "a1"))
check("the notice came back the same", fields(admin, "notices/a1"), NOTICE)
check("and it is no longer in the trash", read(admin, "trash/notices~a1"), MISSING)
allowed("removing it again", commit(admin, *trash(admin_uid, "a1")))
seed("notices/a4", NOTICE)  # a new one with the same id as the one in the trash
check("restoring where another already exists: not possible", restore(admin, "a4") in (DENIED, CONFLICT), True)
allowed("removing the new one replaces the previous copy", commit(admin, *trash(admin_uid, "a4")))
denied("deleting for good without being admin", remove(ana, "trash/notices~a4"))
allowed("the admin deletes for good", remove(admin, "trash/notices~a4"))
denied("changing a trash copy by hand", commit(admin, write("trash/notices~a1", {"title": s("x")}, mask=["title"])))

# ---------- What is retired from the app ----------


def hide(token, uid, kind="news", cid="n1", rid=None, stamps=("hiddenAt",), **change):
    data = {"kind": s(kind), "id": s(cid), "title": s("Novedad de diciembre"), "hiddenBy": s(uid), "hiddenByName": s("Admin"),
            "purge": b(False), **change}
    return commit(token, write(f"retired/{rid or kind + '~' + cid.replace('/', '~')}", data, stamps=stamps, exists=False))


denied("retiring something without being admin", hide(ana, ana_uid))
denied("retiring on behalf of another person", hide(admin, ana_uid))
denied("retiring with a document id that does not match", hide(admin, admin_uid, rid="news~other"))
denied("retiring without the server time", hide(admin, admin_uid, stamps=()))
denied("retiring already marked for deletion", hide(admin, admin_uid, purge=b(True)))
denied("retiring with an extra field", hide(admin, admin_uid, reason=s("x")))
denied("retiring with a shapeless kind", hide(admin, admin_uid, kind="Mi Tipo", rid="Mi Tipo~n1"))
allowed("the admin retires a news item", hide(admin, admin_uid))
allowed("the admin retires a screen (the \"/\" in the id goes as \"~\")", hide(admin, admin_uid, kind="screen", cid="ayuda/pagos"))
allowed("the admin retires something of a project kind", hide(admin, admin_uid, kind="producto", cid="p9"))
status, docs = query(ana, "retired", select=["kind", "id"])
check("the whole app reads what is retired", (status, len(docs)), (OK, 3))
denied("without access what is retired is not read", query(outside, "retired", select=["kind", "id"])[0])
denied("signed out what is retired is not read", query(None, "retired")[0])
denied("restoring something without being admin", remove(ana, "retired/news~n1"))
denied("marking for deletion without being admin", commit(ana, write("retired/news~n1", {"purge": b(True)}, mask=["purge"])))
denied("changing the title of something retired", commit(admin, write("retired/news~n1", {"title": s("x")}, mask=["title"])))
allowed("the admin brings it back", remove(admin, "retired/news~n1"))
allowed("the admin marks something to be deleted for good", commit(admin, write("retired/producto~p9", {"purge": b(True)}, mask=["purge"])))
denied("unmarking it", commit(admin, write("retired/producto~p9", {"purge": b(False)}, mask=["purge"])))
denied("once marked, it cannot be brought back", remove(admin, "retired/producto~p9"))

# ---------- What has no rule ----------
denied("reading the sections from Firestore (they live in Hosting)", read(admin, "secciones/x"))
denied("writing to a collection nobody named", commit(admin, write("loquesea/x", {"a": s("b")})))
denied("reading a notice without being admin (the notice rules will say)", read(ana, "notices/a2"))

done("Moderation")
