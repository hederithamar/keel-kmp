// The gate end to end, with sessions really signed (with a test key) and a fake R2 and Firestore.
//   node --test backend/cloudflare/test/*.test.js
import assert from "node:assert/strict";
import { before, test } from "node:test";
import { createGate } from "../src/gate.js";

const PROJECT = "keel-app";
const NOW = Date.parse("2026-12-25T18:00:00Z");
const GUIDE = "/content/guide~team/data/guide.json";
const RSA = { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" };
let google, other;

before(async () => {
  [google, other] = await Promise.all([1, 2].map(() => crypto.subtle.generateKey(RSA, true, ["sign", "verify"])));
});

const b64 = (v) => Buffer.from(typeof v === "string" ? v : JSON.stringify(v)).toString("base64url");

async function token(uid = "ana", { claims = {}, header = {}, key = google.privateKey } = {}) {
  const s = NOW / 1000;
  const head = b64({ alg: "RS256", kid: "k1", typ: "JWT", ...header });
  const body = b64({ aud: PROJECT, iss: `https://securetoken.google.com/${PROJECT}`, sub: uid, iat: s - 10, auth_time: s - 10, exp: s + 3600, ...claims });
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(`${head}.${body}`));
  return `${head}.${body}.${Buffer.from(signature).toString("base64url")}`;
}

const list = (...ids) => ({ arrayValue: { values: ids.map((stringValue) => ({ stringValue })) } });

/** A fake R2: what the gate uses, in the same shape. */
function bucket(files) {
  const object = (key) => files[key] === undefined ? null : {
    size: files[key].length, httpEtag: `"${key.length}-${files[key].length}"`,
    writeHttpMetadata: (h) => { h.set("content-type", "application/json"); h.set("cache-control", "public, max-age=999"); },
    json: async () => JSON.parse(files[key]),
  };
  return {
    head: async (key) => object(key),
    get: async (key, { onlyIf, range } = {}) => {
      const file = object(key);
      if (!file) return null;
      if (onlyIf?.get("if-none-match") === file.httpEtag) return file;
      const m = /^bytes=(\d*)-(\d*)$/.exec(range?.get("range") ?? "");
      if (!m) return { ...file, body: files[key], range: { offset: 0, length: file.size } };
      if (m[1] === "") return { ...file, body: files[key].slice(-Number(m[2])), range: { suffix: Number(m[2]) } };
      const offset = Number(m[1]);
      if (offset >= file.size) throw new Error("get: The requested range is not satisfiable (10039)");
      const end = m[2] === "" ? file.size - 1 : Math.min(Number(m[2]), file.size - 1);
      return { ...file, body: files[key].slice(offset, end + 1), range: { offset, length: end - offset + 1 } };
    },
  };
}

async function world({ sections = {}, viewers = {}, defaults = {}, within = {}, files = {}, down = null } = {}) {
  const jwk = { ...(await crypto.subtle.exportKey("jwk", google.publicKey)), kid: "k1" };
  const w = { time: NOW, calls: [], down, sections, viewers };
  const fetch = async (url, init) => {
    w.calls.push({ url, auth: init?.headers?.authorization });
    if (w.down && url.includes(w.down)) throw new Error("offline");
    if (url.includes("googleapis.com/service_accounts")) return Response.json({ keys: [jwk] }, { headers: { "cache-control": "public, max-age=20000" } });
    assert.ok(init.headers.authorization.startsWith("Bearer "), "it reads with the session of the person");
    const [kind, id] = url.split("/documents/")[1].split("?")[0].split("/");
    if (kind === "viewerLists") return init.headers.authorization === `Bearer ${w.admin}` ? Response.json({}) : new Response("{}", { status: 403 });
    if (kind === "viewers") return w.viewers[id] ? Response.json({ fields: w.viewers[id] }) : new Response("{}", { status: 404 });
    const docs = w.sections;
    if (docs === "denied") return new Response("{}", { status: 403 });
    // Two per page, so the gate has to ask for the next ones.
    const all = Object.entries(docs), from = Number(new URL(url).searchParams.get("pageToken") ?? 0);
    return Response.json({
      documents: all.slice(from, from + 2).map(([name, fields]) => ({ name: `projects/p/databases/(default)/documents/${kind}/${name}`, fields })),
      ...(from + 2 < all.length ? { nextPageToken: String(from + 2) } : {}),
    });
  };
  const index = Object.fromEntries(Object.entries({ "guide~team": "hidden", ...defaults }).map(([k, d]) => [k, { default: d, within: within[k], files: { "data/guide.json": `h-${k}` } }]));
  const stored = { "index.json": JSON.stringify(index), "content/guide~team/data/guide.json": '{"pages":[1]}', ...files };
  const gate = createGate({ FIREBASE_PROJECT: PROJECT, CONTENT: bucket(stored) }, { fetch, now: () => w.time });
  w.get = (path, auth, headers = {}, method = "GET") =>
    gate(new Request("https://c.test" + path, { method, headers: { ...(auth ? { authorization: `Bearer ${auth}` } : {}), ...headers } }));
  w.status = async (...a) => (await w.get(...a)).status;
  return w;
}

const forTeam = { "guide~team": { hidden: { booleanValue: true }, openTo: list("team") } };

test("private: whoever is on the list downloads it and nobody else", async () => {
  const w = await world({ sections: forTeam, viewers: { ana: { lists: list("team") }, beto: { lists: list("teachers") } } });
  const ok = await w.get(GUIDE, await token("ana"));
  assert.equal(ok.status, 200);
  assert.equal(await ok.text(), '{"pages":[1]}');
  assert.equal(await w.status(GUIDE, await token("beto")), 403, "on another list");
  assert.equal(await w.status(GUIDE, await token("caro")), 403, "on none");
  assert.equal(await w.status(GUIDE), 401, "no account");
});

test("private wins even if it is public by default", async () => {
  const w = await world({ sections: forTeam, defaults: { "guide~team": "public" } });
  assert.equal(await w.status(GUIDE, await token("caro")), 403);
});

test("public: anyone with an account, and nobody without one", async () => {
  const w = await world({ defaults: { "guide~team": "public" } });
  assert.equal(await w.status(GUIDE, await token()), 200);
  assert.equal(await w.status(GUIDE), 401);
});

test("not marked, hidden by default, hidden or locked: nobody", async () => {
  for (const options of [
    {}, { defaults: { "guide~team": "hidden" } },
    ...[true, false].map((booleanValue) => ({ defaults: { "guide~team": "public" }, sections: { "guide~team": { hidden: { booleanValue } } } })),
  ]) assert.equal(await (await world(options)).status(GUIDE, await token()), 403, JSON.stringify(options));
});

test("what is turned off with a date goes back to its default when it ends", async () => {
  const until = (iso) => ({ sections: { "guide~team": { hidden: { booleanValue: true }, until: { timestampValue: iso } } }, defaults: { "guide~team": "public" } });
  assert.equal(await (await world(until("2026-12-26T00:00:00Z"))).status(GUIDE, await token()), 403);
  assert.equal(await (await world(until("2026-12-25T00:00:00Z"))).status(GUIDE, await token()), 200);
});

test("sessions that are not valid", async () => {
  const w = await world({ defaults: { "guide~team": "public" } });
  const s = NOW / 1000;
  const good = await token();
  const [h, , sig] = good.split(".");
  const changed = b64({ ...JSON.parse(Buffer.from(good.split(".")[1], "base64url")), sub: "other" });
  const bad = {
    expired: await token("ana", { claims: { exp: s - 1 } }),
    "another project": await token("ana", { claims: { aud: "other" } }),
    "another issuer": await token("ana", { claims: { iss: "https://securetoken.google.com/other" } }),
    "from the future": await token("ana", { claims: { iat: s + 600 } }),
    "no uid": await token(""),
    "uid with a path": await token("../sections/x"),
    "signed with another key": await token("ana", { key: other.privateKey }),
    "unsigned (alg none)": `${b64({ alg: "none", kid: "k1" })}.${good.split(".")[1]}.`,
    "alg HS256": await token("ana", { header: { alg: "HS256" } }),
    "unknown key": await token("ana", { header: { kid: "k9" } }),
    "with its content changed": `${h}.${changed}.${sig}`,
    garbage: "a.b.c",
  };
  for (const [name, t] of Object.entries(bad)) assert.equal(await w.status(GUIDE, t), 401, name);
  assert.equal(await w.status(GUIDE, good), 200);
});

test("if it could not be checked, it neither hands it out nor says they may not", async () => {
  const setup = { sections: forTeam, viewers: { ana: { lists: list("team") } } };
  for (const down of ["service_accounts", "/sections", "/viewers/"]) {
    assert.equal(await (await world({ ...setup, down })).status(GUIDE, await token()), 503, down);
  }
  assert.equal(await (await world({ sections: "denied", defaults: { "guide~team": "public" } })).status(GUIDE, await token()), 503);
});

test("taking someone off the list is noticed within a minute", async () => {
  const w = await world({ sections: forTeam, viewers: { ana: { lists: list("team") } } });
  const t = await token();
  assert.equal(await w.status(GUIDE, t), 200);
  delete w.viewers.ana;
  w.time += 61_000;
  assert.equal(await w.status(GUIDE, t), 403);
});

test("it does not ask again for every file", async () => {
  const w = await world({ sections: forTeam, viewers: { ana: { lists: list("team") } } });
  for (let n = 0; n < 5; n++) await w.get(GUIDE, await token());
  assert.equal(w.calls.length, 3, "keys, sections and the person: once each");
});

test("paths that are not a content file", async () => {
  const w = await world({ defaults: { "guide~team": "public" }, files: { "secret.json": "{}" } });
  const t = await token();
  for (const path of ["/", "/index.json", "/content/index.json", "/catalog/", "/catalog/x", "/content/guide~team/", "/content/guide~team/a//b",
    "/content/guide~team/%2e%2e/secret.json", "/content/guide~team/../../secret.json", "/content/guide~team/..%2f..%2fsecret.json"]) {
    assert.equal(await w.status(path, t), 404, path);
  }
  assert.equal(await w.status("/content/guide~team/missing.json", t), 404);
  assert.equal(await w.status("/content/other/missing.json", t), 403, "what they may not see does not say whether it exists");
  assert.equal(await w.status(GUIDE, t, {}, "POST"), 405);
});

test("audio in pieces and files that did not change", async () => {
  const w = await world({ defaults: { "guide~team": "public" } });
  const t = await token();
  const part = async (range) => { const r = await w.get(GUIDE, t, { range }); return [r.status, r.headers.get("content-range"), await r.text()]; };
  assert.deepEqual(await part("bytes=0-3"), [206, "bytes 0-3/13", '{"pa']);
  assert.deepEqual(await part("bytes=9-"), [206, "bytes 9-12/13", '[1]}']);
  assert.deepEqual(await part("bytes=-2"), [206, "bytes 11-12/13", "]}"]);
  assert.equal((await part("bytes=99-"))[0], 416);
  const etag = (await w.get(GUIDE, t)).headers.get("etag");
  assert.equal(await w.status(GUIDE, t, { "if-none-match": etag }), 304);
  const head = await w.get(GUIDE, t, {}, "HEAD");
  assert.deepEqual([head.status, head.headers.get("content-length")], [200, "13"]);
});

test("nobody stores the response on the way", async () => {
  const w = await world({ defaults: { "guide~team": "public" } });
  assert.equal((await w.get(GUIDE, await token())).headers.get("cache-control"), "private, no-cache");
  assert.equal((await w.get(GUIDE)).headers.get("cache-control"), "private, no-store");
});

test("sections are read whole even if they come in pages", async () => {
  const other = { hidden: { booleanValue: false } };
  const w = await world({ sections: { a: other, b: other, c: other, "guide~team": { hidden: { booleanValue: true } } }, defaults: { "guide~team": "public" } });
  assert.equal(await w.status(GUIDE, await token()), 403);
});

test("the catalog brings what each person may see and does not name the rest", async () => {
  const w = await world({ sections: forTeam, viewers: { ana: { lists: list("team") } }, defaults: { "course~cooking": "public", "course~other": "hidden" } });
  const of = async (who) => (await (await w.get("/catalog", await token(who))).json()).content;
  assert.deepEqual(await of("ana"), { "guide~team": { "data/guide.json": "h-guide~team" }, "course~cooking": { "data/guide.json": "h-course~cooking" } });
  assert.deepEqual(Object.keys(await of("caro")), ["course~cooking"]);
  assert.equal(await w.status("/catalog"), 401);
  const etag = (await w.get("/catalog", await token())).headers.get("etag");
  assert.equal(await w.status("/catalog", await token(), { "if-none-match": `W/${etag}` }), 304);
  assert.equal(await w.status("/catalog", await token("caro"), { "if-none-match": etag }), 200, "another person has another one");
  assert.equal(await (await world({ down: "/sections" })).status("/catalog", await token()), 503, "without checking it does not say it is empty");
});

test("opened to everyone: anyone with an account downloads it, even if by default it is hidden or undecided", async () => {
  const everyone = { "guide~team": { hidden: { booleanValue: true }, openTo: list("everyone") } };
  for (const factory of ["hidden", undefined]) {
    const w = await world({ sections: everyone, defaults: { "guide~team": factory } });
    assert.equal(await w.status(GUIDE, await token("caro")), 200);
    assert.equal(await w.status(GUIDE), 401, "no account");
  }
});

test("undecided: nobody gets it", async () => {
  const w = await world({ defaults: { "guide~team": undefined } });
  assert.equal(await w.status(GUIDE, await token()), 403);
  assert.deepEqual((await (await w.get("/catalog", await token())).json()).content, {});
});

test("whoever operates the app sees the defaults; the others do not", async () => {
  const w = await world({ defaults: { "course~garden": undefined, "course~cooking": "public" } });
  w.admin = await token("ana");
  assert.deepEqual((await (await w.get("/contents", w.admin)).json()).content, {
    "guide~team": { default: "hidden" }, "course~garden": { default: null }, "course~cooking": { default: "public" },
  });
  assert.equal(await w.status("/contents", await token("caro")), 403);
  assert.equal(await w.status("/contents"), 401);
  w.down = "/viewerLists";
  assert.equal(await w.status("/contents", w.admin), 503, "without checking it does not say there is nothing");
});

test("what is inside another section closes with it", async () => {
  const defaults = { "course~garden": "public", services: "public", location: "hidden" };
  const within = { "course~garden": ["course"], services: ["location"] };
  const keys = async (options, who = "ana") => Object.keys((await (await (await world({ defaults, within, ...options })).get("/catalog", await token(who))).json()).content).sort();
  assert.deepEqual(await keys({}), ["course~garden"], "'course' has no files and nobody closed it; 'location' is hidden by default");
  assert.deepEqual(await keys({ sections: { course: { hidden: { booleanValue: true } } } }), [], "every course closed");
  const open = { sections: { location: { hidden: { booleanValue: true }, openTo: list("team") } }, viewers: { ana: { lists: list("team") } } };
  assert.deepEqual(await keys(open), ["course~garden", "location", "services"]);
  assert.deepEqual(await keys(open, "caro"), ["course~garden"]);
});

test("a piece of a list has ~ in its name", async () => {
  const path = "pieces/catalog/guide~team.json";
  const index = { "guide~team": { default: "public", files: { [path]: "h" } } };
  const w = await world({ files: { "index.json": JSON.stringify(index), [`content/guide~team/${path}`]: "{}" } });
  assert.equal(await w.status(`/content/guide~team/${path}`, await token()), 200);
});

test("a file that no longer belongs to the key is not handed out even if it is still stored", async () => {
  const w = await world({ defaults: { "guide~team": "public" }, files: { "content/guide~team/data/old.json": "{}" } });
  assert.equal(await w.status("/content/guide~team/data/old.json", await token()), 404);
});

test("the iPhone's player sends the session in a cookie", async () => {
  const w = await world({ defaults: { "guide~team": "public" } });
  assert.equal(await w.status(GUIDE, null, { cookie: `other=1; session=${await token()}` }), 200);
  assert.equal(await w.status(GUIDE, null, { cookie: "session=fake" }), 401);
  assert.equal(await w.status(GUIDE, null, { cookie: `mysession=${await token()}` }), 401);
});
