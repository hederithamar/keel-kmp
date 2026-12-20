# RevenueCat (optional)

Charge on the App Store and Google Play with [RevenueCat](https://www.revenuecat.com), which wraps both stores. It is the
provider of [extras/purchases](../purchases/README.md): it brings the store (`RevenueCatCheckout`), puts `Purchases` in
the graph and uses the server functions that already come in `backend/firebase/functions/purchases_*.py`.

It is only used for **digital** goods consumed inside the app; the stores require charging for that through their system.

## Getting it running

Items marked with 👤 can only be done by a person, with their accounts.

1. 👤 **In the stores**: register your products (subscriptions and purchases) in App Store Connect and Google Play
   Console. Note each one's id.
2. 👤 **In RevenueCat**: create the project, add each store's app and its products. There is no need to configure
   "entitlements" or "offerings": what each product gives is stated in `config/plans.toml`.
3. **Your plans**: write them in `config/plans.toml` with those ids and run `python3 -I tools/plans.py`.
4. **The public keys** (RevenueCat › API keys, one per store), in `local.properties`:

   ```properties
   keel.revenuecat.androidKey=goog_...
   keel.revenuecat.iosKey=appl_...
   ```

   With a test environment, the same ones with `keel.dev.` (like the Firebase ones).
   RevenueCat's **Test Store** key (`test_...`) works only in a debug build: in a store build its SDK closes the app on
   purpose, so there purchases are simply unavailable.
5. **Turn it on**, in `project.properties`: `extras=purchases,revenuecat` and
   `app.modules=:extras:purchases, :extras:revenuecat` (project setup does this for you with `--extras purchases,revenuecat`). In the
   feature for your plans: `implementation(projects.extras.purchases)`.
6. 👤 **The server secrets** (once per Firebase project):

   ```bash
   firebase functions:secrets:set REVENUECAT_API_KEY
   ```

   ```bash
   firebase functions:secrets:set REVENUECAT_WEBHOOK_AUTH
   ```

   The first is RevenueCat's **secret** key (API keys › Secret API key). The second is a long text you
   make up; it is the notification's password.
7. 👤 **Deploy the functions** (`firebase deploy --only functions,firestore:rules`) and copy the address of
   `purchases_webhook`.
8. 👤 **The notification**: in RevenueCat › Integrations › Webhooks, paste that address and, in "Authorization header value",
   the same text from step 6.

While `config/plans.toml` is empty, the payment functions are not deployed and ask for no secrets.

## How a purchase travels

1. The screen calls `purchases.buy(product)`. `RevenueCatCheckout` opens the store's payment sheet.
2. On paying, the app calls the `purchases_sync` function with its session.
3. The function asks RevenueCat, with the secret key, what that person has **now**, and stores it in
   `purchases/{uid}`.
4. The app reads that document: that is what reaches `state`.
5. After that, each renewal, cancellation or refund arrives through `purchases_webhook`, which does the same as step 3.

What the SDK says on the phone (`CustomerInfo`) is not used to grant access: a modified app could lie.

## How RevenueCat's status is read

| In RevenueCat | In the app | Gives access? |
| --- | --- | --- |
| Current | `Active` | Yes |
| Current, `period_type` = `trial` | `Trialing` | Yes |
| Current, with `unsubscribe_detected_at` | `Active` + `cancelsAtPeriodEnd` | Yes, until it expires |
| Failed charge within the store's grace period | `Active` + `billingIssue` | Yes, until the grace period ends |
| Failed charge, no grace left | `PastDue` | No |
| Expired with `auto_resume_date` | `Paused` | No |
| With `refunded_at` | `Canceled` | No, even if it has not expired |
| Expired | `Canceled` | No |

Test (sandbox) purchases count the same as real ones: that is how those testing through TestFlight and whoever
reviews the app in the store buy.

## On each platform

- **Android and iOS**: the real store. On iOS nothing needs to be added to Xcode: the native SDK comes inside the
  library.
- **Desktop** (and any platform without its store key): you see what the person already has, but cannot
  buy (`products()` comes back empty).

## What is tested and what is not

Tested without anyone's accounts: the translation of plans and statuses, that nothing gives access without the server, the rules in the
emulator (`tests/purchases_test.py`), and the functions end to end with a fake RevenueCat
(`functions/test_purchases_functions.py`): repeated and out-of-order notifications, without a secret and with the provider down. The
module compiles and links with the real SDK on Android and iOS.

**Not tested**: a real charge, not even in sandbox. That needs your store and RevenueCat accounts. The first
time, follow the steps above in your test project and make a sandbox purchase in each store before publishing.
Nor have the functions deployed on Firebase been run.

Cost: RevenueCat is free while you earn less than 2,500 USD a month; above that it charges 1% (check its pricing page
before deciding, it may change).
