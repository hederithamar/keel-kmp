"""What publish.py uploads and when it stops. It neither touches the network nor needs wrangler.  python3 -I backend/cloudflare/test/test_publish.py"""
import contextlib
import io
import os
import sys
import tempfile
import unittest
import unittest.mock

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import publish  # noqa: E402


class Index(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.write("guide~team/data/guide.json", "{}")
        self.write("course~cooking/courses/cooking.json", "{}")
        self.write(".DS_Store", "")
        self.write("course~cooking/.DS_Store", "")

    def write(self, path, text):
        path = os.path.join(self.dir.name, path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)

    def build(self, **access):
        return publish.build({k.replace("__", "~"): v for k, v in access.items()}, self.dir.name)

    def test_each_folder_is_a_key_with_what_its_table_says(self):
        index = self.build(guide__team={"default": "hidden", "title": "Team", "within": ["screen~team"]})
        self.assertEqual({"guide~team", "course~cooking"}, set(index))
        team = index["guide~team"]
        self.assertEqual(("hidden", "Team", ["guide", "screen~team"], ["data/guide.json"]), (team["default"], team["title"], team["within"], list(team["files"])))
        self.assertNotIn("default", index["course~cooking"], "undecided: it goes up closed")

    def test_only_what_changed_goes_up(self):
        index = self.build()
        self.assertEqual([], publish.changed(index, index))
        self.assertEqual(2, len(publish.changed(index, {})))
        self.write("guide~team/data/guide.json", '{"pages": []}')
        self.assertEqual([("guide~team", "data/guide.json")], publish.changed(self.build(), index))

    def test_what_is_unclear_stops_it(self):
        for bad in ({"guide__team": {}}, {"guide__team": {"default": "all"}}, {"guide__team": {"default": "public", "files": []}}, {"nothing": {"default": "public"}}):
            with self.assertRaises(SystemExit, msg=str(bad)):
                self.build(**bad)

    def test_a_file_belongs_to_one_key(self):
        self.write("course~cooking/data/guide.json", "{}")
        with self.assertRaises(SystemExit):
            self.build()

    def test_a_name_the_gate_does_not_accept_stops_it(self):
        self.write("guide~team/data/my guide.json", "{}")
        with self.assertRaises(SystemExit):
            self.build()


class Order(unittest.TestCase):
    """The content goes up before the gate, and a rehearsal uploads nothing."""

    def run_main(self, *args):
        did = []
        with unittest.mock.patch.multiple(publish, build=lambda access: {}, environment=lambda name: f"bucket-{name}", upload=lambda index, bucket: did.append(bucket),
                                          wrangler=lambda *a: did.append(" ".join(a)) or unittest.mock.Mock(returncode=0, stdout="")), contextlib.redirect_stdout(io.StringIO()):
            publish.main(list(args))
        return did

    def test_first_the_content(self):
        self.assertEqual(["bucket-dev", "deploy --env dev"], self.run_main("--env", "dev"))
        self.assertEqual([], self.run_main("--env", "prod", "--dry-run"))
        self.assertEqual([], self.run_main())

    def test_without_your_project_nothing_is_published(self):
        with unittest.mock.patch.object(publish.tomllib, "load", return_value={"env": {"dev": {"vars": {"FIREBASE_PROJECT": "your-project-dev"}}}}):
            for name in ("dev", "other"):
                with self.assertRaises(SystemExit):
                    publish.environment(name)


if __name__ == "__main__":
    unittest.main()
