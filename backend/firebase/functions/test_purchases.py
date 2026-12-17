"""python3 -I backend/firebase/functions/test_purchases.py"""
import datetime
import pathlib
import subprocess
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))  # with -I, the file's folder is not added by itself
import purchases  # noqa: E402

UTC = datetime.timezone.utc
NOW = datetime.datetime(2026, 12, 16, 12, tzinfo=UTC)
CAT = {
    "pro": {"kind": "subscription", "amount": 0, "products": ["pro_mensual", "pro_anual"]},
    "creditos-10": {"kind": "credits", "amount": 10, "products": ["creditos_10"]},
}


def day(offset):
    return (NOW + datetime.timedelta(days=offset)).strftime("%Y-%m-%dT%H:%M:%SZ")


def sub(**fields):
    return {"expires_date": day(10), "period_type": "normal", **fields}


def one(raw):
    return purchases.subscriptions(CAT, {"subscriptions": {"pro_mensual": raw}}, NOW)["pro"]


class Catalog(unittest.TestCase):
    def test_is_up_to_date_with_plans_toml(self):
        root = pathlib.Path(__file__).resolve().parents[3]
        check = subprocess.run([sys.executable, "-I", str(root / "tools" / "plans.py"), "--check"], capture_output=True, text=True)
        self.assertEqual(0, check.returncode, check.stdout + check.stderr)

    def test_without_plans_there_are_no_payments(self):
        self.assertFalse(purchases.enabled({}))
        self.assertTrue(purchases.enabled(CAT))

    def test_a_google_product_counts_without_its_base_plan(self):
        self.assertEqual("pro", purchases.plan_of(CAT, "pro_anual:base-anual"))
        self.assertEqual("creditos-10", purchases.plan_of(CAT, "creditos_10"))
        self.assertIsNone(purchases.plan_of(CAT, "otro"))


class Notice(unittest.TestCase):
    def test_only_passes_with_the_exact_secret(self):
        self.assertTrue(purchases.authorized("Bearer abc", "Bearer abc"))
        self.assertFalse(purchases.authorized("Bearer abd", "Bearer abc"))
        self.assertFalse(purchases.authorized(None, "Bearer abc"))
        self.assertFalse(purchases.authorized("", ""))
        self.assertFalse(purchases.authorized("lo-que-sea", None))

    def test_who_it_concerns(self):
        event = {
            "app_user_id": "ana",
            "original_app_user_id": "$RCAnonymousID:87c6",
            "aliases": ["$RCAnonymousID:8069", "ana", "ana-vieja"],
        }
        self.assertEqual(["ana", "ana-vieja"], purchases.user_ids(event))

    def test_a_transfer_concerns_both(self):
        self.assertEqual(["ana", "luis"], purchases.user_ids({"type": "TRANSFER", "transferred_from": ["ana"], "transferred_to": ["luis"]}))

    def test_nothing_that_changes_the_document_path(self):
        self.assertEqual([], purchases.user_ids({"app_user_id": "a/b", "aliases": ["", None, "x" * 129, 7]}))


class Subscription(unittest.TestCase):
    def test_active(self):
        s = one(sub())
        self.assertEqual(("active", False, False), (s["status"], s["cancelsAtPeriodEnd"], s["billingIssue"]))
        self.assertEqual(s["periodEnd"], s["accessUntil"])
        self.assertEqual("pro_mensual", s["product"])

    def test_trialing(self):
        self.assertEqual("trialing", one(sub(period_type="trial"))["status"])

    def test_asked_to_cancel_keeps_access_until_it_expires(self):
        s = one(sub(unsubscribe_detected_at=day(-1)))
        self.assertEqual(("active", True), (s["status"], s["cancelsAtPeriodEnd"]))
        self.assertIsNotNone(s["accessUntil"])

    def test_expired(self):
        s = one(sub(expires_date=day(-1), unsubscribe_detected_at=day(-5)))
        self.assertEqual(("canceled", None, False), (s["status"], s["accessUntil"], s["cancelsAtPeriodEnd"]))

    def test_failed_charge_in_grace_period_keeps_access_and_warns(self):
        s = one(sub(expires_date=day(-1), grace_period_expires_date=day(5), billing_issues_detected_at=day(-1)))
        self.assertEqual(("active", True, False), (s["status"], s["billingIssue"], s["cancelsAtPeriodEnd"]))
        self.assertEqual(NOW + datetime.timedelta(days=5), s["accessUntil"])

    def test_failed_charge_with_no_grace_left_gives_no_access(self):
        s = one(sub(expires_date=day(-3), billing_issues_detected_at=day(-3)))
        self.assertEqual(("past_due", None, False), (s["status"], s["accessUntil"], s["billingIssue"]))

    def test_paused(self):
        s = one(sub(expires_date=day(-1), auto_resume_date=day(20)))
        self.assertEqual(("paused", None), (s["status"], s["accessUntil"]))

    def test_refunded_loses_access_even_if_not_expired(self):
        s = one(sub(refunded_at=day(-1)))
        self.assertEqual(("canceled", None), (s["status"], s["accessUntil"]))

    def test_of_two_products_of_the_plan_the_one_giving_longest_access_stays(self):
        subscriber = {"subscriptions": {"pro_mensual": sub(expires_date=day(-40)), "pro_anual:base": sub(expires_date=day(200)), "otro": sub()}}
        subs = purchases.subscriptions(CAT, subscriber, NOW)
        self.assertEqual(["pro"], list(subs))
        self.assertEqual(("active", "pro_anual"), (subs["pro"]["status"], subs["pro"]["product"]))

    def test_of_two_expired_the_latest_stays(self):
        subscriber = {"subscriptions": {"pro_mensual": sub(expires_date=day(-40)), "pro_anual": sub(expires_date=day(-2))}}
        self.assertEqual("pro_anual", purchases.subscriptions(CAT, subscriber, NOW)["pro"]["product"])

    def test_a_credits_product_is_not_a_subscription(self):
        self.assertEqual({}, purchases.subscriptions(CAT, {"subscriptions": {"creditos_10": sub()}}, NOW))

    def test_no_purchases(self):
        self.assertEqual({}, purchases.subscriptions(CAT, {}, NOW))


class Credits(unittest.TestCase):
    SUBSCRIBER = {"non_subscriptions": {"creditos_10": [{"id": "tx1"}, {"id": "tx2"}, {}], "pro_mensual": [{"id": "tx9"}], "otro": [{"id": "tx8"}]}}

    def test_each_purchase_gives_the_plans_credits(self):
        self.assertEqual({"tx1": ("creditos-10", 10), "tx2": ("creditos-10", 10)}, purchases.credit_purchases(CAT, self.SUBSCRIBER))

    def test_the_same_purchase_does_not_grant_twice(self):
        bought = purchases.credit_purchases(CAT, self.SUBSCRIBER)
        credits, new = purchases.settle(0, set(), bought)
        self.assertEqual((20, {"tx1", "tx2"}), (credits, set(new)))
        # The same notification again, and an old one arriving late with only one of the purchases.
        self.assertEqual((20, {}), purchases.settle(credits, set(new), bought))
        self.assertEqual((20, {}), purchases.settle(credits, set(new), {"tx1": ("creditos-10", 10)}))

    def test_a_new_purchase_adds_on_top_of_what_was_spent(self):
        credits, new = purchases.settle(3, {"tx1", "tx2"}, {**purchases.credit_purchases(CAT, self.SUBSCRIBER), "tx3": ("creditos-10", 10)})
        self.assertEqual((13, ["tx3"]), (credits, list(new)))

    def test_an_odd_id_is_made_fit_to_name_a_document(self):
        found = purchases.credit_purchases(CAT, {"non_subscriptions": {"creditos_10": [{"id": "a/b c"}]}})
        (tx,) = found
        self.assertRegex(tx, r"^h-[0-9a-f]{40}$")
        self.assertEqual(found, purchases.credit_purchases(CAT, {"non_subscriptions": {"creditos_10": [{"id": "a/b c"}]}}))

    def test_spend(self):
        self.assertEqual(7, purchases.spend(10, 3))
        self.assertEqual(0, purchases.spend(10, 10))
        self.assertIsNone(purchases.spend(10, 11))
        self.assertIsNone(purchases.spend(10, 0))
        self.assertIsNone(purchases.spend(10, -5))


class Document(unittest.TestCase):
    def test_what_does_not_apply_is_not_written(self):
        doc = purchases.document({"pro": one(sub(expires_date=day(-1)))}, 5)
        self.assertEqual(5, doc["credits"])
        self.assertNotIn("accessUntil", doc["subscriptions"]["pro"])
        self.assertEqual({"status", "periodEnd", "cancelsAtPeriodEnd", "billingIssue", "product"}, set(doc["subscriptions"]["pro"]))

    def test_the_statuses_are_the_ones_the_app_reads(self):
        kotlin = pathlib.Path(__file__).resolve().parents[3] / "extras/purchases/src/commonMain/kotlin/dev/keel/extras/purchases/PurchaseServer.kt"
        text = kotlin.read_text(encoding="utf-8")
        for status in purchases.STATUSES:
            self.assertIn(f'"{status}" to SubscriptionStatus.', text)
        for field in ("status", "periodEnd", "cancelsAtPeriodEnd", "billingIssue", "subscriptions", "credits"):
            self.assertIn(f'"{field}"', text)


if __name__ == "__main__":
    unittest.main()
