# Orbisly Mobile CRM (React Native + Expo)

Cross-platform mobile client for **Orbisly AI Social Commerce CRM** designed for iOS and Android.

## Mobile-first implementation update — 2026-11-04

The active entry is now `expo-router/entry`, with routes under `src/app/`. `App.tsx` and the older navigator/screens are retained as legacy work and are not the active app entry.

- First use asks for English or Sinhala; Settings can change it later. Preference is stored on the device. New onboarding, business chat, memory review, orders/tracking, product/stock editing, conversations, and settings screens support both languages.
- Owners land on My business. Gemini asks follow-up questions and learns the business and reply style from anonymized examples. Owners select which proposed memories to save; published memories can be archived. Chat and memories persist on the server.
- The business home now explains four tasks: Tell us about your business, Saved business information, Connect WhatsApp & Messenger, and Customers & reviews. The learning conversation opens on its own screen with a compact bottom message bar and scrolling history. Customer reviews can be recorded by owners/admins against delivered orders and are labeled as recorded by the team; automatic channel review collection remains pending.
- Adjacent order sections: Confirmed, Handover to delivery company, Delivered, Not delivered, Payment review, Drafts, and All. Date filters use the selected section's event date, with native calendar controls and quick Today/Last 7 days choices.
- Open an order to enter courier and tracking number, record an explicit customer delivery response, or approve a reviewed payment as owner/admin. Monetary values use the backend's minor-unit amounts.
- Products can be created/edited with availability and base-stock adjustments. Variant stock editing remains pending. An uncertain adjustment result requires reloading the stock before another attempt; full server-side adjustment idempotency remains pending.
- Customer chat generates Gemini drafts only when requested. Background message refresh does not repeatedly call Gemini or generate duplicate replies. Live auto-reply orchestration belongs on the server and is pending channel integration.
- WhatsApp/Messenger setup explains three simple stages without asking owners for developer keys. Live Meta onboarding and message delivery are not available yet; screens state that clearly.

Gemini configuration belongs in the backend's ignored `.env`, never in this app. `EXPO_PUBLIC_API_BASE_URL` may contain the public server address only. Development defaults use Android emulator `10.0.2.2:8080`; web uses its origin's `/api/v1` path. Distributed builds will receive their server address during release configuration, rather than requiring business owners to enter one.

Native auth tokens use SecureStore. The web preview keeps the auth token in memory, while the non-secret language preference persists. Android/iOS installation, real-device keyboard/calendar checks, signing, and store release remain separate verification steps.

Checks: `npx tsc --noEmit`, `npx expo lint`, and `npx expo export --platform all`. See [implementation scope](../docs/business-setup-implementation.md) for remaining provider/automation work. The historical feature descriptions below predate this update; live channels and automatic sends are not enabled.

## Features

- **Secure Session Management**: Token storage using `expo-secure-store` (Hardware Keystore/Keychain).
- **Conversations Inbox**: Filter WhatsApp & Facebook Messenger customer threads.
- **Chat with Multilingual AI Suggestions**:
  - Live message thread.
  - **AI Suggested Reply box** (Sinhala, Tamil, English) with **"Approve & Send"** or **"Edit"** human-in-the-loop review.
- **Product Catalog**: Live prices in LKR, SKU, categories, and real-time inventory stock indicators.
- **Orders & Payment Review**: View orders, total amounts, and directly confirm `PAYMENT_REVIEW` orders from the mobile app.
- **Configurable Server Endpoint**: Easily switch between `http://10.0.2.2:8080/api/v1` (Android Emulator), `http://localhost:8080/api/v1` (iOS Simulator), or your local Wi-Fi IP `http://192.168.x.x:8080/api/v1` (Physical phone via Expo Go).

## Quick Start

### 1. Ensure Backend is Running
In the root directory `D:\Development\CRM`:
```powershell
docker compose up -d postgres
& 'C:\mvn\bin\mvn.cmd' spring-boot:run
```

### 2. Run the Mobile App
```powershell
cd D:\Development\CRM\mobile
npx expo start
```

### 3. Open on Your Phone
- Install **Expo Go** from Google Play Store (Android) or App Store (iOS).
- Scan the QR code displayed in your terminal.
- On the Login screen, click **"Configure Server Endpoint"** and enter your computer's local Wi-Fi IP address (e.g. `http://192.168.1.100:8080/api/v1`).
- Log in with your registered tenant credentials!
