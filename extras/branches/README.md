# extras/branches

The person picks their branch. Optional: for an app whose organizations have branches ([how to turn modules on](../README.md)).

| Piece | What it is |
| --- | --- |
| "Your branch" step | In onboarding, after the privacy notice: search and pick. It can be skipped; it is changed in Profile › Your branch |
| `BranchDesign` | To draw the step your own way: you get the branches, the search and what failed, and draw them with your pieces ([how](../../docs/recipes.md#a-screen-of-your-own)) |
| `BranchDirectory` | The contract of `foundation/domain`, now with an implementation: any feature can ask for it and search the branches |

## Turning it on

1. In `project.properties`:

   ```properties
   extras=branches
   app.modules=:extras:branches
   ```

   Project setup does it for you: `tools/new_project.py … --extras branches`.
2. Create your branches in Firestore (today, in the Firebase console):

   | Document | Fields |
   | --- | --- |
   | `organizations/{id}` | `name` |
   | `branches/{id}` | `name`; optional: `organization` (its id), `place` (town or neighborhood) and `active` (`false` hides it) |

   An id has at most 40 characters: the profile rules do not take a longer one.

Without a server it shows two sample branches, the same as the demo roles.

With a branch chosen, Profile › My roles lets the person request a role there (the ones `config/roles.toml` marks as
`requestable`); without one, it offers to choose it.

## What to know

- **Who can read them.** The rules only let in whoever has access to the app (`hasAccess()`). While `accessIsOpen()` in
  `backend/firebase/rules/90-project.rules` says `false`, someone without an access code cannot read them and is not
  offered the step.
- **It does not get in the way.** With no branches the step does not show. If the directory does not arrive in 3 seconds,
  the person enters and is offered it the next time.
- **What it costs.** One read per branch and organization, kept on the phone for 12 hours; the search runs there. A new
  branch can take that long to show. For thousands of branches, publish the directory in Hosting instead and implement
  `BranchDirectory` and the step in your project.
- **If your project already has its own "branch" step** or `BranchDirectory`, do not turn this on: there would be two.
- Only the main branch is picked; the others a person also visits (`MyBranchRepository.otherBranches`) have no screen yet.

Tests: `./gradlew -Pkeel.extras=branches :extras:branches:jvmTest`.
