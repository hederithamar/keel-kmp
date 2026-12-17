# 005 · In payments, the server decides access and the provider is a plug

**Status:** in force.

## Context

Charging subscriptions and credits on the App Store and Google Play requires validating receipts, handling renewal and
refund notices, and not trusting what the phone says. Also, not every project will want the same provider.

## Decision

- `extras/purchases` defines what the screens see (`Purchases`) and a plug (`Checkout`) that is the only thing a
  provider implements. The first one is RevenueCat (`extras/revenuecat`).
- **The server decides.** The app never writes `purchases/{uid}`. On a provider notice, the server doesn't store what
  the notice says: it asks the provider again and stores that. Credits are granted once per purchase id.
- Plans are declared in `config/plans.toml`; the app's catalog and the server's come from there.

## Why

- A tampered phone can't grant itself access: the rules only allow reading.
- A false or repeated notice does no harm: what counts is what the provider answers, and each purchase credits once.
- Switching providers means writing another `Checkout` and another server function; the screens don't change.
- RevenueCat first because it covers both stores and is free up to USD 2,500 a month of revenue (then, 1%).

## What it costs

- A server (published functions) is needed even for a single plan.
- When an account is deleted, the record of which purchases already granted credits is kept, so they aren't given
  back; this has to be declared in the privacy notice.
