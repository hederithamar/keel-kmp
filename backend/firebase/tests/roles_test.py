"""The rules for organizations, branches, groups and roles (rules/30-roles.rules and 31-catalog.rules), with the
starter catalog (config/roles.toml): Owner (organization) › Staff (branch) › Group lead, and Customer."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: F401,F403

SCOPE_KEY = {"organizations": "organization", "branches": "branch", "groups": "group"}


def place_fields(place):
    return {k: s(v) for k, v in place.items()}


def invite(token, uid, code, kind, scope, scope_id, place, days=7):
    """Creates a role code, as the screen of whoever grants it would."""
    fields = {"kind": s(kind), "scope": s(scope), "scopeId": s(scope_id), "createdBy": s(uid), "createdByName": s("Quien invita"),
              "expiresAt": later(days), "usedBy": NULL, **place_fields(place)}
    return commit(token, write(f"invites/{code}", fields, stamps=["createdAt"], exists=False))


def role_fields(uid, kind, place, via, by, code=None, name="Persona"):
    fields = {"uid": s(uid), "kind": s(kind), "name": s(name), "state": s("active"), "grantedBy": s(by),
              "grantedVia": s(via), **place_fields(place)}
    if via == "code":
        fields["grantedByName"] = s("Quien invita")
        fields["invite"] = s(code)
    return fields


def redeem(token, uid, code, kind, scope, scope_id, place, by):
    """Redeems a code: the role and the marked code, in a single commit (all or nothing)."""
    return commit(
        token,
        write(f"{scope}/{scope_id}/roles/{uid}_{kind}", role_fields(uid, kind, place, "code", by, code), stamps=["grantedAt"]),
        write(f"invites/{code}", {"usedBy": s(uid)}, mask=["usedBy"], stamps=["usedAt"]),
    )


def revoke(token, by, path, remains=None):
    """Removes a role; [remains] is who takes over, when leaving a role that needs a handover."""
    extra = {"remains": s(remains)} if remains else {}
    return commit(token, write(path, {"state": s("revoked"), "revokedBy": s(by), **extra}, mask=["state", "revokedBy", *extra], stamps=["revokedAt"]))


def rename_branch(token, bid, name, organization):
    return commit(token, write(f"branches/{bid}", {"name": s(name), "organization": s(organization)}, mask=["name", "organization"]))


ACME = {"organization": "acme"}
CENTRO = {"organization": "acme", "branch": "centro"}
G1 = {"organization": "acme", "branch": "centro", "group": "g1"}

admin, admin_t = account("admin@keel.dev", name="Admin")
make_admin(admin)
olga, olga_t = account("olga@keel.dev", name="Olga")      # will be the owner of acme
saul, saul_t = account("saul@keel.dev", name="Saúl")      # will be staff of centro
gil, gil_t = account("gil@keel.dev", name="Gil")          # will be the lead of group g1
clara, clara_t = account("clara@keel.dev", name="Clara")  # customer
eva, eva_t = account("eva@keel.dev", name="Eva")          # nobody: has no role

# ---------- Organizations ----------
denied("opening an organization without operating the app", commit(eva_t, write("organizations/acme", {"name": s("Acme")}, exists=False)))
allowed("the admin opens an organization", commit(admin_t, write("organizations/acme", {"name": s("Acme")}, exists=False)))
allowed("the admin opens another", commit(admin_t, write("organizations/otra", {"name": s("Otra")}, exists=False)))
allowed("anyone with access sees it", read(eva_t, "organizations/acme"))
check("signed out it is not seen", read(None, "organizations/acme"), DENIED)

# ---------- Owner: with an admin code ----------
denied("creating an owner code without being able to grant it", invite(eva_t, eva, "OWNER0001", "owner", "organizations", "acme", ACME))
denied("an owner code for an organization that does not exist", invite(admin_t, admin, "OWNER0009", "owner", "organizations", "ghost", {"organization": "ghost"}))
denied("a code that names another place", invite(admin_t, admin, "OWNER0008", "owner", "organizations", "acme", {"organization": "otra"}))
denied("an owner code in a branch", invite(admin_t, admin, "OWNER0007", "owner", "branches", "centro", CENTRO))
denied("a code of more than 14 days", invite(admin_t, admin, "OWNER0006", "owner", "organizations", "acme", ACME, days=20))
allowed("the admin creates the owner code", invite(admin_t, admin, "OWNER0001", "owner", "organizations", "acme", ACME))
denied("giving yourself the role without a code", commit(eva_t, write("organizations/acme/roles/" + eva + "_owner", role_fields(eva, "owner", ACME, "self", eva), stamps=["grantedAt"])))
denied("redeeming the code for another person", commit(eva_t,
       write(f"organizations/acme/roles/{olga}_owner", role_fields(olga, "owner", ACME, "code", admin, "OWNER0001"), stamps=["grantedAt"]),
       write("invites/OWNER0001", {"usedBy": s(eva)}, mask=["usedBy"], stamps=["usedAt"])))
denied("redeeming the code in another organization", redeem(olga_t, olga, "OWNER0001", "owner", "organizations", "otra", {"organization": "otra"}, admin))
denied("marking the code without taking the role", commit(olga_t, write("invites/OWNER0001", {"usedBy": s(olga)}, mask=["usedBy"], stamps=["usedAt"])))
allowed("Olga redeems the code and is an owner", redeem(olga_t, olga, "OWNER0001", "owner", "organizations", "acme", ACME, admin))
denied("redeeming an already used code", redeem(eva_t, eva, "OWNER0001", "owner", "organizations", "acme", ACME, admin))
allowed("the owner changes her organization's data", commit(olga_t, write("organizations/acme", {"name": s("Acme S.A.")}, mask=["name"])))
denied("the owner does not change another organization", commit(olga_t, write("organizations/otra", {"name": s("Mía")}, mask=["name"])))
denied("whoever has no role does not change it", commit(eva_t, write("organizations/acme", {"name": s("Eva")}, mask=["name"])))

# ---------- Branches ----------
denied("opening a branch without a role", commit(eva_t, write("branches/centro", {"name": s("Centro"), "organization": s("acme")}, exists=False)))
denied("the owner does not open branches in another organization", commit(olga_t, write("branches/ajena", {"name": s("Ajena"), "organization": s("otra")}, exists=False)))
denied("nor a branch without an organization", commit(olga_t, write("branches/suelta", {"name": s("Suelta")}, exists=False)))
allowed("the owner opens a branch", commit(olga_t, write("branches/centro", {"name": s("Centro"), "organization": s("acme")}, exists=False)))
allowed("anyone with access lists the branches to pick theirs", read(eva_t, "branches?pageSize=300"))
check("signed out they are not listed", read(None, "branches?pageSize=300"), DENIED)
allowed("and another", commit(olga_t, write("branches/norte", {"name": s("Norte"), "organization": s("acme")}, exists=False)))
allowed("the admin opens one in the other organization", commit(admin_t, write("branches/lejos", {"name": s("Lejos"), "organization": s("otra")}, exists=False)))
allowed("the owner changes her branch's data", rename_branch(olga_t, "centro", "Centro Histórico", "acme"))
denied("she does not move it to another organization", rename_branch(olga_t, "centro", "Centro", "otra"))
denied("she does not change another organization's", rename_branch(olga_t, "lejos", "Mía", "otra"))

# ---------- Staff: with an owner code ----------
denied("creating a staff code without being able to grant it", invite(eva_t, eva, "STAFF0001", "staff", "branches", "centro", CENTRO))
denied("the owner does not invite staff to a branch of another organization", invite(olga_t, olga, "STAFF0009", "staff", "branches", "lejos", {"organization": "otra", "branch": "lejos"}))
allowed("the owner creates the staff code", invite(olga_t, olga, "STAFF0001", "staff", "branches", "centro", CENTRO))
denied("redeeming it as another kind of role", redeem(saul_t, saul, "STAFF0001", "owner", "organizations", "acme", ACME, olga))
allowed("Saúl redeems it and is staff of Centro", redeem(saul_t, saul, "STAFF0001", "staff", "branches", "centro", CENTRO, olga))
allowed("staff change their branch's data", rename_branch(saul_t, "centro", "Centro", "acme"))
denied("but not another branch's", rename_branch(saul_t, "norte", "Mía", "acme"))
denied("nor the organization's", commit(saul_t, write("organizations/acme", {"name": s("Saúl")}, mask=["name"])))
denied("nor open branches", commit(saul_t, write("branches/sur", {"name": s("Sur"), "organization": s("acme")}, exists=False)))
denied("staff do not invite more staff", invite(saul_t, saul, "STAFF0002", "staff", "branches", "centro", CENTRO))

# ---------- Groups ----------
group = {"name": s("Los martes"), "organization": s("acme"), "branch": s("centro"), "owner": s(saul)}
denied("setting up a group without a role", commit(eva_t, write("groups/g0", {**group, "owner": s(eva)}, stamps=["createdAt"], exists=False)))
denied("a group that names an organization that is not its branch's", commit(saul_t, write("groups/g0", {**group, "organization": s("otra")}, stamps=["createdAt"], exists=False)))
denied("a group in another person's name", commit(saul_t, write("groups/g0", {**group, "owner": s(eva)}, stamps=["createdAt"], exists=False)))
denied("staff do not set up groups in another branch", commit(saul_t, write("groups/g0", {**group, "branch": s("norte")}, stamps=["createdAt"], exists=False)))
allowed("staff set up a group in their branch", commit(saul_t, write("groups/g1", group, stamps=["createdAt"], exists=False)))
allowed("the owner sets one up in another of her branches", commit(olga_t, write("groups/g2", {"name": s("Los jueves"), "organization": s("acme"), "branch": s("norte"), "owner": s(olga)}, stamps=["createdAt"], exists=False)))
denied("moving a group to another branch", commit(saul_t, write("groups/g1", {"branch": s("norte")}, mask=["branch"])))

# ---------- Group lead: with a staff code ----------
denied("whoever has no role does not invite a group lead", invite(eva_t, eva, "GROUP0001", "group-lead", "groups", "g1", G1))
denied("staff do not invite in a group of another branch", invite(saul_t, saul, "GROUP0009", "group-lead", "groups", "g2", {"organization": "acme", "branch": "norte", "group": "g2"}))
allowed("staff create the group lead code", invite(saul_t, saul, "GROUP0001", "group-lead", "groups", "g1", G1))
denied("a group is not yet changed by whoever has no role", commit(gil_t, write("groups/g1", {"name": s("Gil")}, mask=["name"])))
allowed("Gil redeems it and is the group lead", redeem(gil_t, gil, "GROUP0001", "group-lead", "groups", "g1", G1, saul))
allowed("the group lead changes their group", commit(gil_t, write("groups/g1", {"name": s("Los martes por la tarde")}, mask=["name"])))
denied("but not another group", commit(gil_t, write("groups/g2", {"name": s("Gil")}, mask=["name"])))
denied("nor the branch", rename_branch(gil_t, "centro", "Gil", "acme"))
allowed("the owner can act in the groups of her branches", commit(olga_t, write("groups/g1", {"name": s("Los martes")}, mask=["name"])))
denied("a branch's staff cannot act in another's groups", commit(saul_t, write("groups/g2", {"name": s("Saúl")}, mask=["name"])))

# ---------- Customer: they give it to themselves ----------
client = f"organizations/acme/roles/{clara}_client"
allowed("being a customer of an organization without asking permission", commit(clara_t, write(client, role_fields(clara, "client", ACME, "self", clara), stamps=["grantedAt"])))
denied("making another person a customer", commit(clara_t, write(f"organizations/acme/roles/{eva}_client", role_fields(eva, "client", ACME, "self", clara), stamps=["grantedAt"])))
denied("giving yourself a role that is not one you can give yourself", commit(clara_t, write(f"branches/centro/roles/{clara}_staff", role_fields(clara, "staff", CENTRO, "self", clara), stamps=["grantedAt"])))
denied("being a customer of an organization that does not exist", commit(clara_t, write(f"organizations/fantasma/roles/{clara}_client", role_fields(clara, "client", {"organization": "ghost"}, "self", clara), stamps=["grantedAt"])))
denied("a role the catalog does not know", commit(clara_t, write(f"organizations/acme/roles/{clara}_boss", role_fields(clara, "boss", ACME, "self", clara), stamps=["grantedAt"])))
denied("a role with extra fields", commit(clara_t, write(client, {**role_fields(clara, "client", ACME, "self", clara), "admin": b(True)}, stamps=["grantedAt"])))
denied("being a customer does not allow changing the organization", commit(clara_t, write("organizations/acme", {"name": s("Clara")}, mask=["name"])))
newcomer, newcomer_t = account("newcomer@keel.dev", verified=False, name="Nueva")
denied("without a confirmed email none can be given", commit(newcomer_t, write(f"organizations/acme/roles/{newcomer}_client", role_fields(newcomer, "client", ACME, "self", newcomer), stamps=["grantedAt"])))

# ---------- Requesting a role and getting it approved ----------
rita, rita_t = account("rita@keel.dev", name="Rita")
allowed("Rita chooses her branch", patch(rita_t, f"users/{rita}", {"branch": m(id=s("centro"), name=s("Centro"), organization=s("acme"))}))
request_path = f"branches/centro/roleRequests/{rita}_staff"
asking = {"uid": s(rita), "kind": s("staff"), "name": s("Rita"), "note": s("Atiendo los sábados"), "state": s("pending"), **place_fields(CENTRO)}
denied("requesting a role in a branch that is not theirs", commit(eva_t, write(f"branches/centro/roleRequests/{eva}_staff", {**asking, "uid": s(eva)}, stamps=["createdAt"])))
denied("requesting a role that cannot be requested", commit(rita_t, write(f"organizations/acme/roleRequests/{rita}_owner", {"uid": s(rita), "kind": s("owner"), "name": s("Rita"), "state": s("pending"), **place_fields(ACME)}, stamps=["createdAt"])))
denied("requesting it already approved", commit(rita_t, write(request_path, {**asking, "state": s("approved")}, stamps=["createdAt"])))
allowed("Rita requests to be staff of her branch", commit(rita_t, write(request_path, asking, stamps=["createdAt"])))
allowed("sees her request", read(rita_t, request_path))
allowed("whoever can grant it sees it", read(olga_t, request_path))
denied("whoever cannot grant it does not see it", read(saul_t, request_path))

# The list the app shows to whoever reviews: by place and kind (the rules need the kind to know who grants it); whoever
# operates the app asks for all of them at once. A query the rules cannot prove is rejected whole, it does not filter.
waiting = [("kind", "EQUAL", s("staff")), ("state", "EQUAL", s("pending"))]
def pending_at(token, branch="centro", where=waiting):
    return query(token, "roleRequests", where, parent=f"branches/{branch}")
def who(docs): return [d["fields"]["name"]["stringValue"] for d in docs]
status, docs = pending_at(olga_t)
allowed("the owner lists what is pending in her branch", status)
check("and Rita is there", who(docs), ["Rita"])
denied("staff do not list it: they do not grant that role", pending_at(saul_t)[0])
denied("nor does whoever asked: they only see their own", pending_at(rita_t)[0])
denied("nor the owner in a branch of another organization", pending_at(olga_t, "lejos")[0])
status, docs = query(admin_t, "roleRequests", ("state", "EQUAL", s("pending")), all_descendants=True)
allowed("whoever operates the app lists what is pending everywhere", status)
check("and Rita is there too", who(docs), ["Rita"])
denied("the owner does not list everyone's", query(olga_t, "roleRequests", ("state", "EQUAL", s("pending")), all_descendants=True)[0])
status, docs = query(rita_t, "roleRequests", ("uid", "EQUAL", s(rita)), all_descendants=True)
allowed("each person lists their own", status)
check("only theirs", who(docs), ["Rita"])
decide = lambda by, state: write(request_path, {"state": s(state), "decidedBy": s(by)}, mask=["state", "decidedBy"], stamps=["decidedAt"])
grant = lambda by: write(f"branches/centro/roles/{rita}_staff", role_fields(rita, "staff", CENTRO, "request", by, name="Rita"), stamps=["grantedAt"])
denied("whoever cannot grant it does not approve it", commit(saul_t, decide(saul, "approved"), grant(saul)))
denied("she does not approve it herself", commit(rita_t, decide(rita, "approved"), grant(rita)))
denied("approving it without leaving the role granted", commit(olga_t, decide(olga, "approved")))
denied("granting the role without approving the request", commit(olga_t, grant(olga)))
allowed("the owner approves it and the role is granted", commit(olga_t, decide(olga, "approved"), grant(olga)))
allowed("Rita can now act in her branch", rename_branch(rita_t, "centro", "Centro", "acme"))
denied("an already decided request is not decided again", commit(olga_t, decide(olga, "rejected")))

# ---------- Requesting again: you have to wait (the days come from config/roles.toml: 1, and 30 if it was rejected) ----------
again = lambda uid, token: commit(token, write(f"branches/norte/roleRequests/{uid}_staff", {"uid": s(uid), "kind": s("staff"), "name": s("Persona"), "state": s("pending"), "organization": s("acme"), "branch": s("norte")}, stamps=["createdAt"]))
def past_request(email, state, created_days, decided_days=None):
    uid, token = account(email)
    allowed("chooses their branch", patch(token, f"users/{uid}", {"branch": m(id=s("norte"), name=s("Norte"), organization=s("acme"))}))
    fields = {"uid": s(uid), "kind": s("staff"), "name": s("Persona"), "state": s(state), "organization": s("acme"), "branch": s("norte"), "createdAt": later(-created_days)}
    if decided_days is not None:
        fields.update(decidedBy=s(olga), decidedAt=later(-decided_days))
    seed(f"branches/norte/roleRequests/{uid}_staff", fields)
    return uid, token
denied("requesting again the same day it was withdrawn", again(*past_request("p1@keel.dev", "cancelled", 0)))
allowed("requesting again after the wait", again(*past_request("p2@keel.dev", "cancelled", 2)))
denied("requesting again a few days after a rejection", again(*past_request("p3@keel.dev", "rejected", 10, 10)))
allowed("requesting again after the rejection wait", again(*past_request("p4@keel.dev", "rejected", 40, 31)))
denied("requesting again with one pending", again(*past_request("p5@keel.dev", "pending", 5)))

# ---------- Who sees the roles ----------
allowed("everyone sees their own", read(saul_t, f"branches/centro/roles/{saul}_staff"))
allowed("whoever can see the roles of that place sees it", read(olga_t, f"branches/centro/roles/{saul}_staff"))
denied("whoever has no role does not see it", read(eva_t, f"branches/centro/roles/{saul}_staff"))
denied("nor a group's lead", read(gil_t, f"branches/centro/roles/{saul}_staff"))
status, mine = query(saul_t, "roles", where=("uid", "EQUAL", s(saul)), all_descendants=True)
check("the app finds the person's roles", (status, len(mine)), (OK, 1))
check("but not another person's", query(eva_t, "roles", where=("uid", "EQUAL", s(saul)), all_descendants=True)[0], DENIED)
check("the admin does look them up", query(admin_t, "roles", where=("uid", "EQUAL", s(saul)), all_descendants=True)[0], OK)

# ---------- Removing ----------
staff_path = f"branches/centro/roles/{saul}_staff"
denied("staff do not remove the owner's role", revoke(saul_t, saul, f"organizations/acme/roles/{olga}_owner"))
denied("whoever has no role removes nothing", revoke(eva_t, eva, staff_path))
denied("removing on behalf of another person", revoke(olga_t, saul, staff_path))
denied("removing and changing something else along the way", commit(olga_t, write(staff_path, {"state": s("revoked"), "revokedBy": s(olga), "kind": s("owner")}, mask=["state", "revokedBy", "kind"], stamps=["revokedAt"])))
allowed("the owner removes the staff member's role", revoke(olga_t, olga, staff_path))
denied("whoever lost it can no longer act", rename_branch(saul_t, "centro", "Saúl", "acme"))
denied("nor reactivate it", commit(saul_t, write(staff_path, {"state": s("active")}, mask=["state"])))
denied("nor invite with what they had", invite(saul_t, saul, "GROUP0002", "group-lead", "groups", "g1", G1))
allowed("the group lead leaves their role", revoke(gil_t, gil, f"groups/g1/roles/{gil}_group-lead"))
denied("and no longer changes the group", commit(gil_t, write("groups/g1", {"name": s("Gil")}, mask=["name"])))
allowed("the owner removes someone's customer role", revoke(olga_t, olga, client))
allowed("the person changes their name in their role", commit(rita_t, write(f"branches/centro/roles/{rita}_staff", {"name": s("Rita Mora")}, mask=["name"])))
denied("but not another person's", commit(rita_t, write(f"organizations/acme/roles/{olga}_owner", {"name": s("Rita")}, mask=["name"])))

# ---------- Expired codes, and granting again ----------
seed("invites/EXPIRED01", {"kind": s("staff"), "scope": s("branches"), "scopeId": s("centro"), "createdBy": s(olga), "createdByName": s("Quien invita"),
                           "expiresAt": later(-1), "usedBy": NULL, **place_fields(CENTRO)})
denied("redeeming an expired code", redeem(saul_t, saul, "EXPIRED01", "staff", "branches", "centro", CENTRO, olga))
allowed("the owner creates another code", invite(olga_t, olga, "STAFF0003", "staff", "branches", "centro", CENTRO))
allowed("granting a removed role again leaves it active again", redeem(saul_t, saul, "STAFF0003", "staff", "branches", "centro", CENTRO, olga))
allowed("and they can act again", rename_branch(saul_t, "centro", "Centro", "acme"))

# ---------- Deleting ----------
denied("deleting another person's role", remove(eva_t, staff_path))
allowed("the person deletes their own (when deleting their account)", remove(saul_t, staff_path))
denied("deleting an organization without operating the app", remove(olga_t, "organizations/acme"))

# ---------- Changing someone's role ----------
# Whoever can grant the new one and remove the old one, for someone who already has one in that place, in a single commit.
ciro, ciro_t = account("ciro@keel.dev", name="Ciro")
ciro_client = f"organizations/acme/roles/{ciro}_client"
ciro_owner = f"organizations/acme/roles/{ciro}_owner"
commit(ciro_t, write(ciro_client, role_fields(ciro, "client", ACME, "self", ciro), stamps=["grantedAt"]))


def changed_fields(uid, kind, old, place, by):
    return {**role_fields(uid, kind, place, "change", by), "replaces": s(old), "grantedByName": s("Whoever changes")}


def change(token, by, uid, old, kind, coll="organizations", sid="acme", place=ACME, revoke_old=True):
    """Changes [uid]'s role [old] to [kind]: the new one granted and the old one removed, all or nothing."""
    base = f"{coll}/{sid}/roles/{uid}_"
    writes = [write(base + kind, changed_fields(uid, kind, old, place, by), stamps=["grantedAt"])]
    if revoke_old:
        writes.append(write(base + old, {"state": s("revoked"), "revokedBy": s(by)}, mask=["state", "revokedBy"], stamps=["revokedAt"]))
    return commit(token, *writes)


denied("changing someone's role without being able to grant the new one", change(eva_t, eva, ciro, "client", "owner"))
denied("staff do not make a customer an owner", change(saul_t, saul, ciro, "client", "owner"))
denied("changing your own", change(ciro_t, ciro, ciro, "client", "owner"))
denied("giving the new one without removing the old one", change(olga_t, olga, ciro, "client", "owner", revoke_old=False))
denied("changing it for someone who does not have the old one", change(olga_t, olga, eva, "client", "owner"))
denied("changing it for the same one", change(olga_t, olga, ciro, "client", "client"))
denied("on behalf of another person", commit(olga_t,
       write(ciro_owner, changed_fields(ciro, "owner", "client", ACME, admin), stamps=["grantedAt"]),
       write(ciro_client, {"state": s("revoked"), "revokedBy": s(olga)}, mask=["state", "revokedBy"], stamps=["revokedAt"])))
denied("saying it replaces something in a role granted another way", commit(ciro_t,
       write(ciro_client, {**role_fields(ciro, "client", ACME, "self", ciro), "replaces": s("owner")}, stamps=["grantedAt"])))
denied("for a role of another place (staff is of a branch)", commit(olga_t,
       write(f"branches/centro/roles/{ciro}_staff", changed_fields(ciro, "staff", "client", CENTRO, olga), stamps=["grantedAt"]),
       write(ciro_client, {"state": s("revoked"), "revokedBy": s(olga)}, mask=["state", "revokedBy"], stamps=["revokedAt"])))
allowed("the owner makes a customer of her organization an owner", change(olga_t, olga, ciro, "client", "owner"))
check("the old one ended up removed", fields(ciro_t, ciro_client)["state"], s("revoked"))
check("and the new one says which it replaced", fields(ciro_t, ciro_owner)["replaces"], s("client"))
allowed("with the new one they can do what it allows", commit(ciro_t, write("organizations/acme", {"name": s("Acme")}, mask=["name"])))
denied("the owner does not return him to customer (she does not remove owners)", change(olga_t, olga, ciro, "owner", "client"))
allowed("whoever operates the app does return him", change(admin_t, admin, ciro, "owner", "client"))
denied("and he can no longer do what he did before", commit(ciro_t, write("organizations/acme", {"name": s("Ciro")}, mask=["name"])))

# ---------- Handover: an organization is never left without an owner ----------
owner_path = f"organizations/acme/roles/{olga}_owner"
dora, dora_t = account("dora@keel.dev", name="Dora")
denied("the only owner does not leave her role", revoke(olga_t, olga, owner_path))
denied("nor by naming herself", revoke(olga_t, olga, owner_path, remains=olga))
denied("nor by naming someone who is not an owner", revoke(olga_t, olga, owner_path, remains=saul))
denied("nor someone who does not exist", revoke(olga_t, olga, owner_path, remains="nobody"))
allowed("the owner creates an owner code", invite(olga_t, olga, "OWNER0002", "owner", "organizations", "acme", ACME))
denied("staff do not create owner codes", invite(saul_t, saul, "OWNER0003", "owner", "organizations", "acme", ACME))
allowed("Dora redeems it and is also an owner", redeem(dora_t, dora, "OWNER0002", "owner", "organizations", "acme", ACME, olga))
denied("one owner does not remove the other's role", revoke(dora_t, dora, owner_path))
denied("leaving it without saying who takes over is still not possible", revoke(olga_t, olga, owner_path))
allowed("with another valid owner, Olga leaves hers", revoke(olga_t, olga, owner_path, remains=dora))
denied("and she no longer changes the organization", commit(olga_t, write("organizations/acme", {"name": s("Olga")}, mask=["name"])))
allowed("Dora does", commit(dora_t, write("organizations/acme", {"name": s("Acme")}, mask=["name"])))
denied("Dora, now alone, does not leave by naming someone who already left", revoke(dora_t, dora, f"organizations/acme/roles/{dora}_owner", remains=olga))
allowed("whoever operates the app can remove it", revoke(admin_t, admin, f"organizations/acme/roles/{dora}_owner"))

# ---------- A role of the whole app: it lives in app/all and counts everywhere ----------
mona, mona_t = account("mona@keel.dev", name="Mona")
moderator_path = f"app/all/roles/{mona}_moderator"
denied("an owner does not create a moderator code (only whoever operates the app)", invite(dora_t, dora, "MODER0001", "moderator", "app", "all", {}))
denied("a moderator code for another place of the app", invite(admin_t, admin, "MODER0009", "moderator", "app", "otra", {}))
denied("a moderator code that names an organization", invite(admin_t, admin, "MODER0008", "moderator", "app", "all", ACME))
denied("a moderator code in an organization", invite(admin_t, admin, "MODER0007", "moderator", "organizations", "acme", ACME))
allowed("whoever operates the app creates the moderator code", invite(admin_t, admin, "MODER0001", "moderator", "app", "all", {}))
denied("redeeming it somewhere else of the app", redeem(mona_t, mona, "MODER0001", "moderator", "app", "otra", {}, admin))
allowed("Mona redeems it and moderates the whole app", redeem(mona_t, mona, "MODER0001", "moderator", "app", "all", {}, admin))
check("her role is in app/all", fields(mona_t, moderator_path)["state"], s("active"))
denied("being a moderator does not change an organization", commit(mona_t, write("organizations/acme", {"name": s("Mona")}, mask=["name"])))
denied("nor give roles", invite(mona_t, mona, "STAFF0009", "staff", "branches", "centro", CENTRO))
allowed("Mona leaves it", revoke(mona_t, mona, moderator_path))

done("Roles")
