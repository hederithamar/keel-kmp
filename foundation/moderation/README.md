# Report and hide (`:foundation:moderation`)

What people with a role publish (in the base, notices; in your project, whatever you add) can be reported, and each
person can stop seeing what someone publishes. Here are the "⋯" menu with its sheet, the reports in Firestore (also
for whoever handles them), the trash and what is retired for everyone. The stores require this of any app with
content from its users.

| Piece | What it does |
|---|---|
| `ui/ContentMenu` | The bar's "⋯" menu (`trailing` of `KeelTopBar`): first the screen's own actions (`MenuAction`), then "Report" and "Hide what this person publishes" and, at the end, the destructive ones. Your own content isn't reported |
| `presentation/ContentMenuViewModel` | The state of the sheet and of the confirmation; when reporting, it also hides it for that person |
| `ReportTarget` | What is reported: kind (`kind`), Firestore path, title, how it is signed and who published it |
| `ReportReason`, `ContentReport`, `ReportedItem`, `groupReports` | The reason, a report as an admin reads it and the pending ones grouped by content (the one waiting longest first; `late()` after 24 hours) |
| `ReportsRemote` | Sends the report (`reports/{uid}_{path}`, one per person and content); for an admin, it reads the pending ones and the content, removes it (it goes to the trash) or dismisses the report |
| `TrashRemote` | The trash (`trash/{path with ~}`): removing something means sending its exact copy there in the same commit that deletes it; the admin lists, restores or deletes forever |
| `RetiredContentRemote` | What is retired for everyone (`retired/`): implements `RetiredContent` from `foundation:domain` and keeps it in memory for 10 minutes |

Outside this module: `HiddenContent` (`foundation:domain`) is what each person hid for themselves, stored on the phone per
account (`LocalHiddenContent` in `foundation:data`); the screen to undo it is in Profile › Hidden content
(`feature/profile`).

## For new content that people publish

1. Choose its `kind` (free text: "post", "event"…; the base only names `ContentKind.NOTICE`) and build its
   `ReportTarget` with the document's path and the `authorUid` of whoever published it.
2. Put `ContentMenu(target, onHide = …, tag = …)` on its screen. `onHide` is called when it should no longer be seen
   (they reported it or hid its author): close the screen.
3. In its repository, filter with `hidden.hides(path, createdBy)` (`Hidden`, from `foundation:model`) and, if it can be
   retired for everyone, ask `RetiredContent.isRetired(kind, id)`.
4. On your server, the Firestore rules that enforce what is below. Keel doesn't ship them yet.

## What the server must enforce

- Anyone with a session creates their report; only an admin reads and resolves them.
- The report's id is `{uid}_{path with _}`: one per person and content. Reporting twice counts as sent.
- The report's `authorUid` is whoever really published it.
- Removing something published requires, in the same commit, its exact copy in `trash/`.

## Gotchas

- **Without `authorUid` it can be reported, but there is nobody to hide:** the menu doesn't offer "Hide what this
  person publishes".
- **`ReportsRemote.content` reads the common fields** (`title`, `text`, `place`, the signature in `publisher.name` or
  `authorName`, and `action`): what your type stores under other names doesn't show up when handling the report.
- **`TrashRemote.kindOf` takes the kind from the path:** `notices/…` is a notice; for everything else, its collection's
  name.
- **If someone changed the document between reading it and removing it**, the commit fails (the copy is no longer
  the same) and `remove` tries once more with the new one.
- **Offline or without a session, `RetiredContentRemote` retires nothing** (everything is shown) and doesn't store
  that answer: the next question reads again. After retiring or restoring something, call `forget()`.

## Dependencies

- `:foundation:data` (`FirestoreRest`), `:foundation:domain` (`HiddenContent`, `RetiredContent`, session, profile and analytics),
  `:foundation:model`, `:foundation:common` and `:foundation:designsystem` (`KeelSheet`, `KeelDialog`, `KeelTextField`).
- Depended on by: `apps/shell` (which exposes it as `api`).

## Tests

`./gradlew :foundation:moderation:jvmTest` runs `ReportsTest` and `ReportsSavingTest` (the id per person and content, the
pending ones grouped, removing sends to the trash and closes all the reports together, dismissing, restoring and
deleting forever) and `RetiredContentTest`.
