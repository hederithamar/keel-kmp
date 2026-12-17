"""Tests purchases in the emulator (rules/40-purchases.rules): everyone reads their own, nobody writes from the
app, and `hasPlan` gives access only while the server says there is some. The document is built with the same code the
server uses (functions/purchases.py) from a response like the provider's."""
import datetime, os, pathlib, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "functions"))
from common import *  # noqa: E402,F403
import purchases  # noqa: E402

CAT = {
    "pro": {"kind": "subscription", "amount": 0, "products": ["pro_mensual"]},
    "team": {"kind": "subscription", "amount": 0, "products": ["team_monthly"]},
    "creditos-10": {"kind": "credits", "amount": 10, "products": ["creditos_10"]},
}
NOW = datetime.datetime.now(datetime.timezone.utc)


def day(offset):
    return (NOW + datetime.timedelta(days=offset)).strftime("%Y-%m-%dT%H:%M:%SZ")


def value(v):
    """A Python value as Firestore stores it."""
    if isinstance(v, bool): return b(v)
    if isinstance(v, int): return i(v)
    if isinstance(v, datetime.datetime): return {"timestampValue": v.strftime("%Y-%m-%dT%H:%M:%SZ")}
    if isinstance(v, dict): return m(**{k: value(x) for k, x in v.items()})
    return s(v)


def save(uid, subscriber, credits=0):
    """Like `purchases_ledger.save`: what the provider says now, with server permissions."""
    doc = purchases.document(purchases.subscriptions(CAT, subscriber, NOW), credits)
    seed(f"purchases/{uid}", {k: value(v) for k, v in doc.items()})


# The base has nothing paid: to test `hasPlan` a test collection is added to the emulator rules.
rules = (pathlib.Path(__file__).resolve().parents[1] / "firestore.rules").read_text(encoding="utf-8")
probe = """
    match /paidOnly/{id} { allow read: if hasPlan('pro'); }
    match /teamOnly/{id} { allow read: if hasPlan('team'); }

    // What no rule names"""
assert "\n    // What no rule names" in rules
status, body = call("PUT", f"http://127.0.0.1:8080/emulator/v1/projects/{PROJECT}:securityRules",
                    {"rules": {"files": [{"name": "firestore.rules", "content": rules.replace("\n    // What no rule names", probe, 1)}]}}, OWNER)
assert status == 200, f"could not load the test rules: {status} {body}"
seed("paidOnly/1", {"title": s("Pro only")})
seed("teamOnly/1", {"title": s("Team only")})

ana_uid, ana = account("ana@keel.dev")
luis_uid, luis = account("luis@keel.dev", name="Luis")
admin_uid, admin = account("admin@keel.dev", name="Admin")
make_admin(admin_uid)
MINE = f"purchases/{ana_uid}"

# ---------- No purchases ----------
check("without a document, reading mine says there is none", read(ana, MINE), MISSING)
denied("without purchases I cannot get into what is paid", read(ana, "paidOnly/1"))
denied("signed out I cannot get into what is paid", read(None, "paidOnly/1"))

# ---------- Reading ----------
save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(10), "period_type": "normal"}}}, credits=20)
allowed("reading my purchases", read(ana, MINE))
check("my credits are the ones the server stored", fields(ana, MINE).get("credits"), i(20))
check("my subscription says active", fields(ana, MINE)["subscriptions"]["mapValue"]["fields"]["pro"]["mapValue"]["fields"]["status"], s("active"))
denied("reading another person's purchases", read(luis, MINE))
denied("reading another person's purchases as an admin", read(admin, MINE))
denied("reading purchases signed out", read(None, MINE))
denied("listing everyone's purchases", query(ana, "purchases")[0])

# ---------- Writing: nobody from the app ----------
PRO = m(pro=m(status=s("active"), accessUntil=later(3650)))
denied("giving myself a subscription", commit(luis, write(f"purchases/{luis_uid}", {"subscriptions": PRO, "credits": i(0)}, exists=False)))
denied("giving myself credits", patch(ana, MINE, {"credits": i(9999)}))
denied("adding credits to myself", commit(ana, write(MINE, {}, mask=[], transforms=[increment("credits", 100)])))
denied("extending my subscription", patch(ana, MINE, {"subscriptions": PRO}))
denied("deleting my purchases", remove(ana, MINE))
denied("deleting the record of an already granted purchase (it would grant credits again)", remove(ana, MINE + "/credited/tx1"))
denied("recording a purchase I did not make", commit(ana, write(MINE + "/credited/tx9", {"credits": i(10)}, exists=False)))
denied("reading the record of granted purchases", read(ana, MINE + "/credited/tx1"))
denied("an admin does not grant credits from the app either", patch(admin, MINE, {"credits": i(5)}))
check("after all that, my credits stay the same", fields(ana, MINE).get("credits"), i(20))

# ---------- hasPlan: what gives access ----------
allowed("with the active subscription I get into what is paid", read(ana, "paidOnly/1"))
denied("my plan does not open another plan's content", read(ana, "teamOnly/1"))
denied("another person's subscription opens nothing for me", read(luis, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(10), "period_type": "trial"}}})
allowed("in a trial period I get in", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(10), "unsubscribe_detected_at": day(-1)}}})
allowed("I asked to cancel but it is still paid: I get in", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(-1), "grace_period_expires_date": day(3), "billing_issues_detected_at": day(-1)}}})
allowed("the charge failed but the store gives a grace period: I get in", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(-1), "billing_issues_detected_at": day(-1)}}})
denied("the charge failed and there is no grace left: I do not get in", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(-1), "auto_resume_date": day(20)}}})
denied("paused I do not get in", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(10), "refunded_at": day(-1)}}})
denied("refunded I do not get in even if it has not expired", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {"pro_mensual": {"expires_date": day(-1)}}})
denied("expired I do not get in", read(ana, "paidOnly/1"))

# What is stored says "active", but the paid period has already passed and the provider notification has not arrived: the date rules.
seed(MINE, {"subscriptions": m(pro=m(status=s("active"), accessUntil=later(-1))), "credits": i(0)})
denied("with expired access I do not get in even if the stored status says active", read(ana, "paidOnly/1"))

save(ana_uid, {"subscriptions": {}}, credits=50)
denied("having credits is not having a plan", read(ana, "paidOnly/1"))

done("Purchases")
