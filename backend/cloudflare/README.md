# The content gate (Cloudflare, optional)

Hosting cannot tell who is asking: whatever it publishes, anyone can download. This Worker hands out the files stored in
Cloudflare R2 **only to who may see them**, with the session of the app. Without it, everything comes from Hosting and
the app works the same. Why it is like this: [decision 013](../../docs/decisions/013-the-server-decides-who-gets-content.md).

`GET /catalog`, `GET /content/{key with ~}/{file}` and, for whoever operates the app, `GET /contents`, with
`Authorization: Bearer {Firebase session}` or, for the iPhone's player, the `session` cookie. What it answers is at the
top of `src/gate.js`.

| File | What it does |
| --- | --- |
| `content/{key}/` | **Yours.** The files of each key, at the path the app asks for: `content/guide~team/data/guide.json` is `data/guide.json` |
| `content.toml` | **Yours.** Who gets each key by default. A folder that is not there goes up closed |
| `wrangler.toml` | **Yours.** Your Worker's names, your R2 buckets and your Firebase projects |
| `publish.py` | Uploads what changed and publishes the gate |
| `src/session.js` | Checks the signature, the project and the dates of the session |
| `src/access.js` | Decides with `sections/`, `viewers/{uid}` ([60-sections.rules](../firebase/rules/60-sections.rules)) and `index.json` |
| `src/gate.js` | Receives the request and hands out the file, whole or in pieces |
| `test/` | `node --test backend/cloudflare/test/*.test.js` and `python3 -I backend/cloudflare/test/test_publish.py`; also in `tools/verify.sh` |

## Who gets something

`sections/{key with ~}` rules; if there is nothing there (or its `until` has passed), its `default`.

| `sections/{key}` | Who downloads it |
| --- | --- |
| It does not exist | Its default: `public`, anyone with an account; `hidden` or undecided, nobody |
| `openTo: ["everyone"]` | Anyone with an account |
| `openTo: [lists]` | Whoever is on one of those `viewerLists` |
| Without `openTo` (locked or hidden) | Nobody |

What contains it has to be open too: the keys in its name (`guide~team` belongs to `guide`) and those in `within`.

## Turning it on

1. In Cloudflare: turn on R2 and create a bucket per environment, **without public access** (it would go around the gate).
2. Put your names in `wrangler.toml` and run `npm ci` in this folder. Each computer signs in once, with only what it
   needs: `node_modules/.bin/wrangler login --scopes account:read user:read workers:write workers_scripts:write`.
3. Put the files in `content/{key}/`, decide in `content.toml` and take them out of `backend/firebase/public`.
4. `python3 -I backend/cloudflare/publish.py --env dev`. It says the address of the gate.
5. Put that address in the Hosting manifest: `"gate": "https://…"` ([foundation/content](../../foundation/content/README.md)).
   The app starts asking it as soon as it reads it; there is nothing to turn on in the code.
6. A whole section that depends on the gate also contributes a `GatedSection`, so it hides on its own for whoever does
   not get it.

## Pitfalls

- **First the gate, then Hosting.** The app removes its copy of what leaves the manifest: if the gate does not have it yet,
  nobody can download it.
- **Versions of the app from before the gate** only read Hosting: raise `minSupported` (`config/app.json`) before taking
  something out of there.
- **403 and 503 are not the same.** With 403 the app removes what it saved; with 503 it could not be checked and it
  keeps it. An error never becomes a "no" or a "yes".
- **A change in `sections/` takes up to a minute** to be noticed.
- `minApp` does not apply to what the gate hands out: its catalog does not say which version each file needs.
- The session and who asks are never logged. There are no secret keys here, on purpose: Firestore is read with the
  session of whoever asks. If you ever need one, it goes with `wrangler secret`, never in `wrangler.toml`.
