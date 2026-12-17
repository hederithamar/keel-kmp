"""python3 -I backend/firebase/functions/test_role_notices.py"""
import datetime
import pathlib
import sys
import tomllib
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))  # with -I, the file's folder is not added by itself
import role_notices  # noqa: E402

CAT = role_notices.catalog()
NOW = datetime.datetime(2026, 12, 16, tzinfo=datetime.timezone.utc)
NAMES = {"organization": "Acme", "branch": "Centro", "group": "Los martes"}


class Catalog(unittest.TestCase):
    def test_is_up_to_date_with_roles_toml(self):
        toml = pathlib.Path(__file__).resolve().parents[3] / "config" / "roles.toml"
        roles = tomllib.loads(toml.read_text(encoding="utf-8"))["role"]
        # The catalog gives each name in one language or several; the server receives it in all of them.
        said = lambda v: v if isinstance(v, str) else v["es"]
        self.assertEqual({r["kind"]: said(r["name"]) for r in roles}, {k: v["name"]["es"] for k, v in CAT.items()})
        self.assertEqual({r["kind"]: r["granted_by"] for r in roles}, {k: v["granted_by"] for k, v in CAT.items()})


class When(unittest.TestCase):
    def test_granted(self):
        active = {"state": "active", "grantedAt": 1}
        self.assertTrue(role_notices.granted(None, active))
        self.assertTrue(role_notices.granted({"state": "revoked"}, active))
        self.assertTrue(role_notices.granted({"state": "active", "grantedAt": 0}, active))
        self.assertFalse(role_notices.granted(active, {**active, "name": "Otro nombre"}))
        self.assertFalse(role_notices.granted(active, {"state": "revoked"}))
        self.assertFalse(role_notices.granted(active, None))

    def test_removed(self):
        self.assertTrue(role_notices.revoked({"state": "active"}, {"state": "revoked"}))
        self.assertFalse(role_notices.revoked({"state": "active"}, None))
        self.assertFalse(role_notices.revoked({"state": "revoked"}, {"state": "revoked"}))

    def test_request(self):
        pending = {"state": "pending", "createdAt": 1}
        self.assertTrue(role_notices.new_pending(None, pending))
        self.assertTrue(role_notices.new_pending({"state": "rejected"}, pending))
        self.assertTrue(role_notices.new_pending({"state": "pending", "createdAt": 0}, pending))
        self.assertFalse(role_notices.new_pending(pending, pending))
        self.assertEqual("approved", role_notices.decided(pending, {"state": "approved"}))
        self.assertEqual("rejected", role_notices.decided(pending, {"state": "rejected"}))
        self.assertIsNone(role_notices.decided(pending, {"state": "cancelled"}))
        self.assertIsNone(role_notices.decided({"state": "approved"}, {"state": "approved"}))

    def test_one_notice_per_request_per_day(self):
        self.assertFalse(role_notices.too_soon(None, NOW))
        self.assertTrue(role_notices.too_soon(NOW - datetime.timedelta(hours=23), NOW))
        self.assertFalse(role_notices.too_soon(NOW - datetime.timedelta(hours=25), NOW))
        self.assertEqual("request~branches~centro~roleRequests~ana_staff", role_notices.quiet_id("branches/centro/roleRequests/ana_staff"))


class WhatItSays(unittest.TestCase):
    def test_phrase_with_its_place(self):
        self.assertEqual("Personal de Centro", role_notices.phrase(CAT, {"kind": "staff"}, NAMES, "es"))
        self.assertEqual("Dueño de Acme", role_notices.phrase(CAT, {"kind": "owner"}, NAMES, "es"))
        self.assertEqual("Responsable de Los martes", role_notices.phrase(CAT, {"kind": "group-lead"}, NAMES, "es"))
        self.assertEqual("Personal", role_notices.phrase(CAT, {"kind": "staff"}, {}, "es"))
        # An app role has no place: its tagline names none.
        self.assertEqual("Moderación de la app", role_notices.phrase(CAT, {"kind": "moderator"}, {}, "es"))
        self.assertIsNone(role_notices.phrase(CAT, {"kind": "no-existe"}, NAMES))

    def test_notifies_a_role_another_person_granted(self):
        role = {"uid": "ana", "kind": "staff", "grantedVia": "request", "grantedBy": "luis"}
        push = role_notices.granted_push(CAT, role, NAMES, "es")
        self.assertEqual("Ahora eres Personal de Centro.", push["body"])
        self.assertEqual({"link": "roles"}, push["data"])
        self.assertIsNone(role_notices.granted_push(CAT, {**role, "grantedVia": "code"}, NAMES))
        self.assertIsNone(role_notices.granted_push(CAT, {"uid": "ana", "kind": "client", "grantedVia": "self", "grantedBy": "ana"}, NAMES))

    def test_notifies_a_role_another_person_removed(self):
        role = {"uid": "ana", "kind": "staff", "revokedBy": "luis"}
        self.assertEqual("Ya no eres Personal de Centro.", role_notices.revoked_push(CAT, role, NAMES, "es")["body"])
        self.assertIsNone(role_notices.revoked_push(CAT, {**role, "revokedBy": "ana"}, NAMES))

    def test_request_and_reply(self):
        request = {"uid": "ana", "kind": "staff", "name": "Ana  Luisa\nMora"}
        self.assertEqual("Ana Luisa Mora pide ser Personal de Centro.", role_notices.request_push(CAT, request, NAMES, "es")["body"])
        self.assertIsNotNone(role_notices.decision_push(CAT, request, NAMES, "rejected"))
        self.assertIsNone(role_notices.decision_push(CAT, request, NAMES, "approved"))

    def test_each_person_in_their_language(self):
        role = {"uid": "ana", "kind": "staff", "grantedVia": "request", "grantedBy": "luis"}
        english = role_notices.granted_push(CAT, role, NAMES, "en")
        self.assertEqual(("You have a new role", "You are now Staff at Centro."), (english["title"], english["body"]))
        self.assertEqual("Ya tienes una función nueva", role_notices.granted_push(CAT, role, NAMES, "es")["title"])
        self.assertEqual("Someone is asking to be Staff at Centro.", role_notices.request_push(CAT, {"kind": "staff"}, NAMES, "en")["body"])
        self.assertEqual("Alguien pide ser Personal de Centro.", role_notices.request_push(CAT, {"kind": "staff"}, NAMES, "es")["body"])
        # With no language given, the fallback.
        self.assertEqual(english, role_notices.granted_push(CAT, role, NAMES))

    def test_the_phone_language(self):
        self.assertEqual("es", role_notices.language("es"))
        self.assertEqual("es", role_notices.language("es-MX"))
        self.assertEqual("es", role_notices.language("ES_419"))
        self.assertEqual("en", role_notices.language("en-US"))
        # One the app does not carry, or a phone that did not say it: the fallback.
        self.assertEqual(role_notices.FALLBACK, role_notices.language("ja-JP"))
        self.assertEqual(role_notices.FALLBACK, role_notices.language(None))
        self.assertEqual(role_notices.FALLBACK, role_notices.language(42))

    def test_notices_exist_in_every_language_with_the_same_placeholders(self):
        import string
        holes = lambda text: {name for _, name, _, _ in string.Formatter().parse(text) if name}
        for key, text in role_notices.TEXTS["push"].items():
            for lang in role_notices.TEXTS["languages"]:
                self.assertIn(lang, text, f"{key} is not in {lang}")
                self.assertEqual(holes(text["en"]), holes(text[lang]), key)

    def test_cuts_what_is_long(self):
        push = role_notices.request_push(CAT, {"kind": "staff", "name": "x" * 500}, {"branch": "y" * 500})
        self.assertLessEqual(len(push["body"]), role_notices.BODY_MAX)


class ToWhom(unittest.TestCase):
    def test_place(self):
        self.assertEqual({"app": "all"}, role_notices.place_of("app", "all", None))
        self.assertEqual({"app": "all", "organization": "acme"}, role_notices.place_of("organizations", "acme", None))
        self.assertEqual({"app": "all", "organization": "acme", "branch": "centro"}, role_notices.place_of("branches", "centro", {"organization": "acme"}))
        self.assertEqual(
            {"app": "all", "organization": "acme", "branch": "centro", "group": "g1"},
            role_notices.place_of("groups", "g1", {"organization": "acme", "branch": "centro"}),
        )

    def test_the_closest_reviews_and_lastly_the_admin(self):
        place = {"organization": "acme", "branch": "centro"}
        self.assertEqual([("organizations", "acme", "owner"), ("admins", None, None)], role_notices.approvers(CAT, "staff", place))
        group = {"organization": "acme", "branch": "centro", "group": "g1"}
        self.assertEqual(
            [("branches", "centro", "staff"), ("organizations", "acme", "owner"), ("admins", None, None)],
            role_notices.approvers(CAT, "group-lead", group),
        )
        # A branch without an organization: only whoever operates the app is left.
        self.assertEqual([("admins", None, None)], role_notices.approvers(CAT, "staff", {"organization": None, "branch": "centro"}))
        self.assertEqual([], role_notices.approvers(CAT, "no-existe", place))

    def test_valid(self):
        role = {"kind": "owner", "state": "active"}
        self.assertTrue(role_notices.holds(role, "owner", NOW))
        self.assertFalse(role_notices.holds(role, "staff", NOW))
        self.assertFalse(role_notices.holds({**role, "state": "revoked"}, "owner", NOW))
        self.assertFalse(role_notices.holds({**role, "expiresAt": NOW - datetime.timedelta(days=1)}, "owner", NOW))
        self.assertTrue(role_notices.holds({**role, "expiresAt": NOW + datetime.timedelta(days=1)}, "owner", NOW))


if __name__ == "__main__":
    unittest.main()
