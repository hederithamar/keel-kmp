"""Payments with RevenueCat. They are only deployed if `config/plans.toml` has plans (see the end of main.py).

- `purchases_webhook`: the address registered in RevenueCat (Integrations › Webhooks). It checks the `Authorization`
  header, and for each person in the notification it asks RevenueCat how they are **now** and stores it.
- `purchases_sync`: called by the app right after paying, so it does not wait for the notification. It does the same,
  for the signed-in person.

Secrets (set once: `firebase functions:secrets:set NAME`):
- `REVENUECAT_API_KEY`: the project's **secret** key in RevenueCat (API keys › Secret API key).
- `REVENUECAT_WEBHOOK_AUTH`: what you typed in "Authorization header value" when registering the webhook.
"""
import datetime
import json
import logging
import os
import urllib.error
import urllib.parse
import urllib.request

from firebase_functions import https_fn

import purchases
import purchases_ledger

CATALOG = purchases.catalog()
API = os.environ.get("REVENUECAT_API", "https://api.revenuecat.com/v1")
TIMEOUT = 20


@https_fn.on_request(secrets=["REVENUECAT_API_KEY", "REVENUECAT_WEBHOOK_AUTH"])
def purchases_webhook(req: https_fn.Request) -> https_fn.Response:
    if req.method != "POST":
        return https_fn.Response("", status=405)
    if not purchases.authorized(req.headers.get("Authorization"), os.environ.get("REVENUECAT_WEBHOOK_AUTH")):
        return https_fn.Response("", status=401)
    event = (req.get_json(silent=True) or {}).get("event") or {}
    try:
        for uid in purchases.user_ids(event):
            _sync(uid)
    except Exception:  # noqa: BLE001 — with a status other than 200, RevenueCat sends it again.
        logging.exception("purchases_webhook: could not apply notification %s", event.get("id"))
        return https_fn.Response("", status=500)
    return https_fn.Response("", status=200)


@https_fn.on_call(secrets=["REVENUECAT_API_KEY"])
def purchases_sync(req: https_fn.CallableRequest) -> dict:
    if req.auth is None:
        raise https_fn.HttpsError(https_fn.FunctionsErrorCode.UNAUTHENTICATED, "Sign-in required.")
    try:
        _sync(req.auth.uid)
    except Exception as e:  # noqa: BLE001 — the app sees it as "paid, pending confirmation" and fetches it later.
        logging.exception("purchases_sync: could not query")
        raise https_fn.HttpsError(https_fn.FunctionsErrorCode.UNAVAILABLE, "Could not confirm right now.") from e
    return {}


def _sync(uid: str) -> None:
    if not purchases_ledger.exists(uid):
        return
    subscriber = _subscriber(uid)
    now = datetime.datetime.now(datetime.timezone.utc)
    purchases_ledger.save(uid, purchases.subscriptions(CATALOG, subscriber, now), purchases.credit_purchases(CATALOG, subscriber))


def _subscriber(uid: str) -> dict:
    """What RevenueCat knows about [uid] now (GET /v1/subscribers/{id}, with the secret key)."""
    request = urllib.request.Request(f"{API}/subscribers/{urllib.parse.quote(uid, safe='')}")
    request.add_header("Authorization", "Bearer " + os.environ["REVENUECAT_API_KEY"])
    request.add_header("Accept", "application/json")
    with urllib.request.urlopen(request, timeout=TIMEOUT) as response:  # noqa: S310 — fixed provider address.
        return json.loads(response.read()).get("subscriber") or {}
