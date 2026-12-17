# 010 · Someone's role is changed only where they already have another

**Status:** in force.

## Context

A role used to reach someone only if that person did something: redeemed a code, requested it or gave it to
themselves. That protects people (nobody ends up with a responsibility they didn't accept) and makes it unnecessary to
look anyone up by their email. But moving someone from one role to another meant revoking one, creating a code,
handing it over and waiting for them to redeem it; meanwhile they were left with none.

## Decision

Changing someone's role is the **only** way a role reaches someone without that person taking part, and it is valid
only like this:

1. The person **already has a current role in that same place**. Nothing is given to them in a place where they
   weren't.
2. The new one is **in the same place** (same scope): it doesn't go from an organization to a branch.
3. It is done by whoever can **grant the new one and revoke the previous one** according to the catalog
   (`granted_by`, `revoked_by`). There is no new permission.
4. It goes in **a single commit**: the new one granted and the previous one revoked. The rules don't accept one
   without the other, so the person is never left with none or with both.
5. **Nobody changes their own**: that is leaving it and redeeming a code.

The new role records how it arrived (`grantedVia: change`) and which one it replaced (`replaces`).

## Why

- It solves the real case (promoting or moving someone on the team) without opening the door to assigning roles to
  strangers.
- It doesn't change who can do what: it is the sum of two things that person could already do separately.
- There is a trace of who did it and which role it came from.

## What it costs

- The person finds out when their app reads their roles again (up to 12 h, or when the server rejects something for
  them): there is no notice. If the project needs one, it is a push notification from a server function.
- With the starter catalog there is almost nothing to change between (only "customer" → "owner" in an organization):
  it really helps when the project defines several roles in the same place.
- Whoever operates the app can change any of them through the rules, but the screen only offers what the catalog says.
