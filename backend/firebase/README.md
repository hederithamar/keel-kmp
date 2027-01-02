# The server (Firebase)

What the app needs from the other side: the Firestore **rules** (who can read and write what), the **Cloud
Functions** (the notifications that go out on their own) and **Hosting** (the files the app downloads). The app runs
without any of this using the fake backend; this is for when a project connects its Firebase
(`keel.firebase.projectId` in `local.properties`).

| Folder or file | What it is |
| --- | --- |
| `rules/*.rules` | The rules, in parts. They are joined in name order |
| `firestore.rules` | The assembled rules (`python3 -I tools/rules.py`). **Do not edit by hand** |
| `firestore.indexes.json` | The indexes the app's queries need |
| `functions/` | Cloud Functions in Python: `main.py` (the triggers) and `role_notices.py` (what they decide, dependency-free and tested) |
| `tests/` | Rules tests against the emulator |
| `public/` | What Hosting publishes (screens, configuration, directory). Anyone can download it: what is only for some people goes in the [content gate](../cloudflare/README.md) |

## The rules, in parts

Firestore wants a single file; here it is written in parts so that **project rules do not clash with the base's**
when pulling its improvements:

| File | Whose | What it holds |
| --- | --- | --- |
| `00-common.rules` | base | Session, access, confirmed email, whoever operates the app |
| `10-account.rules` | base | Profile, saved items, activity, reactions, phones, codes and access |
| `20-moderation.rules` | base | Reports, trash and retired content |
| `30-roles.rules` | base | Organizations, branches, groups, roles and requests |
| `31-catalog.rules` | **generated** from `config/roles.toml` | Which roles exist, who grants them and what they allow |
| `40-purchases.rules` | base | What each person bought (`purchases/{uid}`): only the server writes it. `hasPlan('pro')` for what is paid |
| `50-settings.rules` | base | `config/flags`: the feature flags the server turns on or off for everyone. Anyone reads it; whoever operates the app writes it |
| `60-sections.rules` | base | Sections turned off from Firestore (`sections`), lists of people who do see them (`viewerLists`) and which ones each person is on (`viewers/{uid}`). Whoever operates the app writes them |
| `90-project.rules` | **yours** | Whether the app is open, and the rules for your collections |
| `91-project-notices.rules` | **yours** | The notice switches your project adds to the base's in `preferences.notices` (`projectNoticeKeys()`) |

For a new project collection: add it in `90-project.rules` (or in another file of yours, e.g.
`50-appointments.rules`) and ask about permissions with `can('permission', place)`, never by role name:

```
match /branches/{bid}/appointments/{aid} {
  allow read: if hasAccess();
  allow write: if canAct() && can('appointments.manage', place('branches', bid));
}
```

Then: `python3 -I tools/rules.py` and the tests.

## Roles

The catalog lives in [`config/roles.toml`](../../config/roles.toml); from it come the app code
(`RoleCatalog.kt`, `Permissions.kt`), the rules (`31-catalog.rules`) and what the Cloud Functions use
(`functions/catalog.json`), with `python3 -I tools/roles.py`. **The rules are what decide**; the app only uses the
catalog to show or hide.

```
admins/{uid}                         whoever operates the app: created by hand in the console
organizations/{oid}                  { name }
branches/{bid}                       { name, organization?, … }
groups/{gid}                         { name, organization?, branch?, owner, createdAt }
{scope}/roles/{uid}_{kind}           a role; the scope is organizations/…, branches/… or groups/…
{scope}/roleRequests/{uid}_{kind}    whoever requests a role
invites/{code}                       single-use codes (for app access and for a role)
```

- **Inheritance.** A role applies in its scope and in what is inside it: the organization owner can act in its
  branches and groups; a branch's staff, in its groups.
- **How a role is granted**, according to the catalog:
  - with a **code** created by whoever can grant it (`granted_by`) and redeemed by the person;
  - **by themselves**, the roles that say `granted_by = ["self"]` (e.g. customer);
  - **by requesting it** from the app (`requestable = true`) so whoever grants it approves it. Only someone who chose
    that branch (or a branch of that organization) in their profile can request it. Approving it grants the role and
    closes the request in a single commit. Requesting again has a wait (`[requests]` in the catalog).
  - **by changing it**: for someone who already has a role in a place, whoever can grant the new one (`granted_by`) and
    remove the old one (`revoked_by`) changes it for another one **in that same place**, in a single commit that grants
    one and removes the other (`grantedVia: change`, `replaces`). It is the only way a role reaches someone without the
    person doing anything, and that is why it only works for someone who was already there; nobody changes their own.
    With the starter catalog: the owner makes a customer of their organization an owner.
- **Removing does not delete**: it marks `state: revoked` with who and when. Granting it again writes the same document.
- **Handover** (`handover = true`, today "owner"): the person can only leave theirs if the write names in `remains`
  another person who holds it validly in that same place; the rules read it and check it. This way an organization
  is never left without an owner. It does not apply to whoever operates the app (they always remove it) nor to
  deleting the account (which deletes the role unconditionally: that right comes first).
- **Whoever operates the app** can do everything. What the catalog puts in `admin_only` is not held by any role.
- The app reads a person's roles with a query over all `roles` by their `uid`
  (`FirestoreRolesRepository`) and caches them for 12 h; if the server rejects something, it reads them again.
- The "My roles" screen creates and redeems codes, and changes and removes roles with `FirestoreRoleGrants`. To know
  which places to offer, it queries `branches` by `organization` and `groups` by `organization` or `branch`.
- It lists the requests to answer place by place, by `kind` and `state`: the rules need the `kind` in the query to know who
  grants it, and reject whole a query they cannot prove. Whoever operates the app asks for all of them at once, by `state`;
  that one needs the index in `firestore.indexes.json` (`firebase deploy --only firestore`).

## Cloud Functions

- `role_changed`: notifies the person when their request is approved or a role is removed from them.
- `role_requested`: notifies whoever reviews a new request (the closest role of whoever grants it that has someone; if
  there is nobody, whoever operates the app) and whoever requested it when it is rejected. A given request sends at
  most one notice every 24 h.
- `account_deletion_requested`: deletes another person's account when whoever operates the app writes
  `accountDeletions/{uid}` (permission `account.delete`, admin only). It checks again who asked and deletes the same as
  when the person deletes their own account (profile with everything inside it, "Love" subtracting the count, roles,
  requests, reports, access) and then their sign-in account. The request stays as the record of who, when and why
  (`state: done` or `failed` with `error`), without the name. What decides it is in `account_deletion.py`.

The notices reach the phones in `users/{uid}/devices` and open `roles` in the app. What decides when and what is sent
is in `role_notices.py`, and what it says, in each language, in `config/texts/push.toml` (from which
`functions/texts.json` comes): each phone stores its language next to its token and gets the notice in it. `main.py`
only reads and sends. Project functions go in their own files, imported at the end of `main.py`.

## Payments

Only if the project sells something: while `config/plans.toml` is empty, none of this is published. How to turn it on,
step by step: [extras/revenuecat](../../extras/revenuecat/README.md).

| File | What it does |
| --- | --- |
| `functions/plans.json` | **Generated** from `config/plans.toml`: which store product gives which plan |
| `functions/purchases.py` | What it decides (dependency-free, tested): from what the provider says to what the person has |
| `functions/purchases_ledger.py` | Saves `purchases/{uid}` in a transaction, spends credits (`spend`) and deletes it when the person deletes their account (`purchases_account_deleted`). It knows nothing about providers |
| `functions/purchases_revenuecat.py` | `purchases_webhook` (the RevenueCat webhook) and `purchases_sync` (the app calls it on payment) |
| `rules/40-purchases.rules` | The app reads its own data and writes nothing; `hasPlan(plan)` for your rules |

The server never stores what the notification says: for each one it asks the provider how the person is right now.
Credits are granted once per purchase (`purchases/{uid}/credited/{purchase}`).

## Testing

```bash
python3 -I tools/roles.py --check && python3 -I tools/rules.py --check
```

```bash
python3 -I backend/firebase/functions/test_role_notices.py && python3 -I backend/firebase/functions/test_account_deletion.py
```

```bash
python3 -I backend/firebase/functions/test_purchases.py && python3 -I backend/firebase/functions/test_purchases_functions.py
```

```bash
backend/firebase/tests/run.sh
```

`run.sh` assembles the rules and runs each `tests/*_test.py` in a clean emulator (Auth and Firestore, project
`demo-keel`, no credentials). With names it runs only those: `tests/run.sh roles`. It needs the Firebase CLI
(`npm i -g firebase-tools`) and Java. A new test is a file `something_test.py` that uses `common.py`.

The full run ends with **the app itself against the rules**: `RoleGrantsEmulatorTest` (`foundation/data`, `jvmTest`)
uses the app's Firestore client, with no test doubles, to grant, redeem and remove roles in the emulator. If you change
the shape of a code or a role in the rules and not in the app (or the other way around), it fails there.

`tools/verify.sh` runs all of this together with the app's checks.

## Deploying

With the Firebase CLI and a signed-in session, from `backend/firebase`:

```bash
firebase deploy --only firestore --project <your-project>
```

Before the first time:

1. Create `admins/{your uid}` by hand in the console: nobody becomes admin from the app.
2. The functions need their environment: `python3 -m venv functions/venv && functions/venv/bin/pip install -r functions/requirements.txt`.
3. In Firestore, set a TTL policy on `pushLog.expiresAt` (it cleans up the notice log).

**It has not been tested against a real Firebase project**: the rules and the functions were tested in the emulator and
with unit tests; `main.py` (what really touches Firestore and FCM) has not been run deployed.
