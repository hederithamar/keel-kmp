"""python3 -I backend/firebase/functions/test_account_deletion.py

When a request to delete another person's account is carried out (`account_deletion.problem`)."""
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))  # with -I, the file's folder is not added by itself

import account_deletion  # noqa: E402

PENDING = {"uid": "ana", "by": "admin", "state": "pending", "reason": "spam"}


class ProblemTest(unittest.TestCase):
    def test_a_pending_request_from_an_admin_is_carried_out(self):
        self.assertIsNone(account_deletion.problem("ana", PENDING, True, False))

    def test_one_already_handled_is_not_repeated(self):
        for state in ("done", "failed"):
            self.assertEqual("not pending", account_deletion.problem("ana", {**PENDING, "state": state}, True, False))
        self.assertEqual("not pending", account_deletion.problem("ana", None, True, False))

    def test_it_must_be_for_this_account(self):
        self.assertEqual("not for this account", account_deletion.problem("luis", PENDING, True, False))

    def test_only_whoever_operates_the_app_asks_for_it(self):
        self.assertEqual("not requested by an admin", account_deletion.problem("ana", PENDING, False, False))

    def test_never_an_admin_account_nor_ones_own(self):
        self.assertEqual("the account is an admin's", account_deletion.problem("ana", PENDING, True, True))
        own = {**PENDING, "uid": "admin"}
        self.assertEqual("the account is the requester's own", account_deletion.problem("admin", own, True, False))

    def test_it_deletes_what_the_app_deletes(self):
        self.assertEqual({"roles", "roleRequests", "reports"}, {c for c, _, _ in account_deletion.TRACES})
        self.assertEqual(("requested", "spam", "conduct", "other"), account_deletion.REASONS)


if __name__ == "__main__":
    unittest.main()
