"""Tests each account's data in the emulator (rules/10-account.rules): the profile and what the person chooses, their
phones, saved items, the activity log, "Love" with its count and account deletion, as the app sends them."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *  # noqa: E402,F403

ana_uid, ana = account("ana@keel.dev")
luis_uid, luis = account("luis@keel.dev", name="Luis")
admin_uid, admin = account("admin@keel.dev", name="Admin")
make_admin(admin_uid)
# Signed in with a profile, but without having redeemed a code.
outside_uid, outside = account("outside@keel.dev", beta=False)

ME = f"users/{ana_uid}"

# ---------- Profile: create ----------
newcomer_uid, newcomer = account("newcomer@keel.dev", verified=False, beta=False, profile=False)


def create_profile(token, uid, fields, stamps=("createdAt",)):
    return commit(token, write(f"users/{uid}", fields, stamps=stamps, exists=False))


denied("creating another account's profile", create_profile(newcomer, luis_uid + "x", {"name": s("X"), "email": s("newcomer@keel.dev")}))
denied("creating my profile with another person's email", create_profile(newcomer, newcomer_uid, {"name": s("N"), "email": s("ana@keel.dev")}))
denied("creating my profile with tier", create_profile(newcomer, newcomer_uid, {"name": s("N"), "email": s("newcomer@keel.dev"), "tier": s("pro")}))
denied("creating my profile without the server date", create_profile(newcomer, newcomer_uid, {"name": s("N"), "email": s("newcomer@keel.dev")}, stamps=()))
denied("creating my profile with my own date", create_profile(newcomer, newcomer_uid, {"name": s("N"), "email": s("newcomer@keel.dev"), "createdAt": later(-400)}, stamps=()))
denied("creating my profile with a 101-character name", create_profile(newcomer, newcomer_uid, {"name": s("n" * 101), "email": s("newcomer@keel.dev")}))
allowed("creating my profile without access or a confirmed email (first sign-in)", create_profile(newcomer, newcomer_uid, {"name": s("Nueva"), "email": s("newcomer@keel.dev")}))
check("creating my profile again does not overwrite it", create_profile(newcomer, newcomer_uid, {"name": s("Otra"), "email": s("newcomer@keel.dev")}), CONFLICT)
# An account with no email in the token (the profile stores it empty).
no_email = provider_token("no-email-1", "", "apple.com")
allowed("creating my profile with an empty email if my account has none", create_profile(no_email, "no-email-1", {"name": s("S"), "email": s("")}))

# ---------- Profile: read ----------
allowed("reading my profile", read(ana, ME))
denied("reading another account's profile", read(luis, ME))
denied("reading another account's profile as an admin", read(admin, ME))
denied("reading a profile signed out", read(None, ME))
denied("listing the profiles", query(ana, "users")[0])
check("my profile that does not exist: 404, not 403", read(provider_token("nobody-1", "n@keel.dev", "google.com"), "users/nobody-1"), MISSING)

# ---------- Profile: what the person changes ----------
allowed("changing my name", patch(ana, ME, {"name": s("Ana María")}))
denied("a 101-character name", patch(ana, ME, {"name": s("a" * 101)}))
denied("removing my name", patch(ana, ME, {}, mask=["name"]))
denied("changing another account's name", patch(luis, ME, {"name": s("X")}))
denied("changing another account's name as an admin", patch(admin, ME, {"name": s("X")}))
denied("changing my email", patch(ana, ME, {"email": s("otra@keel.dev")}))
denied("giving myself tier", patch(ana, ME, {"tier": s("pro")}))
denied("changing my creation date", patch(ana, ME, {"createdAt": later(-400)}))
denied("giving myself a field that does not exist", patch(ana, ME, {"role": s("admin")}))
denied("giving myself an address (the app does not write it)", patch(ana, ME, {"address": m(label=s("Casa"), line=s("Calle 1"))}))

branch = m(id=s("centro"), name=s("Sucursal Centro"), organization=s("acme"))
allowed("choosing my branch", patch(ana, ME, {"branch": branch}))
allowed("choosing a branch without an organization", patch(ana, ME, {"branch": m(id=s("norte"), name=s("Norte"))}))
allowed("removing my branch", patch(ana, ME, {}, mask=["branch"]))
check("once removed it is gone", "branch" in fields(ana, ME), False)
denied("a branch with an extra field", patch(ana, ME, {"branch": m(id=s("c"), name=s("C"), phone=s("555"))}))
denied("a branch without an id", patch(ana, ME, {"branch": m(name=s("C"))}))
denied("a branch that is not a map", patch(ana, ME, {"branch": s("centro")}))
denied("a branch with a 121-character name", patch(ana, ME, {"branch": m(id=s("c"), name=s("n" * 121))}))
denied("a branch with the organization as a number", patch(ana, ME, {"branch": m(id=s("c"), name=s("C"), organization=i(3))}))

allowed("three other branches", patch(ana, ME, {"otherBranches": arr(branch, branch, branch)}))
allowed("no other branch", patch(ana, ME, {"otherBranches": arr()}))
denied("four other branches", patch(ana, ME, {"otherBranches": arr(branch, branch, branch, branch)}))
denied("a malformed other branch", patch(ana, ME, {"otherBranches": arr(branch, s("norte"))}))

consent = m(version=s("2026-12"), acceptedAt=later(0), sensitive=b(True))
allowed("accepting the privacy notice", patch(ana, ME, {"consent": consent}))
denied("a notice without a date", patch(ana, ME, {"consent": m(version=s("1"), sensitive=b(True))}))
denied("a notice with the date as text", patch(ana, ME, {"consent": m(version=s("1"), acceptedAt=s("today"), sensitive=b(True))}))
denied("a notice with an extra field", patch(ana, ME, {"consent": m(version=s("1"), acceptedAt=later(0), sensitive=b(True), ip=s("1.2.3.4"))}))

allowed("my groups", patch(ana, ME, {"groups": arr(s("g1"), s("g2"))}))
denied("31 groups", patch(ana, ME, {"groups": arr(*[s(f"g{n}") for n in range(31)])}))
denied("groups that are not a list", patch(ana, ME, {"groups": s("g1")}))
allowed("the steps I have already seen", patch(ana, ME, {"onboarding": arr(s("groups"), s("branch"))}))
denied("31 seen steps", patch(ana, ME, {"onboarding": arr(*[s(f"p{n}") for n in range(31)])}))

prefs = m(reminder=m(enabled=b(True), minute=i(1200), days=arr(i(1), i(3))),
          notices=m(general=b(True), branch=b(False), groups=b(True)), listed=b(False))
allowed("my full preferences", patch(ana, ME, {"preferences": prefs}))
allowed("my preferences without a reminder or list", patch(ana, ME, {"preferences": m(notices=m(general=b(True), branch=b(True), groups=b(True)))}))
denied("a reminder at minute 1440", patch(ana, ME, {"preferences": m(reminder=m(enabled=b(True), minute=i(1440), days=arr()))}))
denied("a reminder with 8 days", patch(ana, ME, {"preferences": m(reminder=m(enabled=b(True), minute=i(1), days=arr(*[i(n) for n in range(8)])))}))
denied("notices with a key that is not Keel's", patch(ana, ME, {"preferences": m(notices=m(general=b(True), other=b(True)))}))
denied("a notice switch that is not yes or no", patch(ana, ME, {"preferences": m(notices=m(general=s("yes")))}))
denied("a notice switch as a number", patch(ana, ME, {"preferences": m(notices=m(branch=i(1)))}))
denied("preferences with an extra field", patch(ana, ME, {"preferences": m(theme=s("dark"))}))
denied("listed that is not yes or no", patch(ana, ME, {"preferences": m(listed=s("yes"))}))
allowed("changing my profile without access (I have not redeemed the code yet)", patch(outside, f"users/{outside_uid}", {"name": s("Fuera")}))

# ---------- Phones ----------
DEVICE = f"{ME}/devices/abcdefghij0123456789"
TOKEN = "t" * 140


def device(token, path, fields, stamps=("updatedAt",)):
    return commit(token, write(path, fields, stamps=stamps))


allowed("registering my phone", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android")}))
allowed("rewriting its token", device(ana, DEVICE, {"token": s(TOKEN + "2"), "platform": s("ios")}))
allowed("reading my phone", read(ana, DEVICE))
denied("reading another account's phone", read(luis, DEVICE))
denied("reading another account's phone as an admin", read(admin, DEVICE))
denied("registering a phone on another account", device(luis, DEVICE, {"token": s(TOKEN), "platform": s("android")}))
denied("a platform that is neither android nor ios", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("web")}))
denied("a 5-character token", device(ana, DEVICE, {"token": s("short"), "platform": s("android")}))
denied("a phone without the server time", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android")}, stamps=()))
denied("a phone with an extra field", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android"), "uid": s(luis_uid)}))
allowed("registering my phone with its language", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android"), "language": s("es-MX")}))
denied("a language that is not a language tag", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android"), "language": s("<script>")}))
denied("a language that is not text", device(ana, DEVICE, {"token": s(TOKEN), "platform": s("android"), "language": {"integerValue": "1"}}))
denied("a phone id with uppercase letters", device(ana, f"{ME}/devices/ABCDEFGHIJ", {"token": s(TOKEN), "platform": s("android")}))
denied("deleting another account's phone", remove(luis, DEVICE))
allowed("deleting my phone", remove(ana, DEVICE))

# ---------- Saved items ----------
SAVED = f"{ME}/saved/screenbienvenida-1x2y3z"
item = {"kind": s("screen"), "title": s("Bienvenida"), "action": s("screen/bienvenida"), "savedAt": i(1765000000000)}


def save(token, path, fields, stamps=("updatedAt",)):
    return commit(token, write(path, fields, stamps=stamps))


allowed("saving something", save(ana, SAVED, item))
allowed("saving it with a subtitle", save(ana, SAVED, {**item, "subtitle": s("Empieza aquí")}))
allowed("saving something of a project kind", save(ana, f"{ME}/saved/producto-9", {**item, "kind": s("product")}))
allowed("reading what I saved", read(ana, SAVED))
status, docs = query(ana, "saved", parent=ME)
check("fetching all my saved items", (status, len(docs)), (OK, 2))
check("fetching only what changed", query(ana, "saved", where=("updatedAt", "GREATER_THAN", later(-1)), parent=ME)[0], OK)
denied("reading what another account saved", read(luis, SAVED))
denied("fetching another account's saved items", query(luis, "saved", parent=ME)[0])
denied("fetching every account's saved items", query(ana, "saved", all_descendants=True)[0])
denied("saving to another account", save(luis, SAVED, item))
denied("saving without the server time", save(ana, SAVED, item, stamps=()))
denied("saving without a title", save(ana, SAVED, {**item, "title": s("")}))
denied("saving with a 201-character title", save(ana, SAVED, {**item, "title": s("t" * 201)}))
denied("saving with a 601-character action", save(ana, SAVED, {**item, "action": s("a" * 601)}))
denied("saving with a kind that is not an identifier", save(ana, SAVED, {**item, "kind": s("Mi Tipo!")}))
denied("saving with an extra field", save(ana, SAVED, {**item, "body": s("x" * 1000)}))
denied("saving with savedAt as text", save(ana, SAVED, {**item, "savedAt": s("today")}))
denied("an 81-character saved item id", save(ana, f"{ME}/saved/{'x' * 81}", item))
allowed("removing a saved item leaves its tombstone", save(ana, SAVED, {"deleted": b(True)}))
denied("a tombstone with deleted set to false", save(ana, SAVED, {"deleted": b(False)}))
denied("a tombstone with something more", save(ana, SAVED, {"deleted": b(True), "title": s("x")}))
denied("deleting another account's saved item", remove(luis, SAVED))
allowed("deleting my saved item (when deleting the account)", remove(ana, SAVED))

# ---------- Activity log ----------
MONTH = f"{ME}/activity/2026-12"


def month(token, path, fields, stamps=("updatedAt",)):
    return commit(token, write(path, fields, stamps=stamps))


check("a month the account does not have yet: 404, not 403", read(ana, MONTH), MISSING)
allowed("uploading my month", month(ana, MONTH, {"data": s('{"16":{"open":3}}')}))
allowed("uploading it again", month(ana, MONTH, {"data": s('{"16":{"open":4}}')}))
allowed("reading my month", read(ana, MONTH))
allowed("listing my months", call("GET", f"{BASE}/{ME}/activity?pageSize=100", token=ana)[0])
denied("reading another account's month", read(luis, MONTH))
denied("reading another account's month as an admin", read(admin, MONTH))
denied("listing another account's months", call("GET", f"{BASE}/{ME}/activity?pageSize=100", token=admin)[0])
denied("uploading a month to another account", month(luis, MONTH, {"data": s("{}")}))
denied("a month with another name", month(ana, f"{ME}/activity/december", {"data": s("{}")}))
denied("a month without the server time", month(ana, MONTH, {"data": s("{}")}, stamps=()))
denied("a month of more than 200,000 characters", month(ana, MONTH, {"data": s("x" * 200001)}))
denied("a month with an extra field", month(ana, MONTH, {"data": s("{}"), "extra": s("x")}))
denied("a month with data that is not text", month(ana, MONTH, {"data": i(1)}))

# ---------- Love ----------
KEY = "notice~a1"
MINE = f"{ME}/reactions/{KEY}"
COUNT = f"reactions/{KEY}"


def react(token, uid, key, on, by=None, with_count=True):
    """Like DefaultReactionsRepository.commit: the person's document and, with [with_count], the count ±1."""
    writes = [write(f"users/{uid}/reactions/{key}", {"on": b(on)}, stamps=["updatedAt"])]
    if with_count:
        writes.append(write(f"reactions/{key}", {}, mask=[], transforms=[increment("count", by if by is not None else (1 if on else -1))]))
    return commit(token, *writes)


def count(token=None):
    return int(fields(token or ana, COUNT).get("count", {}).get("integerValue", 0))


check("a count nobody has moved: 404", read(ana, COUNT), MISSING)
denied("marking without moving the count", react(ana, ana_uid, KEY, True, with_count=False))
denied("moving the count without marking", commit(ana, write(COUNT, {}, mask=[], transforms=[increment("count", 1)])))
denied("marking and adding 5", react(ana, ana_uid, KEY, True, by=5))
denied("marking and subtracting", react(ana, ana_uid, KEY, True, by=-1))
denied("marking with a shapeless key", react(ana, ana_uid, "BadShape", True))
allowed("marking \"Love\" (creates the count at 1)", react(ana, ana_uid, KEY, True))
check("the count is at 1", count(), 1)
denied("marking again adding once more", react(ana, ana_uid, KEY, True))
allowed("writing the same \"on\" without touching the count (another phone had already uploaded it)", react(ana, ana_uid, KEY, True, with_count=False))
allowed("another account marks too", react(luis, luis_uid, KEY, True))
check("the count is at 2", count(), 2)
denied("without access I cannot mark (the count is everyone's)", react(outside, outside_uid, KEY, True))
denied("without access I do not read the count", read(outside, COUNT))
denied("signed out I do not read the count", read(None, COUNT))
allowed("another account reads the count", read(luis, COUNT))
denied("reading another account's \"Love\"", read(luis, MINE))
denied("marking on behalf of another account", commit(luis, write(MINE, {"on": b(False)}, stamps=["updatedAt"]),
                                                 write(COUNT, {}, mask=[], transforms=[increment("count", -1)])))
denied("setting the count to a number by hand", commit(ana, write(COUNT, {"count": i(1000)})))
denied("adding another field to the count", commit(luis, write(COUNT, {"count": i(2), "who": s("x")})))
denied("deleting the count", remove(ana, COUNT))
denied("deleting the count as an admin", remove(admin, COUNT))
denied("removing without subtracting from the count", react(ana, ana_uid, KEY, False, with_count=False))
denied("a \"Love\" with an extra field", commit(ana, write(MINE, {"on": b(True), "note": s("x")}, stamps=["updatedAt"])))
denied("a \"Love\" without the server time", commit(ana, write(MINE, {"on": b(True)})))
allowed("removing my \"Love\" (leaves on: false and subtracts 1)", react(ana, ana_uid, KEY, False))
check("the count is at 1 again", count(), 1)
denied("removing again subtracting once more", react(ana, ana_uid, KEY, False))
status, docs = query(ana, "reactions", parent=ME)
check("fetching my \"Love\" reactions", (status, len(docs)), (OK, 1))
denied("fetching another account's \"Love\" reactions", query(luis, "reactions", parent=ME)[0])

# ---------- Deleting the account (FirestoreAccountRepository.deleteAccount) ----------
# Luis has notice~a1 marked (the count is at 1), a saved item, a month and a phone.
L = f"users/{luis_uid}"
save(luis, f"{L}/saved/s1", item)
month(luis, f"{L}/activity/2026-12", {"data": s("{}")})
device(luis, f"{L}/devices/abcdefghij0123456789", {"token": s(TOKEN), "platform": s("ios")})
react(luis, luis_uid, "notice~b2", True)
react(luis, luis_uid, "notice~b2", False)  # one turned off: it is deleted without touching the count

denied("deleting another account's profile", remove(ana, L))
denied("deleting another account's profile as an admin", remove(admin, L))
denied("deleting a marked \"Love\" without subtracting from the count", remove(luis, f"{L}/reactions/{KEY}"))
denied("deleting another account's \"Love\" while subtracting", commit(ana, delete(f"{L}/reactions/{KEY}"),
                                                                 write(COUNT, {}, mask=[], transforms=[increment("count", -1)])))
for sub in ("saved", "activity"):
    status, page = call("GET", f"{BASE}/{L}/{sub}?pageSize=300", token=luis)
    check(f"listing my {sub} to delete it", status, OK)
    for doc in page.get("documents", []):
        allowed(f"deleting my {sub} data", remove(luis, doc["name"].split("/documents/")[1]))
status, page = call("GET", f"{BASE}/{L}/reactions?pageSize=300", token=luis)
check("listing my \"Love\" reactions to delete them", (status, len(page.get("documents", []))), (OK, 2))
allowed("deleting a marked \"Love\" subtracting 1 in the same commit",
        commit(luis, delete(f"{L}/reactions/{KEY}"), write(COUNT, {}, mask=[], transforms=[increment("count", -1)])))
check("the count ends at 0", count(), 0)
allowed("deleting a turned-off \"Love\", without a count", remove(luis, f"{L}/reactions/notice~b2"))
check("looking up my reports to delete them", query(luis, "reports", where=("reporterUid", "EQUAL", s(luis_uid)))[0], OK)
allowed("deleting my access", remove(luis, f"betaTesters/{luis_uid}"))
check("deleting what no longer exists does not fail", remove(luis, f"betaTesters/{luis_uid}"), OK)
allowed("deleting my profile now without access", remove(luis, L))
check("the profile is gone", read(luis, L), MISSING)

done("Account")
