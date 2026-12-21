# ODDS 24 — Companion PWA

Hii ni **PWA (Progressive Web App)** inayojitegemea ndani ya folder la `pwa/`. **Haibadilishi wala kuathiri** app ya Android (`app/`), `build.gradle.kts`, wala `firestore.rules`.

## Vipengele vilivyomo
- **Email/Password Login & Register** (akaunti ileile na app ya Android).
- **Mikeka Feed** (chujio la Zote / Inapumua / Imetiki / Imechana, likes, kodi ya kunakili, kutuma mkeka mpya).
- **Magroup mtindo wa WhatsApp:**
  - Inafunguka moja kwa moja kwenye **Gumzo | Mikeka | Kura**.
  - **Bandika Mkeka / Tip Juu (Pin)** + gusa banner kuanza kujadili.
  - **`+` Attach:** tuma mkeka mpya, chagua mkeka uliopo, unda kura, au bandika tangazo/tip.
  - **Voice Notes** (`MediaRecorder`, hadi sekunde 20).
  - **Jibu (Reply quote)** na **Emoji Reactions** (🔥 👍 🎯 ✅ 😂 🙏).
  - **Kura za Haraka (Polls)** na **Kodi/Link ya Mwaliko**.
- **Ukumbi Mkuu** (gumzo la wazi).
- **Installable PWA** (`manifest.json`, `icon.svg`, `sw.js`).

## Jinsi ya kuiwasha mtandaoni (bila kuathiri Android)
Workflow ya **`.github/workflows/deploy-pwa.yml`** imeshajengwa tayari:

1. **Push kwenda GitHub** (tumia kitufe cha GitHub).
2. Kwenye GitHub repo → **Settings → Pages → Source:** chagua **GitHub Actions**.
3. Kwenye **Firebase Console** (`gen-lang-client-0139397408`) → **Project Settings → Your apps** → ongeza **Web app (`</>`)** upate `apiKey` na `appId`.
4. *(Inapendekezwa)* Kwenye GitHub repo → **Settings → Secrets and variables → Actions**, ongeza secrets mbili:
   - `FIREBASE_WEB_API_KEY`
   - `FIREBASE_WEB_APP_ID`
   *(Kisha nenda tab ya **Actions → Deploy ODDS 24 PWA → Run workflow**. Kama hutaweka secrets, PWA itakupa fomu ya kujaza ukifungua link kwa mara ya kwanza.)*
5. Kwenye Firebase Console → **Authentication → Settings → Authorized domains**, ongeza domain ya GitHub Pages (mf. `username.github.io`).

*Njia mbadala:* Unaweza pia kuweka `pwa/` kwenye **Netlify**, **Vercel**, au **Firebase Hosting** (`public: "pwa"`).

