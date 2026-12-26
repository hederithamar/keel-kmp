// Who is asking: checks the Firebase session (a JWT signed by Google) without calling Firebase on every request.
// It checks what Firebase asks for: RS256 signature with the `kid` key, project, issuer, dates and uid.

const KEYS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const KEYS_TTL = 3600; // if the response does not say how long they last
const KEYS_RETRY = 60; // an unknown `kid` does not ask for the keys again before this
const SKEW = 60; // clocks slightly apart

/** It could not be checked (Google or Firestore do not answer): it is not a "no", it can be tried again. */
export class Unavailable extends Error {}

export class Sessions {
  constructor({ projectId, fetch, now }) {
    if (!projectId) throw new Error("FIREBASE_PROJECT is missing");
    Object.assign(this, { projectId, fetch, now, keys: new Map(), until: 0, askedAt: -Infinity });
  }

  /** The uid of whoever asks, or null if the session is not valid. */
  async uid(token) {
    const parts = (token ?? "").split(".");
    if (parts.length !== 3) return null;
    const header = decode(parts[0]);
    const claims = decode(parts[1]);
    const signature = bytes(parts[2]);
    if (!header || !claims || !signature || header.alg !== "RS256" || typeof header.kid !== "string") return null;
    if (!this.#valid(claims)) return null;
    const key = await this.#key(header.kid);
    if (!key) return null;
    const signed = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    return (await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, signature, signed)) ? claims.sub : null;
  }

  #valid(c) {
    const now = this.now() / 1000;
    return c.aud === this.projectId
      && c.iss === `https://securetoken.google.com/${this.projectId}`
      && typeof c.sub === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(c.sub)
      && typeof c.exp === "number" && c.exp > now
      && typeof c.iat === "number" && c.iat <= now + SKEW
      && typeof c.auth_time === "number" && c.auth_time <= now + SKEW;
  }

  async #key(kid) {
    const now = this.now() / 1000;
    const expired = now >= this.until;
    if (expired || (!this.keys.has(kid) && now - this.askedAt >= KEYS_RETRY)) await this.#load(now);
    return this.keys.get(kid) ?? null;
  }

  async #load(now) {
    let response;
    try {
      response = await this.fetch(KEYS_URL);
    } catch {
      throw new Unavailable("Google's keys");
    }
    if (!response.ok) throw new Unavailable("Google's keys");
    const { keys } = await response.json();
    const fresh = new Map();
    for (const jwk of keys) {
      fresh.set(jwk.kid, await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]));
    }
    const maxAge = /max-age=(\d+)/.exec(response.headers.get("cache-control") ?? "")?.[1];
    Object.assign(this, { keys: fresh, until: now + Number(maxAge ?? KEYS_TTL), askedAt: now });
  }
}

function bytes(part) {
  try {
    return Uint8Array.from(atob(part.replaceAll("-", "+").replaceAll("_", "/")), (c) => c.charCodeAt(0));
  } catch {
    return null;
  }
}

function decode(part) {
  try {
    const value = JSON.parse(new TextDecoder().decode(bytes(part)));
    return value && typeof value === "object" ? value : null;
  } catch {
    return null;
  }
}
