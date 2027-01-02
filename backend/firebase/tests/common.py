"""What the rules tests share: calling the emulator (Auth 9099, Firestore 8080, project `demo-keel`), creating
accounts the way the app leaves them, and asserting what is allowed and what is forbidden. Dependency-free: standard library only.

The `owner` token is the emulator's owner: it does not go through the rules. It is used to prepare what in production the
server or the console puts in place (an admin, a code, a notice), never for what is being tested.
"""
import base64, datetime, json, sys, time, urllib.error, urllib.parse, urllib.request

PROJECT = "demo-keel"
AUTH = "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1"
BASE = f"http://127.0.0.1:8080/v1/projects/{PROJECT}/databases/(default)/documents"
NAME = f"projects/{PROJECT}/databases/(default)/documents/"
OWNER = "owner"
PASSWORD = "123456"

# No proxy: the emulator is on this machine.
_opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def call(method, url, body=None, token=None):
    """(status, body) of a call; an HTTP error does not raise: it returns its status."""
    req = urllib.request.Request(url, method=method, data=json.dumps(body).encode() if body is not None else None)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with _opener.open(req) as r:
            return r.status, json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        raw = e.read() or b"{}"
        try:
            return e.code, json.loads(raw)
        except ValueError:
            return e.code, {"raw": raw.decode(errors="replace")}


# ---------- Firestore values ----------

def s(v): return {"stringValue": v}
def i(v): return {"integerValue": str(v)}
def b(v): return {"booleanValue": v}
def m(**f): return {"mapValue": {"fields": f}}
def arr(*v): return {"arrayValue": {"values": list(v)}}
NULL = {"nullValue": None}


def later(days):
    """A date [days] days from now (negative: in the past)."""
    t = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=days)
    return {"timestampValue": t.strftime("%Y-%m-%dT%H:%M:%SZ")}


def stamp(*fields):
    """`updateTransforms` that set the server time in [fields]."""
    return [{"fieldPath": f, "setToServerValue": "REQUEST_TIME"} for f in fields]


def increment(field, by):
    return {"fieldPath": field, "increment": i(by)}


# ---------- Writes, as the app sends them ----------

def write(path, fields, stamps=(), exists=None, mask=None, transforms=()):
    """A `:commit` write: replaces [path] with [fields] (or only [mask]); [exists] is the condition."""
    w = {"update": {"name": NAME + path, "fields": fields}}
    if mask is not None:
        w["updateMask"] = {"fieldPaths": list(mask)}
    if exists is not None:
        w["currentDocument"] = {"exists": exists}
    t = stamp(*stamps) + list(transforms)
    if t:
        w["updateTransforms"] = t
    return w


def delete(path):
    return {"delete": NAME + path}


def commit(token, *writes):
    return call("POST", BASE + ":commit", {"writes": list(writes)}, token)[0]


def patch(token, path, fields, mask=None):
    """A PATCH with `updateMask` (that is how the app changes the profile): what is in the mask and not in the body is deleted."""
    q = "&".join("updateMask.fieldPaths=" + k for k in (mask if mask is not None else fields))
    return call("PATCH", f"{BASE}/{path}?{q}", {"fields": fields}, token)[0]


def read(token, path):
    return call("GET", f"{BASE}/{path}", token=token)[0]


def fields(token, path):
    """The fields of [path] ({} if it does not exist or cannot be read)."""
    return call("GET", f"{BASE}/{path}", token=token)[1].get("fields", {})


def remove(token, path):
    return call("DELETE", f"{BASE}/{path}", token=token)[0]


def query(token, collection, where=None, parent="", all_descendants=False, order=None, select=None):
    """(status, documents) of a `runQuery` over [collection]; [where] = (field, operator, value), or a
    list of them that must all hold."""
    q = {"from": [{"collectionId": collection, **({"allDescendants": True} if all_descendants else {})}]}
    if where:
        filters = [{"fieldFilter": {"field": {"fieldPath": field}, "op": op, "value": value}} for field, op, value in (where if isinstance(where, list) else [where])]
        q["where"] = filters[0] if len(filters) == 1 else {"compositeFilter": {"op": "AND", "filters": filters}}
    if order:
        q["orderBy"] = [{"field": {"fieldPath": order}, "direction": "DESCENDING"}]
    if select:
        q["select"] = {"fields": [{"fieldPath": f} for f in select]}
    status, rows = call("POST", BASE + (("/" + parent) if parent else "") + ":runQuery", {"structuredQuery": q}, token)
    docs = [r["document"] for r in rows if isinstance(r, dict) and "document" in r] if isinstance(rows, list) else []
    return status, docs


def seed(path, fields):
    """With owner permissions (without going through the rules): what the server, the console or a previous test puts in place."""
    status = call("PATCH", f"{BASE}/{path}", {"fields": fields}, OWNER)[0]
    assert status == 200, f"could not prepare {path}: {status}"


# ---------- Accounts ----------

def account(email, verified=True, beta=True, profile=True, name="Ana"):
    """A new account: (uid, token). By default, like someone who already got into the app: with a confirmed email
    (marked with owner permissions and signed in again so the token says so), with access (`betaTesters/{uid}`)
    and with their profile. Each thing is turned off to test someone who has not got there yet."""
    status, r = call("POST", AUTH + "/accounts:signUp?key=fake", {"email": email, "password": PASSWORD, "returnSecureToken": True})
    assert status == 200, f"could not create {email}: {r}"
    uid, token = r["localId"], r["idToken"]
    if verified:
        token = verify(uid, email)
    if beta:
        seed(f"betaTesters/{uid}", {"uid": s(uid)})
    if profile:
        status = commit(token, write(f"users/{uid}", {"name": s(name), "email": s(email)}, stamps=["createdAt"], exists=False))
        assert status == 200, f"could not create the profile of {email}: {status}"
    return uid, token


def verify(uid, email):
    """Confirms the email of [uid] and returns a new token that already says so."""
    call("POST", AUTH + f"/projects/{PROJECT}/accounts:update", {"localId": uid, "emailVerified": True}, OWNER)
    status, r = call("POST", AUTH + "/accounts:signInWithPassword?key=fake", {"email": email, "password": PASSWORD, "returnSecureToken": True})
    assert status == 200, f"could not sign in again with {email}: {r}"
    return r["idToken"]


def make_admin(uid):
    """Whoever operates the app: `admins/{uid}`, as created by hand in the console."""
    seed(f"admins/{uid}", {"uid": s(uid)})


def provider_token(uid, email, provider, verified=None):
    """An unsigned token (the emulator accepts them) like those of "Continue with Apple" or Google: the provider in
    `firebase.sign_in_provider` and, with Apple's hidden email, sometimes without `email_verified`."""
    now = int(time.time())
    claims = {"iss": "https://securetoken.google.com/" + PROJECT, "aud": PROJECT, "sub": uid, "user_id": uid,
              "iat": now, "exp": now + 3600, "auth_time": now, "email": email,
              "firebase": {"sign_in_provider": provider, "identities": {}}}
    if verified is not None:
        claims["email_verified"] = verified
    part = lambda d: base64.urlsafe_b64encode(json.dumps(d).encode()).decode().rstrip("=")
    return part({"alg": "none", "typ": "JWT"}) + "." + part(claims) + "."


# ---------- Asserting ----------

_passed, _failed = 0, []
OK, DENIED, MISSING, CONFLICT = 200, 403, 404, 409


def check(what, got, expected=OK):
    """Asserts that [got] is [expected] (an HTTP status or any value)."""
    global _passed
    if got == expected:
        _passed += 1
    else:
        _failed.append(what)
        print(f"  FAILED  {what}: got {got!r}, expected {expected!r}")


def allowed(what, status): check("allowed: " + what, status, OK)
def denied(what, status): check("denied: " + what, status, DENIED)


def done(title):
    """The summary; exits with code 1 if anything failed."""
    total = _passed + len(_failed)
    if _failed:
        print(f"{title}: {len(_failed)} of {total} failed")
        sys.exit(1)
    print(f"{title}: {total} tests, all passed")
