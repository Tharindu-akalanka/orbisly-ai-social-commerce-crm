# Owner browser and mobile-preview checks

## Business clarity and reviews (no Gemini requests)

`npm run test:clarity` checks the mobile preview at 358×677: descriptive business tasks, full-screen conversation, compact composer and reduced keyboard space, saved information, the three-step channel walkthrough, customer contacts, review recording, tenant isolation, role restrictions, and Sinhala. Learning responses are browser fixtures; the backend review and order operations are real.

Run against a disposable local database with `RUN_LOCAL_E2E=1`. Start the backend and serve an Expo web export with `/api/v1` proxied to it. Defaults are backend `http://127.0.0.1:8086` and preview `http://127.0.0.1:8088`; override `E2E_BASE_URL` and `E2E_MOBILE_URL` as needed. Install this folder's dev dependency first. This check creates fake accounts/orders and does not send customer messages. Screenshots and results go to ignored `target/`.

## Live Gemini checks

These opt-in checks create fake `.test` accounts, products and orders and make small **real Gemini requests**. Run only against a disposable, locally controlled test database. They never read or embed a Gemini key; the backend must already have its server key configured. The tests do not connect WhatsApp/Messenger or send customer messages.

1. Run the backend with Gemini enabled against a disposable PostgreSQL database (default test URL `http://127.0.0.1:8086`).
2. Install this folder's dev dependency with `npm install` and provide Chrome at the Windows path in the scripts, or adapt that executable path for your test machine.
3. Set `RUN_LIVE_GEMINI_TESTS=1`, then run `npm run test:web`.
4. For `npm run test:mobile`, export the Expo app for web and serve it with `/api/v1` proxied to that same backend (default preview `http://127.0.0.1:8087`).

Override `E2E_BASE_URL` and `E2E_MOBILE_URL` for your local test setup. Screenshots and summary JSON files are written under the repository's ignored `target/` directory. The tests create their own fixtures rather than deleting or modifying existing accounts. Android/iOS physical-device checks remain separate.
