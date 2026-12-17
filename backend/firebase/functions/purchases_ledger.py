"""Store in Firestore what a person has (`purchases/{uid}`) and spend their credits. It knows nothing about providers:
anyone uses it (purchases_revenuecat.py, or yours). What is stored is decided by purchases.py.

The app does not write here (rules/40-purchases.rules): only this code, with the server account.
"""
from firebase_admin import firestore
from firebase_functions import firestore_fn

import purchases


def exists(uid: str) -> bool:
    """Is there a person with that uid? A notification about someone who is not in the app stores nothing."""
    return firestore.client().collection("users").document(uid).get().exists


def save(uid: str, subs: dict, bought: dict) -> None:
    """Leaves `purchases/{uid}` with [subs] (what the provider says now) and adds the credits of the purchases in
    [bought] that had not been granted. All or nothing: two simultaneous notifications do not grant double."""
    db = firestore.client()
    _save(db.transaction(), db, uid, subs, bought)


@firestore.transactional
def _save(transaction, db, uid, subs, bought):
    ref = db.collection("purchases").document(uid)
    snap = ref.get(transaction=transaction)
    credits = int((snap.to_dict() or {}).get("credits", 0)) if snap.exists else 0
    given = {tx: ref.collection("credited").document(tx) for tx in bought}
    credited = {s.id for s in db.get_all(list(given.values()), transaction=transaction) if s.exists} if given else set()
    credits, new = purchases.settle(credits, credited, bought)
    for tx, (plan, amount) in new.items():
        transaction.create(given[tx], {"plan": plan, "credits": amount, "at": firestore.SERVER_TIMESTAMP})
    transaction.set(ref, {**purchases.document(subs, credits), "updatedAt": firestore.SERVER_TIMESTAMP})


def spend(uid: str, amount: int) -> bool:
    """Spends [amount] credits of [uid]. False (and nothing changes) if there are not enough. Call it from your
    project's function that delivers what is bought with credits, in the same step in which it delivers it."""
    db = firestore.client()
    return _spend(db.transaction(), db.collection("purchases").document(uid), amount)


@firestore.transactional
def _spend(transaction, ref, amount):
    snap = ref.get(transaction=transaction)
    left = purchases.spend(int((snap.to_dict() or {}).get("credits", 0)) if snap.exists else 0, amount)
    if left is None:
        return False
    transaction.update(ref, {"credits": left, "updatedAt": firestore.SERVER_TIMESTAMP})
    return True


@firestore_fn.on_document_deleted(document="users/{uid}")
def purchases_account_deleted(event) -> None:
    """When a person's profile is deleted (they deleted their account), what they had bought is deleted."""
    forget(event.params["uid"])


def forget(uid: str) -> None:
    """Deletes `purchases/{uid}` (subscriptions and credits). **Keeps `credited/`**, the record of which purchases
    already gave credits: without it, if the person comes back with the same account, the next query to the provider
    would give back credits they already spent. What remains of that record is the purchase id, the plan and the date;
    say so in your privacy notice (it is kept to prevent abuse)."""
    firestore.client().collection("purchases").document(uid).delete()
