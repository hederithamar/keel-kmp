#!/usr/bin/env python3
"""
Uploads to Cloudflare R2 the content the gate hands out (README.md) and publishes the gate: every folder of `content/` is a key
and `content.toml` says who gets it by default. The index carries the hash of each file, so the app only downloads what changed.

    python3 -I backend/cloudflare/publish.py                        # rehearsal: which keys there are and which are undecided
    python3 -I backend/cloudflare/publish.py --env dev              # uploads what changed and publishes the gate
    python3 -I backend/cloudflare/publish.py --env prod --dry-run   # what it would take, without uploading

The index goes last: while the files are going up, nobody hears about the new ones.
"""
import argparse
import concurrent.futures
import hashlib
import json
import mimetypes
import os
import re
import subprocess
import sys
import tempfile
import tomllib

HERE = os.path.dirname(os.path.abspath(__file__))
CONTENT = os.path.join(HERE, "content")
# The same as PATH in src/gate.js: what does not fit could be uploaded but never asked for.
KEY = re.compile(r"[A-Za-z0-9][A-Za-z0-9~_-]{0,79}")
FILE = re.compile(r"[A-Za-z0-9][A-Za-z0-9~._/-]{0,299}")


def environment(name):
    """The bucket of [env.name] in wrangler.toml."""
    with open(os.path.join(HERE, "wrangler.toml"), "rb") as f:
        found = tomllib.load(f).get("env", {}).get(name)
    if not found:
        sys.exit(f"wrangler.toml has no [env.{name}]")
    if found["vars"]["FIREBASE_PROJECT"].startswith("your-project"):
        sys.exit(f"wrangler.toml: put your Firebase project in [env.{name}]")
    return found["r2_buckets"][0]["bucket_name"]


def defaults():
    with open(os.path.join(HERE, "content.toml"), "rb") as f:
        return tomllib.load(f)


def within(key, entry):
    """The keys [key] is part of: those in its name ("course~x" belongs to "course") and those its table says."""
    parts = key.split("~")
    return ["~".join(parts[:n]) for n in range(len(parts) - 1, 0, -1)] + entry.get("within", [])


def files_of(folder):
    """The files under [folder], with `/`. What starts with a dot (.DS_Store) is not content."""
    for place, folders, names in os.walk(folder):
        folders[:] = [f for f in folders if not f.startswith(".")]
        for name in names:
            if not name.startswith("."):
                yield os.path.relpath(os.path.join(place, name), folder).replace(os.sep, "/")


def build(access, content=CONTENT):
    """The index: `{ key: { default, title, within, files: { file: hash } } }`. It stops at whatever is not clear."""
    keys = sorted(k for k in os.listdir(content) if os.path.isdir(os.path.join(content, k)) and not k.startswith("."))
    for key, entry in access.items():
        if not set(entry) <= {"default", "title", "within"} or entry.get("default") not in ("public", "hidden"):
            sys.exit(f"content.toml: {key} takes default (public or hidden) and, if needed, title and within")
        if key not in keys:
            sys.exit(f"content.toml: there is no folder content/{key}")
    index, owner = {}, {}
    for key in keys:
        if not KEY.fullmatch(key):
            sys.exit(f"the key {key!r} cannot be asked for")
        hashes = {}
        for path in sorted(files_of(os.path.join(content, key))):
            if not FILE.fullmatch(path):
                sys.exit(f"the path {path!r} of {key} cannot be asked for")
            # The app asks for a path without saying whose it is.
            if path in owner:
                sys.exit(f"{path} is in {owner[path]} and in {key}: a file belongs to one key")
            owner[path] = key
            with open(os.path.join(content, key, path), "rb") as f:
                hashes[path] = hashlib.sha256(f.read()).hexdigest()[:16]
        entry = access.get(key, {})
        index[key] = {"files": hashes, "within": within(key, entry)} | {k: entry[k] for k in ("default", "title") if k in entry}
    return index


def wrangler(*args):
    env = {**os.environ, "WRANGLER_SEND_METRICS": "false", "WRANGLER_HIDE_BANNER": "true"}
    return subprocess.run([os.path.join(HERE, "node_modules", ".bin", "wrangler"), *args], cwd=HERE, env=env, capture_output=True, text=True)


def published(bucket):
    """The index that is already up, to upload only what changed. If it could not be read, everything goes up."""
    with tempfile.TemporaryDirectory() as folder:
        path = os.path.join(folder, "index.json")
        result = wrangler("r2", "object", "get", f"{bucket}/index.json", "--file", path, "--remote")
        try:
            with open(path, encoding="utf-8") as f:
                return json.load(f)
        except (OSError, ValueError):
            print(f"What is already in {bucket} could not be read: everything goes up.\n{result.stderr[-300:]}", file=sys.stderr)
            return {}


def changed(index, before):
    """[(key, file)] of [index] that are not the same in [before]."""
    return [(key, path) for key, entry in index.items() for path, digest in entry["files"].items()
            if before.get(key, {}).get("files", {}).get(path) != digest]


def put(bucket, name, path, kind):
    for _ in range(3):  # a single network failure does not throw away the whole upload
        result = wrangler("r2", "object", "put", f"{bucket}/{name}", "--file", path, "--content-type", kind, "--remote")
        if result.returncode == 0:
            return
    raise RuntimeError(f"{name} was not uploaded:\n{result.stdout[-600:]}{result.stderr[-600:]}")


def upload(index, bucket):
    jobs = changed(index, published(bucket))
    print(f"Uploading {len(jobs)} files.", flush=True)
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        list(pool.map(lambda j: put(bucket, f"content/{j[0]}/{j[1]}", os.path.join(CONTENT, *j), mimetypes.guess_type(j[1])[0] or "application/octet-stream"), jobs))
    with tempfile.NamedTemporaryFile("w", suffix=".json", encoding="utf-8") as f:
        json.dump(index, f, ensure_ascii=False, sort_keys=True)
        f.flush()
        put(bucket, "index.json", f.name, "application/json")


def show(index):
    print(f"{len(index)} keys, {sum(len(e['files']) for e in index.values())} files")
    for kind, name in (("public", "Public"), ("hidden", "Hidden"), (None, "Undecided (nobody gets them)")):
        keys = [k for k, e in index.items() if e.get("default") == kind]
        print(f"  {name}: {len(keys)}" + (f" · {', '.join(keys)}" if keys else ""))


def main(args):
    parser = argparse.ArgumentParser(description="Uploads the content of the gate and publishes it.")
    parser.add_argument("--env", help="an environment of wrangler.toml (dev, prod); without it, a rehearsal")
    parser.add_argument("--dry-run", action="store_true", help="check and show, without uploading")
    chosen = parser.parse_args(args)
    index = build(defaults())
    show(index)
    bucket = environment(chosen.env) if chosen.env else None
    if not bucket or chosen.dry_run:
        print("Rehearsal: nothing was uploaded.")
        return
    upload(index, bucket)
    result = wrangler("deploy", "--env", chosen.env)
    if result.returncode != 0:
        sys.exit(f"The content went up, but the gate was not published:\n{result.stdout[-600:]}{result.stderr[-600:]}")
    print(f"Done in {chosen.env}.\n{result.stdout[-400:]}")


if __name__ == "__main__":
    main(sys.argv[1:])
