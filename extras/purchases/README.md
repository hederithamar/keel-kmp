# Payments and subscriptions (optional)

What an app needs to charge, **in its own words and without being tied to a provider**: the screens do not
change if tomorrow you change store, gateway or prices.

It is split in three so the provider is a plug:

```
config/plans.toml          what you sell (a single source for the app and the server)
        │
extras/purchases            plans, statuses, "does it have access?", real and fake purchases   ← this module
        │  Checkout (the store: identify, offer, charge)
extras/revenuecat           the provider: RevenueCat for the App Store and Google Play
        │
backend/firebase            the server confirms with the provider and stores `purchases/{uid}`
```

| Piece | What it is |
| --- | --- |
| `Plan`, `PlanEffect`, `KeelPlans` | Your plans, with your id ("pro", "credits-10"). `KeelPlans` comes from `config/plans.toml` |
| `SubscriptionStatus`, `Subscription` | Where a subscription stands. Only active and trialing give access; "cancels at the end" keeps what is already paid; `billingIssue` warns of a failed charge that still has a grace period |
| `PurchaseState.hasAccess(now, plan)` | The only question the screens ask |
| `Purchases` | The interface the screens use: observe the state, see products, buy, refresh, restore |
| `StorePurchases` | Real purchases: the store charges (`Checkout`) and the server confirms (`PurchaseServer`) |
| `Checkout` | **The only thing a new provider implements**: identify the person, offer products, charge, restore |
| `FirestorePurchaseServer` | Reads `purchases/{uid}` and calls the function that brings it up to date |
| `FakePurchases` | In memory, to build and test screens without charging: buy, fail, go through each status |

## Using it

1. Describe what you sell in `config/plans.toml` and run `python3 -I tools/plans.py`.
2. Turn on the optional modules and connect them to the app, in `project.properties`: `extras=purchases,revenuecat` and
   `app.modules=:extras:purchases, :extras:revenuecat` (project setup does this for you with `--extras purchases,revenuecat`).
3. In the feature that shows the plans: `implementation(projects.extras.purchases)`.
   With that, `Purchases` is already in the graph.
4. In your screen:

```kotlin
class PlansViewModel(private val purchases: Purchases) : ViewModel() {
    val state = purchases.state                       // what the person has
    init { viewModelScope.launch { purchases.refresh() } }

    suspend fun products() = purchases.products()     // with the store price, in their currency
    suspend fun buy(product: Product) = purchases.buy(product)
}

// Does it get in?
state.hasAccess(Clock.System.now(), "pro")
```

Without a configured server (demo mode) `Purchases` is `FakePurchases` with your plans: everything can be
walked through without charging. The part about the stores and the server is in
[extras/revenuecat](../revenuecat/README.md).

What `buy` returns:

| Result | What happened | What to show |
| --- | --- | --- |
| `Success` | Paid and the server confirmed it | The new thing is already in `state` |
| `Failure(Unknown(PurchaseCancelled))` | Closed the purchase | Nothing |
| `Failure(Unknown(PaidButUnconfirmed))` | Paid, but it could not be confirmed (offline) | "Your payment went through; you will see it in a moment". It is not charged again: `refresh()` brings it |
| `Failure(Unknown(PaymentPending))` | The store is waiting for a cash payment or a parent's permission | "Your purchase is on its way; it opens once the payment goes through". When it does, the provider notifies the server and `refresh()` brings it |
| `Failure(Unknown(StoreUnavailable))` | There is no store here, keys are missing or there is no session | Hide the purchase |

## The rules that are not broken

- **The server decides access.** What the store answers to the app grants nothing: after paying, the server is asked
  to confirm it, and only that reaches `state`. The server rules (`hasPlan('pro')` in
  `rules/40-purchases.rules`) are what allow or not reading what is paid; the app never writes to `purchases/{uid}`.
- **The server does not trust the provider's notification.** They arrive repeated and out of order: on each notification it asks
  again how the person is *now* and overwrites it. What is granted only once (credits) is recorded by its purchase
  id.
- **Never buy without a session.** The store knows the person by the same id as the server.
- **Credits are spent on the server** (`purchases_ledger.spend(uid, amount)`), in the same function that delivers
  what was bought. The app cannot subtract or add them.

## Connecting another provider

Implement `Checkout` in its own module (`extras/<provider>`, and add it to the detekt rule
`ProviderSdkOutsideItsModule`), contribute a `Purchases` as `RevenueCatBindings` does, and on the server
write a function that, on its notification, calls `purchases_ledger.save(uid, subscriptions, purchases)`. The
`purchases/{uid}` document, the app and the rules do not change.

For physical goods or services (a gateway such as Stripe or Mercado Pago) the charge does not go through the store: `Checkout`
would open its payment page and the rest is the same.

## What it does not bring

- **Screens** for plans or payment: they belong to each project.
- **One-time purchases that give access forever** ("remove ads"): today there are subscriptions and credits.
- **Returning credits** for a refunded purchase, receipts and taxes.

## When the account is deleted

When the person deletes their account (the app deletes their profile), the `purchases_account_deleted` function deletes
`purchases/{uid}`: their subscriptions and credits. **It keeps** `purchases/{uid}/credited/`, the record of which
purchases already gave credits (purchase id, plan and date): without it, whoever came back with the same account would receive
credits they already spent again. Declare it in your privacy notice as data kept to prevent abuse.

Two things that fall to your project:

- **Deleting the account does not cancel the subscription**: the store keeps charging it. Before deleting, tell the person to
  cancel it in the store (or do not let them delete while `cancelsAtPeriodEnd` is false).
- **RevenueCat keeps its history** under that id. If your privacy notice promises to delete it there too, call its
  deletion API from your server.
