"""
The base's Cloud Functions. How to test and deploy: backend/firebase/README.md.

- `role_changed`: the notice (push) to a person when a role is granted by approving their request, or removed from them.
- `role_requested`: the notice to whoever reviews a new request (the first role of whoever grants it that has someone;
  if there is nobody, whoever operates the app) and to whoever requested it when it is rejected. A given request sends
  at most one new notice every 24 h, even if it is requested again.
- `account_deletion_requested`: deletes another person's account when whoever operates the app asks for it
  (`accountDeletions/{uid}`): their data and their sign-in account.

What decides what is sent lives in `role_notices.py` (dependency-free, with its tests). Project functions go in their
own files and are imported at the end of this one.
"""
import datetime
import logging
import os

import firebase_admin
from firebase_admin import auth, firestore, messaging
from firebase_functions import firestore_fn, options
from google.api_core.exceptions import AlreadyExists

import account_deletion
import role_notices

options.set_global_options(max_instances=5)

firebase_admin.initialize_app()

# The emulator has no FCM: what would be sent is written to `pushTest`, for the tests.
EMULATOR = os.environ.get("FUNCTIONS_EMULATOR") == "true"
CATALOG = role_notices.catalog()
CHANNEL = "notices"  # the app's Android channel (CHANNEL_NOTICES in foundation:notifications)


@firestore_fn.on_document_written(document="{coll}/{sid}/roles/{rid}")
def role_changed(event: firestore_fn.Event[firestore_fn.Change[firestore_fn.DocumentSnapshot | None]]) -> None:
    coll, sid = event.params["coll"], event.params["sid"]
    if coll not in role_notices.COLLECTIONS.values():
        return
    before, after = _change(event)
    names = _names(coll, sid)
    if role_notices.granted(before, after):
        push = lambda lang: role_notices.granted_push(CATALOG, after, names, lang)  # noqa: E731
    elif role_notices.revoked(before, after):
        push = lambda lang: role_notices.revoked_push(CATALOG, after, names, lang)  # noqa: E731
    else:
        return
    if push(role_notices.FALLBACK) and _once(event.id):
        _send_to({after.get("uid")}, push)


@firestore_fn.on_document_written(document="{coll}/{sid}/roleRequests/{rid}")
def role_requested(event: firestore_fn.Event[firestore_fn.Change[firestore_fn.DocumentSnapshot | None]]) -> None:
    coll, sid, rid = event.params["coll"], event.params["sid"], event.params["rid"]
    if coll not in role_notices.COLLECTIONS.values():
        return
    before, after = _change(event)
    names = _names(coll, sid)
    if role_notices.new_pending(before, after):
        push = lambda lang: role_notices.request_push(CATALOG, after, names, lang)  # noqa: E731
        if push(role_notices.FALLBACK) and _once(event.id) and _quiet(f"{coll}/{sid}/roleRequests/{rid}"):
            place = role_notices.place_of(coll, sid, _doc(coll, sid))
            _send_to(_first_with_someone(role_notices.approvers(CATALOG, after.get("kind"), place)), push)
        return
    state = role_notices.decided(before, after)
    if not state:
        return
    push = lambda lang: role_notices.decision_push(CATALOG, after, names, state, lang)  # noqa: E731
    if push(role_notices.FALLBACK) and _once(event.id):
        _send_to({after.get("uid")}, push)


# ---------- Deleting another person's account ----------


@firestore_fn.on_document_created(document="accountDeletions/{uid}")
def account_deletion_requested(event: firestore_fn.Event[firestore_fn.DocumentSnapshot | None]) -> None:
    """
    Whoever operates the app asked to delete the account [uid]: the same is deleted as when the person deletes theirs,
    and then their sign-in account. The request stays as the record (`done` or `failed`), without the name.
    """
    snapshot = event.data
    if snapshot is None or not _once("account-" + event.id):
        return
    uid = event.params["uid"]
    db = firestore.client()
    request = snapshot.to_dict() or {}
    admins = db.collection("admins")
    why = account_deletion.problem(
        uid, request, admins.document(request.get("by") or "-").get().exists, admins.document(uid).get().exists)
    if why:
        logging.warning("account %s: not deleted (%s)", uid, why)
        snapshot.reference.update({"state": "failed", "error": why, "doneAt": firestore.SERVER_TIMESTAMP})
        return
    try:
        delete_account(db, uid)
    except Exception:  # noqa: BLE001 — it stays marked so whoever operates the app sees it and tries again.
        logging.exception("account %s: could not be deleted", uid)
        snapshot.reference.update({"state": "failed", "error": "could not be deleted", "doneAt": firestore.SERVER_TIMESTAMP})
        return
    snapshot.reference.update({"state": "done", "name": firestore.DELETE_FIELD, "doneAt": firestore.SERVER_TIMESTAMP})


def delete_account(db, uid: str) -> None:
    """What `account_deletion_requested` deletes, in the app's order (`FirestoreAccess.deleteAccount`). Safe to repeat."""
    user = db.collection("users").document(uid)
    # "Love": each one that was on subtracts 1 from its count, as when the person deletes their account.
    for reaction in user.collection("reactions").stream():
        if (reaction.to_dict() or {}).get("on") is True:
            db.collection("reactions").document(reaction.id).update({"count": firestore.Increment(-1)})
        reaction.reference.delete()
    for collection, field, group in account_deletion.TRACES:
        source = db.collection_group(collection) if group else db.collection(collection)
        for doc in source.where(filter=firestore.FieldFilter(field, "==", uid)).stream():
            doc.reference.delete()
    db.collection("betaTesters").document(uid).delete()
    # The viewer lists it was on.
    db.collection("viewers").document(uid).delete()
    # The profile with everything inside it: saved items, activity log and their phones for the push.
    db.recursive_delete(user)
    try:
        auth.delete_user(uid)
    except auth.UserNotFoundError:
        pass


# ---------- What they share ----------

def _change(event) -> tuple[dict | None, dict | None]:
    change = event.data
    before = change.before.to_dict() if change.before is not None and change.before.exists else None
    after = change.after.to_dict() if change.after is not None and change.after.exists else None
    return before, after


def _doc(coll: str, doc_id: str | None) -> dict:
    if not doc_id:
        return {}
    snap = firestore.client().collection(coll).document(doc_id).get()
    return (snap.to_dict() or {}) if snap.exists else {}


def _names(coll: str, sid: str) -> dict:
    """What each part of the place is called: { organization, branch, group } → name (what does not exist is left out)."""
    scope = _doc(coll, sid)
    place = role_notices.place_of(coll, sid, scope)
    names = {}
    for key, collection in role_notices.COLLECTIONS.items():
        doc_id = place.get(key)
        if doc_id:
            name = (scope if collection == coll else _doc(collection, doc_id)).get("name")
            if name:
                names[key] = name
    return names


def _once(event_id: str) -> bool:
    """False if this event was already handled (Firestore may deliver the same one twice). `pushLog` is closed to the
    app; `expiresAt` is for its TTL policy."""
    expires = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=30)
    try:
        firestore.client().collection("pushLog").document(event_id).create({"at": firestore.SERVER_TIMESTAMP, "expiresAt": expires})
    except AlreadyExists:
        return False
    return True


def _quiet(path: str) -> bool:
    """False if a notice for this same request already went out in the last 24 h: requesting again does not send another.
    It is decided in a transaction on its `pushLog` record, so two simultaneous events do not send two."""
    db = firestore.client()
    ref = db.collection("pushLog").document(role_notices.quiet_id(path))
    return _claim_quiet(db.transaction(), ref, datetime.datetime.now(datetime.timezone.utc))


@firestore.transactional
def _claim_quiet(transaction, ref, now: datetime.datetime) -> bool:
    snap = ref.get(transaction=transaction)
    last = (snap.to_dict() or {}).get("at") if snap.exists else None
    if role_notices.too_soon(last, now):
        return False
    transaction.set(ref, {"at": now, "expiresAt": now + role_notices.QUIET * 2})
    return True


def _first_with_someone(levels: list) -> set[str]:
    """The uids of the first level (`role_notices.approvers`) that has someone holding the role validly."""
    db = firestore.client()
    now = datetime.datetime.now(datetime.timezone.utc)
    for coll, scope_id, kind in levels:
        if coll == "admins":
            uids = {doc.id for doc in db.collection("admins").stream()}
        else:
            roles = db.collection(coll).document(scope_id).collection("roles")
            query = roles.where(filter=firestore.FieldFilter("state", "==", "active"))
            uids = {r.get("uid") for r in (d.to_dict() or {} for d in query.stream()) if r.get("uid") and role_notices.holds(r, kind, now)}
        if uids:
            return uids
    return set()


def _send_to(uids: set, push) -> None:
    """Sends the notice to each phone of [uids], in the language that phone said it has ([push] builds it for one
    language); deletes the ones FCM no longer recognizes (another account, app deleted)."""
    db = firestore.client()
    uids = {u for u in uids if u}
    tokens, speaks = {}, {}
    for uid in uids:
        for device in db.collection("users").document(uid).collection("devices").stream():
            data = device.to_dict() or {}
            token = data.get("token")
            if token and token not in tokens:
                tokens[token] = device.reference
                speaks[token] = role_notices.language(data.get("language"))
    payloads = {lang: push(lang) for lang in set(speaks.values()) | {role_notices.FALLBACK}}
    payload = payloads[role_notices.FALLBACK]
    if EMULATOR:
        print("push to people (emulator, not sent):", sorted(uids), payload, flush=True)
        db.collection("pushTest").add({"uids": sorted(uids), "tokens": len(tokens), "languages": sorted(set(speaks.values())), **payload})
        return
    if not tokens:
        return
    messages = [
        messaging.Message(
            token=token,
            notification=messaging.Notification(title=payloads[speaks[token]]["title"], body=payloads[speaks[token]]["body"]),
            data=payloads[speaks[token]]["data"],
            android=messaging.AndroidConfig(priority="high", notification=messaging.AndroidNotification(channel_id=CHANNEL)),
            apns=messaging.APNSConfig(headers={"apns-priority": "10"}, payload=messaging.APNSPayload(aps=messaging.Aps(sound="default"))),
        )
        for token in tokens
    ]
    try:
        result = messaging.send_each(messages)
    except Exception:  # noqa: BLE001 — without the notice, the request shows in the app as before.
        logging.exception("push to people: could not be sent")
        return
    for ref, response in zip(tokens.values(), result.responses):
        if not response.success and isinstance(response.exception, (messaging.UnregisteredError, messaging.SenderIdMismatchError)):
            ref.delete()


# ---------- Payments ----------
# Only if the project sells something (config/plans.toml): without plans they are not deployed nor do they ask for their secrets.
import purchases  # noqa: E402

if purchases.enabled(purchases.catalog()):
    from purchases_ledger import purchases_account_deleted  # noqa: E402,F401
    from purchases_revenuecat import purchases_webhook, purchases_sync  # noqa: E402,F401
