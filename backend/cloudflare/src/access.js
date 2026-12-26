// Who may download something. What whoever operates the app wrote in `sections/` rules and, if there is nothing, the
// default (`index.json`, uploaded with the content). What nobody decided is not handed out.
// It reads Firestore with the session of whoever asks: its rules apply and no administrator key is kept here.

import { Unavailable } from "./session.js";

/** Firestore does not allow it to whoever asks. */
export class Forbidden extends Error {}

const TTL = 60_000; // how long a change in Firestore takes to be noticed
const MAX_SAVED = 5000;

export const PUBLIC = "public";

// In `openTo`, instead of a list: opened to all although it is hidden by default (foundation:data, `SetLock.EVERYONE`).
export const EVERYONE = "everyone";

export class Access {
  constructor({ projectId, fetch, now, index }) {
    Object.assign(this, { fetch, now, load: index, saved: new Map() });
    this.base = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents`;
  }

  /** What is published: `{ key: { default, title, within, files: { file: hash } } }`. */
  index() {
    return this.#remember("index", this.load);
  }

  /** May [uid] download [slug] (the key with `~`)? It and everything that contains it have to be open. */
  async allows(slug, uid, token) {
    const index = await this.index();
    if (!Object.hasOwn(index, slug)) return false;
    for (const key of [slug, ...(index[slug].within ?? [])]) {
      if (!(await this.#open(key, index, uid, token))) return false;
    }
    return true;
  }

  /** Is [key], on its own, open to [uid]? */
  async #open(key, index, uid, token) {
    const section = (await this.#sections(token)).get(key);
    // A key without files of its own ("guides") only closes if Firestore says so.
    if (!section || this.#expired(section)) return !Object.hasOwn(index, key) || index[key].default === PUBLIC;
    const openTo = strings(section.openTo);
    // Locked or hidden, without lists: nobody gets it.
    if (openTo.length === 0) return false;
    if (openTo.includes(EVERYONE)) return true;
    const viewer = await this.#remember(`v/${uid}`, () => this.#document(`viewers/${uid}`, token));
    return strings(viewer?.lists).some((list) => openTo.includes(list));
  }

  /** Is [path] a file of [slug] today? One that moved to another key is not handed out with the permission of the old one. */
  async has(slug, path) {
    return Object.hasOwn((await this.index())[slug]?.files ?? {}, path);
  }

  /** What [uid] may download, with its files. What they may not see is not named. */
  async catalog(uid, token) {
    const content = {};
    for (const [slug, { files }] of Object.entries(await this.index())) {
      if (await this.allows(slug, uid, token)) content[slug] = files;
    }
    return content;
  }

  /**
   * Everything the gate hands out and its default (`default` null: nobody has decided it), for the project's screen that manages
   * it. Only for whoever operates the app: the rules let them read the lists of people.
   */
  async contents(token) {
    await this.#read("viewerLists?pageSize=1", token, { asks: true });
    const entries = Object.entries(await this.index());
    return Object.fromEntries(entries.map(([slug, { default: factory = null, title }]) => [slug, { default: factory, title }]));
  }

  /** The same for everyone: it is read whole and once a minute, not per person. */
  #sections(token) {
    return this.#remember("sections", async () => new Map(await this.#collection("sections", token)));
  }

  #expired(section) {
    const until = Date.parse(section.until?.timestampValue ?? "");
    return !Number.isNaN(until) && until <= this.now();
  }

  async #remember(key, load) {
    const hit = this.saved.get(key);
    if (hit && this.now() - hit.at < TTL) return hit.value;
    const value = await load();
    if (this.saved.size >= MAX_SAVED) this.saved.clear();
    this.saved.set(key, { at: this.now(), value });
    return value;
  }

  async #collection(name, token) {
    const found = [];
    let page = "";
    do {
      const body = await this.#read(`${name}?pageSize=300${page && `&pageToken=${encodeURIComponent(page)}`}`, token);
      for (const doc of body?.documents ?? []) found.push([doc.name.split("/").at(-1), doc.fields ?? {}]);
      page = body?.nextPageToken ?? "";
    } while (page);
    return found;
  }

  /** The fields of the document; null if it does not exist. */
  async #document(path, token) {
    const doc = await this.#read(path, token);
    return doc && (doc.fields ?? {});
  }

  /** Only a "does not exist" counts as empty. Any other answer means it could not be checked, never a permission. */
  async #read(path, token, { asks = false } = {}) {
    let response;
    try {
      response = await this.fetch(`${this.base}/${path}`, { headers: { authorization: `Bearer ${token}` } });
    } catch {
      throw new Unavailable("Firestore");
    }
    if (response.status === 404) return null;
    if (asks && response.status === 403) throw new Forbidden();
    if (!response.ok) throw new Unavailable("Firestore");
    return response.json();
  }
}

const strings = (field) => (field?.arrayValue?.values ?? []).map((v) => v.stringValue).filter((v) => typeof v === "string");
