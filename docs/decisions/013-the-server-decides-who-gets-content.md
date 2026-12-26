# 013 · The server decides who gets private content

**Status:** in force.

## Context

A section could be hidden or reserved for some people (`sections/`, `viewerLists`), but only in the app: its files were on
Hosting, where anyone with the address downloads them. Hiding is not protecting.

## Decision

- What is only for some people leaves Hosting and is handed out by a gate (`backend/cloudflare`): a Worker that checks
  the app's session and reads Firestore **with that session**, so the same rules apply and it keeps no administrator key.
- The same documents that hide a section in the app close it in the gate. `openTo: ["everyone"]` opens to all what is
  closed by default. What nobody has decided is handed to nobody.
- The app finds out where the gate is from the Hosting manifest (`gate`) and keeps asking `HostedContent` for everything.
  What a person stops getting is removed from their phone; if it could not be checked, it stays.
- It is optional: without `gate` in the manifest nothing changes.

## Why

- Firebase Hosting does not know who asks, and Cloud Storage's rules cannot tell the app what someone may download, nor
  serve audio in pieces to a player that cannot send headers.
- R2 does not charge for downloads, which is what audio and video spend.
- The address in the manifest lets it move without a new version of the app.

## What it costs

- One more provider, with its account, for whoever turns it on.
- A change takes up to a minute to be noticed: the gate remembers what it read so as not to ask Firestore for every file.
- Older versions of the app do not know the gate: the minimum version goes up before moving content.
