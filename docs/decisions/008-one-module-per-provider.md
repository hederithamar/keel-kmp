# 008 · One module per external provider, with its version that does nothing

**Status:** in force.

## Context

Firebase, RevenueCat and whatever comes next (ads, maps, error reporting) bring SDKs that tend to spread through all
the code. Afterwards they can't be removed, tested without credentials or swapped for another.

## Decision

Each external provider comes in like this:

1. **An interface of its own** in `foundation/domain` (or in the optional module that uses it) that says what the app
   needs, in the app's words and not the provider's.
2. **A single module** that imports the SDK and implements it. Nobody else imports it: the detekt rule
   `ProviderSdkOutsideItsModule` (`config/detekt/detekt.yml`) enforces it, and each provider is noted there with its
   module.
3. **A version that does nothing** (or an in-memory fake) that is used when the credential is missing: the app runs
   without `local.properties`, and tests don't touch the network.
4. **Its keys** go in `local.properties` (with the `keel.dev.` prefix for the test environment), never in the repo.

## Why

- Removing or switching a provider means touching one module.
- A freshly created project runs complete without signing up for anything.
- Tests are fast and don't depend on a service.

## What it costs

- The interface of its own doesn't expose everything the SDK can do: whatever is needed gets added to the interface
  first.
