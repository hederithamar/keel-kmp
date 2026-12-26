// The content gate, with the session in `Authorization: Bearer …` (or in the `session` cookie):
//   GET /catalog               what this person may download: { content: { key: { file: hash } } }
//   GET /contents              everything it hands out and its default (only for whoever operates the app)
//   GET /content/{key}/{file}  a file
//   200/206/304  they may see it      401  no session, or expired (the app renews it and asks again)
//   403          they may not see it  404  they may, but that file does not exist
//   503          it could not be checked: the app treats it as offline and does not remove what it saved
// Nothing is handed out without checking, and nothing is stored on the way (`private, no-cache`).

import { Access, Forbidden } from "./access.js";
import { Sessions, Unavailable } from "./session.js";

const PATH = /^\/content\/([A-Za-z0-9][A-Za-z0-9~_-]{0,79})\/([A-Za-z0-9][A-Za-z0-9~._/-]{0,299})$/;

export function createGate(env, { fetch = (...a) => globalThis.fetch(...a), now = Date.now } = {}) {
  const projectId = env.FIREBASE_PROJECT;
  const sessions = new Sessions({ projectId, fetch, now });
  const index = async () => {
    const file = await env.CONTENT.get("index.json");
    return file ? file.json() : {};
  };
  const access = new Access({ projectId, fetch, now, index });

  return async function handle(request) {
    if (request.method !== "GET" && request.method !== "HEAD") return answer(405, { allow: "GET, HEAD" });
    const { pathname } = new URL(request.url);
    const match = PATH.exec(pathname);
    const file = match && !match[2].split("/").some((part) => part === "" || part === "." || part === "..");
    if (!file && pathname !== "/catalog" && pathname !== "/contents") return answer(404);
    const token = sessionOf(request.headers);
    try {
      const uid = token ? await sessions.uid(token) : null;
      if (!uid) return answer(401);
      if (pathname === "/contents") return await catalog(await access.contents(token), request);
      if (!file) return await catalog(await access.catalog(uid, token), request);
      const [, slug, path] = match;
      if (!(await access.allows(slug, uid, token))) return answer(403);
      if (!(await access.has(slug, path))) return answer(404);
      return await deliver(env.CONTENT, `content/${slug}/${path}`, request);
    } catch (e) {
      if (e instanceof Forbidden) return answer(403);
      // Neither the token nor who asks ends up in the log.
      console.error(e instanceof Unavailable ? `no answer: ${e.message}` : `error: ${e?.name}`);
      return answer(503);
    }
  };
}

/** The session: in `Authorization` or, for the iPhone's player, which can only send cookies, in the `session` cookie. */
function sessionOf(headers) {
  return /^Bearer (\S+)$/.exec(headers.get("authorization") ?? "")?.[1] ?? /(?:^|;\s*)session=([\w.-]+)/.exec(headers.get("cookie") ?? "")?.[1];
}

async function catalog(content, request) {
  const body = JSON.stringify({ content });
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(body));
  const etag = `"${[...new Uint8Array(digest, 0, 8)].map((b) => b.toString(16).padStart(2, "0")).join("")}"`;
  // Cloudflare may compress the response and leave the hash as "weak" (W/).
  if (request.headers.get("if-none-match")?.replace(/^W\//, "") === etag) return answer(304, { etag });
  const headers = base();
  headers.set("content-type", "application/json; charset=utf-8");
  headers.set("etag", etag);
  return new Response(request.method === "HEAD" ? null : body, { headers });
}

async function deliver(bucket, key, request) {
  const { headers } = request;
  if (request.method === "HEAD") {
    const head = await bucket.head(key);
    return head ? new Response(null, { headers: described(head, head.size) }) : answer(404);
  }
  let file;
  try {
    file = await bucket.get(key, { onlyIf: headers, ...(headers.has("range") ? { range: headers } : {}) });
  } catch (e) {
    // R2 throws if the piece asked for is outside the file.
    if (headers.has("range") && (await bucket.head(key))) return answer(416);
    throw e;
  }
  if (!file) return answer(404);
  if (!file.body) return new Response(null, { status: 304, headers: described(file) });
  if (headers.has("range") && file.range) {
    const { start, length } = piece(file.range, file.size);
    const partial = described(file, length);
    partial.set("content-range", `bytes ${start}-${start + length - 1}/${file.size}`);
    return new Response(file.body, { status: 206, headers: partial });
  }
  return new Response(file.body, { headers: described(file, file.size) });
}

/** R2 gives the piece as from where and how much, or as the last N. */
function piece(range, size) {
  if ("suffix" in range && range.suffix !== undefined) {
    const length = Math.min(range.suffix, size);
    return { start: size - length, length };
  }
  const start = range.offset ?? 0;
  return { start, length: range.length ?? size - start };
}

function described(file, length) {
  const headers = base();
  file.writeHttpMetadata(headers);
  headers.set("etag", file.httpEtag);
  headers.set("accept-ranges", "bytes");
  if (length !== undefined) headers.set("content-length", String(length));
  // After what the file brings: a value uploaded wrong must not allow storing it on the way.
  headers.set("cache-control", "private, no-cache");
  return headers;
}

const base = () => new Headers({ "cache-control": "private, no-store", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer" });

function answer(status, extra = {}) {
  const headers = base();
  for (const [name, value] of Object.entries(extra)) headers.set(name, value);
  return new Response(null, { status, headers });
}
