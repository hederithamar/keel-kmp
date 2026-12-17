"""python3 -I backend/firebase/functions/test_purchases_functions.py

The payment functions end to end, without Firebase or RevenueCat: Firestore is an in-memory dictionary and
RevenueCat a server on this machine that answers whatever the test sets. What it does **not** cover: Firebase
deploying them and the real transaction behaving the same (that is seen when deploying them to the test project).
"""
import datetime
import http.server
import json
import logging
import os
import pathlib
import sys
import threading
import types
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))  # with -I, the file's folder is not added by itself

# ---------- A fake Firestore ----------
DOCS = {}
SERVER_TIMESTAMP = "<server time>"


class Snap:
    def __init__(self, path):
        self.id, self.exists, self._data = path.rsplit("/", 1)[1], path in DOCS, DOCS.get(path)

    def to_dict(self):
        return dict(self._data) if self._data is not None else None


class Ref:
    def __init__(self, path):
        self.path = path

    def collection(self, name):
        return Coll(f"{self.path}/{name}")

    def get(self, transaction=None):
        return Snap(self.path)

    def delete(self):
        DOCS.pop(self.path, None)


class Coll:
    def __init__(self, path):
        self.path = path

    def document(self, doc_id):
        return Ref(f"{self.path}/{doc_id}")


class Transaction:
    def create(self, ref, data):
        assert ref.path not in DOCS, f"{ref.path} ya existe"
        DOCS[ref.path] = dict(data)

    def set(self, ref, data):
        DOCS[ref.path] = dict(data)

    def update(self, ref, data):
        DOCS[ref.path] = {**DOCS[ref.path], **data}


class Db:
    def collection(self, name):
        return Coll(name)

    def transaction(self):
        return Transaction()

    def get_all(self, refs, transaction=None):
        return [Snap(r.path) for r in refs]


firestore = types.SimpleNamespace(client=lambda: Db(), transactional=lambda f: f, SERVER_TIMESTAMP=SERVER_TIMESTAMP)
sys.modules["firebase_admin"] = types.SimpleNamespace(firestore=firestore)


# ---------- A fake firebase_functions ----------
class Response:
    def __init__(self, body="", status=200):
        self.status = status


class HttpsError(Exception):
    def __init__(self, code, message):
        super().__init__(message)
        self.code = code


plain = lambda **_: (lambda f: f)  # noqa: E731 — the decorators leave the function as is
https_fn = types.SimpleNamespace(
    on_request=plain, on_call=plain, Response=Response, Request=object, CallableRequest=object, HttpsError=HttpsError,
    FunctionsErrorCode=types.SimpleNamespace(UNAUTHENTICATED="unauthenticated", UNAVAILABLE="unavailable"),
)
firestore_fn = types.SimpleNamespace(on_document_deleted=plain)
sys.modules["firebase_functions"] = types.SimpleNamespace(https_fn=https_fn, firestore_fn=firestore_fn)


# ---------- A fake RevenueCat ----------
class Provider(http.server.BaseHTTPRequestHandler):
    subscribers, asked, down = {}, [], False

    def do_GET(self):  # noqa: N802
        Provider.asked.append((self.path, self.headers.get("Authorization")))
        if Provider.down or self.headers.get("Authorization") != "Bearer sk_prueba":
            self.send_response(503 if Provider.down else 401)
            self.end_headers()
            return
        uid = self.path.rsplit("/", 1)[1]
        body = json.dumps({"subscriber": Provider.subscribers.get(uid, {})}).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Provider)
threading.Thread(target=server.serve_forever, daemon=True).start()
os.environ.update(REVENUECAT_API=f"http://127.0.0.1:{server.server_port}/v1", REVENUECAT_API_KEY="sk_prueba", REVENUECAT_WEBHOOK_AUTH="Bearer secreto")
for proxy in ("HTTP_PROXY", "HTTPS_PROXY", "http_proxy", "https_proxy", "ALL_PROXY", "all_proxy"):
    os.environ.pop(proxy, None)
os.environ["NO_PROXY"] = os.environ["no_proxy"] = "127.0.0.1,localhost"

logging.disable(logging.CRITICAL)  # failures provoked on purpose do not dirty the output
import purchases_ledger  # noqa: E402
import purchases_revenuecat as rc  # noqa: E402

rc.CATALOG = {
    "pro": {"kind": "subscription", "amount": 0, "products": ["pro_mensual"]},
    "creditos-10": {"kind": "credits", "amount": 10, "products": ["creditos_10"]},
}


def day(offset):
    return (datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=offset)).strftime("%Y-%m-%dT%H:%M:%SZ")


class Request:
    def __init__(self, event, auth="Bearer secreto", method="POST"):
        self.method, self.headers, self._body = method, ({"Authorization": auth} if auth else {}), {"event": event, "api_version": "1.0"}

    def get_json(self, silent=False):
        return self._body


class Functions(unittest.TestCase):
    def setUp(self):
        DOCS.clear()
        DOCS["users/ana"] = {"name": "Ana"}
        Provider.subscribers, Provider.asked, Provider.down = {}, [], False

    def notify(self, event_id="e1", **kwargs):
        return rc.purchases_webhook(Request({"id": event_id, "type": "RENEWAL", "app_user_id": "ana"}, **kwargs)).status

    def test_a_notification_stores_what_the_provider_says_now_not_what_the_notification_says(self):
        Provider.subscribers["ana"] = {"subscriptions": {"pro_mensual": {"expires_date": day(10), "period_type": "trial"}}}
        self.assertEqual(200, self.notify())
        saved = DOCS["purchases/ana"]
        self.assertEqual("trialing", saved["subscriptions"]["pro"]["status"])
        self.assertIn("accessUntil", saved["subscriptions"]["pro"])
        self.assertEqual((0, SERVER_TIMESTAMP), (saved["credits"], saved["updatedAt"]))
        self.assertEqual([("/v1/subscribers/ana", "Bearer sk_prueba")], Provider.asked)

    def test_an_old_notification_arriving_late_gives_nobody_back_anything(self):
        Provider.subscribers["ana"] = {"subscriptions": {"pro_mensual": {"expires_date": day(-1)}}}
        # The notification says "initial purchase", but today the provider says it already expired.
        self.assertEqual(200, rc.purchases_webhook(Request({"id": "old", "type": "INITIAL_PURCHASE", "app_user_id": "ana", "expiration_at_ms": 9999999999999})).status)
        self.assertEqual("canceled", DOCS["purchases/ana"]["subscriptions"]["pro"]["status"])
        self.assertNotIn("accessUntil", DOCS["purchases/ana"]["subscriptions"]["pro"])

    def test_without_the_secret_nothing_is_queried(self):
        self.assertEqual(401, self.notify(auth="Bearer otro"))
        self.assertEqual(401, self.notify(auth=None))
        self.assertEqual(405, self.notify(method="GET"))
        self.assertEqual([], Provider.asked)
        self.assertNotIn("purchases/ana", DOCS)

    def test_the_same_notification_and_purchase_grant_credits_only_once(self):
        Provider.subscribers["ana"] = {"non_subscriptions": {"creditos_10": [{"id": "tx1"}]}}
        for _ in range(3):
            self.assertEqual(200, self.notify())
        self.assertEqual(10, DOCS["purchases/ana"]["credits"])
        self.assertEqual({"plan": "creditos-10", "credits": 10, "at": SERVER_TIMESTAMP}, DOCS["purchases/ana/credited/tx1"])
        Provider.subscribers["ana"]["non_subscriptions"]["creditos_10"].append({"id": "tx2"})
        self.assertEqual(200, self.notify("e2"))
        self.assertEqual(20, DOCS["purchases/ana"]["credits"])

    def test_spending_and_querying_again_does_not_give_back_what_was_spent(self):
        Provider.subscribers["ana"] = {"non_subscriptions": {"creditos_10": [{"id": "tx1"}]}}
        self.notify()
        self.assertTrue(purchases_ledger.spend("ana", 4))
        self.assertFalse(purchases_ledger.spend("ana", 7))
        self.assertFalse(purchases_ledger.spend("luis", 1))
        self.notify("e2")
        self.assertEqual(6, DOCS["purchases/ana"]["credits"])

    def test_if_the_provider_does_not_answer_a_resend_is_requested_and_nothing_is_deleted(self):
        Provider.subscribers["ana"] = {"subscriptions": {"pro_mensual": {"expires_date": day(10)}}}
        self.notify()
        Provider.down = True
        self.assertEqual(500, self.notify("e2"))
        self.assertEqual("active", DOCS["purchases/ana"]["subscriptions"]["pro"]["status"])

    def test_a_notification_about_someone_not_in_the_app_stores_nothing(self):
        self.assertEqual(200, rc.purchases_webhook(Request({"id": "e", "app_user_id": "unknown", "aliases": ["$RCAnonymousID:1"]})).status)
        self.assertEqual([], Provider.asked)
        self.assertEqual(["users/ana"], list(DOCS))

    def test_deleting_the_account_deletes_what_was_bought_but_coming_back_does_not_return_spent_credits(self):
        Provider.subscribers["ana"] = {"non_subscriptions": {"creditos_10": [{"id": "tx1"}]}, "subscriptions": {"pro_mensual": {"expires_date": day(10)}}}
        self.notify()
        self.assertTrue(purchases_ledger.spend("ana", 10))
        purchases_ledger.purchases_account_deleted(types.SimpleNamespace(params={"uid": "ana"}))
        self.assertNotIn("purchases/ana", DOCS)
        self.assertIn("purchases/ana/credited/tx1", DOCS)
        # Without a profile, a late notification stores nothing about her again.
        del DOCS["users/ana"]
        self.notify("late")
        self.assertNotIn("purchases/ana", DOCS)
        # She comes back with the same account: her subscription continues (she keeps paying it), the spent credits do not return.
        DOCS["users/ana"] = {"name": "Ana"}
        self.notify("returns")
        self.assertEqual(0, DOCS["purchases/ana"]["credits"])
        self.assertEqual("active", DOCS["purchases/ana"]["subscriptions"]["pro"]["status"])
        purchases_ledger.forget("nobody")  # deleting what does not exist does not fail

    def test_the_app_asks_to_catch_up_only_for_its_own_session(self):
        Provider.subscribers["ana"] = {"subscriptions": {"pro_mensual": {"expires_date": day(10)}}}
        self.assertEqual({}, rc.purchases_sync(types.SimpleNamespace(auth=types.SimpleNamespace(uid="ana"), data={"uid": "luis"})))
        self.assertEqual("active", DOCS["purchases/ana"]["subscriptions"]["pro"]["status"])
        with self.assertRaises(HttpsError) as no_session:
            rc.purchases_sync(types.SimpleNamespace(auth=None, data={}))
        self.assertEqual("unauthenticated", no_session.exception.code)
        Provider.down = True
        with self.assertRaises(HttpsError) as down:
            rc.purchases_sync(types.SimpleNamespace(auth=types.SimpleNamespace(uid="ana"), data={}))
        self.assertEqual("unavailable", down.exception.code)


if __name__ == "__main__":
    unittest.main()
