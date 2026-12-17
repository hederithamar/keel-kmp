# Security

## Reporting a security problem

Don't open a public issue. Use **Security › Report a vulnerability** in the GitHub repository (the report reaches
the maintainers privately). Say what you found, how to reproduce it and what someone could do with it.

What matters most in this base: the Firestore rules (`backend/firebase/rules`), the Cloud Functions, how roles are
granted and revoked, and what the app stores on the phone.

## What never goes in the repository

- `local.properties`, `google-services.json`, `GoogleService-Info.plist`, signing keys and any token. They are in
  `.gitignore`; the example is `local.properties.example`.
- Data about real people: tests and the demo account use made-up data.

## If you start from Keel

This file comes to your project with the base: change it to say who gets notified in your project.
