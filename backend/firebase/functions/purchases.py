"""What decides what each person has, from what the payment provider says. Dependency-free and with its tests
(test_purchases.py); the functions that use it are in purchases_revenuecat.py.

The rule (the same as `PurchaseLedger` in extras/purchases): the provider's notifications arrive repeated and out of
order, so **what the notification says is never stored**. On each notification the provider is asked how the person
is right now and it is overwritten; what is granted only once (credits) is recorded by its purchase id.

The resulting document, `purchases/{uid}`, is the same with any provider: the app reads it
(`purchaseStateOf` in extras/purchases) and the rules ask about it (`hasPlan` in rules/40-purchases.rules).
"""
import datetime
import hashlib
import hmac
import json
import pathlib
import re

STATUSES = ("active", "trialing", "past_due", "paused", "canceled")  # as the app reads them (PurchaseServer.kt)
ANONYMOUS = "$RCAnonymousID:"
# A Firebase Auth uid: no slashes or anything that changes the document path.
UID = re.compile(r"[A-Za-z0-9_.:@-]{1,128}")
FOREVER = datetime.datetime(9999, 1, 1, tzinfo=datetime.timezone.utc)


def catalog(path=None) -> dict:
    """The project's plans: {id: {"kind", "amount", "products"}} (generated from config/plans.toml)."""
    path = path or pathlib.Path(__file__).resolve().parent / "plans.json"
    return json.loads(pathlib.Path(path).read_text(encoding="utf-8"))["plans"]


def enabled(cat: dict) -> bool:
    """Does the project sell anything? Without plans, the payment functions are not even deployed."""
    return bool(cat)


def authorized(header, expected) -> bool:
    """Does the notification carry the `Authorization` header configured at the provider? With no secret configured,
    nobody passes (an unchecked notification would let anyone trigger queries to the provider)."""
    if not expected or not header:
        return False
    return hmac.compare_digest(str(header).encode(), str(expected).encode())


def user_ids(event: dict) -> list:
    """The people a notification concerns: its own, the original, its aliases and, in a transfer, from whom and to whom.
    Without the anonymous ones (the app never buys without a session) or anything that does not look like a uid."""
    raw = [event.get("app_user_id"), event.get("original_app_user_id")]
    for key in ("aliases", "transferred_from", "transferred_to"):
        raw += event.get(key) or []
    seen = []
    for uid in raw:
        if isinstance(uid, str) and not uid.startswith(ANONYMOUS) and UID.fullmatch(uid) and uid not in seen:
            seen.append(uid)
    return seen


def plan_of(cat: dict, product: str):
    """The plan that store product [product] gives (Google Play names it "id:base-plan": the id counts)."""
    base = str(product).split(":", 1)[0]
    return next((plan_id for plan_id, plan in cat.items() if base in plan["products"]), None)


def when(value):
    """A provider date ("2026-12-16T10:00:00Z") as a timezone-aware datetime; None if missing or not understood."""
    if not isinstance(value, str) or not value:
        return None
    try:
        parsed = datetime.datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError:
        return None
    return parsed if parsed.tzinfo else parsed.replace(tzinfo=datetime.timezone.utc)


def subscription(sub: dict, now: datetime.datetime) -> dict:
    """A provider subscription in the app's terms. `accessUntil` is only present if it gives access today."""
    expires, grace = when(sub.get("expires_date")), when(sub.get("grace_period_expires_date"))
    # The store keeps providing the service during its grace period even if the charge failed.
    until = max(filter(None, (expires, grace)), default=None) if expires else FOREVER
    billing = when(sub.get("billing_issues_detected_at")) is not None
    asked_to_cancel = when(sub.get("unsubscribe_detected_at")) is not None
    if when(sub.get("refunded_at")):
        status, access = "canceled", False
    elif now < until:
        status, access = ("trialing" if str(sub.get("period_type", "")).lower() == "trial" else "active"), True
    elif when(sub.get("auto_resume_date")):
        status, access = "paused", False
    elif billing:
        status, access = "past_due", False
    else:
        status, access = "canceled", False
    return {
        "status": status,
        "periodEnd": expires,
        "accessUntil": until if access else None,
        "cancelsAtPeriodEnd": access and asked_to_cancel and not billing,
        "billingIssue": access and billing,
    }


def subscriptions(cat: dict, subscriber: dict, now: datetime.datetime) -> dict:
    """{plan: subscription} with what the provider says now. Of several products of the same plan (monthly and annual)
    the one that gives access longest is kept; if none gives access, the one that expired last."""
    best = {}
    for product, raw in (subscriber.get("subscriptions") or {}).items():
        plan_id = plan_of(cat, product)
        if not plan_id or cat[plan_id]["kind"] != "subscription" or not isinstance(raw, dict):
            continue
        sub = {**subscription(raw, now), "product": str(product).split(":", 1)[0]}
        rank = (sub["accessUntil"] is not None, sub["accessUntil"] or sub["periodEnd"] or datetime.datetime.min.replace(tzinfo=datetime.timezone.utc))
        if plan_id not in best or rank > best[plan_id][0]:
            best[plan_id] = (rank, sub)
    return {plan_id: sub for plan_id, (_, sub) in best.items()}


def credit_purchases(cat: dict, subscriber: dict) -> dict:
    """{purchase id: (plan, credits)} of everything bought only once. The id is the provider's, made fit to name
    a document."""
    found = {}
    for product, purchases in (subscriber.get("non_subscriptions") or {}).items():
        plan_id = plan_of(cat, product)
        if not plan_id or cat[plan_id]["kind"] != "credits":
            continue
        for purchase in purchases or []:
            raw = purchase.get("id") if isinstance(purchase, dict) else None
            if raw:
                found[document_id(str(raw))] = (plan_id, int(cat[plan_id]["amount"]))
    return found


def document_id(raw: str) -> str:
    return raw if UID.fullmatch(raw) else "h-" + hashlib.sha256(raw.encode()).hexdigest()[:40]


def settle(credits: int, credited: set, purchases: dict) -> tuple:
    """Adds the credits of purchases not yet granted. Returns (credits, the new purchases): the same
    purchase, however many times it arrives, grants once."""
    new = {tx: given for tx, given in purchases.items() if tx not in credited}
    return credits + sum(amount for _, amount in new.values()), new


def document(subs: dict, credits: int) -> dict:
    """`purchases/{uid}` as it is stored (what does not apply is not written: the rules compare `accessUntil`)."""
    return {
        "subscriptions": {plan: {k: v for k, v in sub.items() if v is not None} for plan, sub in subs.items()},
        "credits": max(0, int(credits)),
    }


def spend(credits: int, amount: int):
    """The credits left after spending [amount]; None if there are not enough (and nothing is spent)."""
    if amount <= 0 or amount > credits:
        return None
    return credits - amount
