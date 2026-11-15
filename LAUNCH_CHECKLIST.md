# UnLag — Launch & Production Rollback Checklist

**Release Version:** `1.0.0-beta.1` (`versionCode = 2`)  
**Android Package:** `com.aistudio.fpsfixer.qnzvk`  
**Owner Contact:** `daveshthakur97@gmail.com`  
**Staging / Shared URL:** `https://ais-pre-iklxczfwpnyvnucmikxzqh-983517743711.asia-southeast1.run.app`

---

## 1. Secrets & Environment Variables (Before Building Release)

- [ ] **Verify `.env` / AI Studio Secrets:** Ensure `GEMINI_API_KEY` is NEVER committed to git and stays commented out inside `.env.example` so it is never compiled into the Android APK.
- [ ] **Cloud Run Proxy Secrets (Server-Side Only):** Set these environment variables on your Cloud Run `proxy/` service (never in Android source code):
  - `GEMINI_API_KEY` = your Google AI Gemini API key
  - `ENABLE_AI_EXPLAINER` = `true` (flip to `false` instantly as a server-side kill switch without shipping a new APK)
  - `DAILY_GEMINI_LIMIT` = `5` (per-session daily cap)
  - `DAILY_IP_LIMIT` = `25` (per-IP daily cap)
- [ ] **Android Build Flags (Non-Secret):** Pass the production proxy endpoint and guard defaults when building the signed release bundle:
  ```bash
  gradle :app:bundleRelease \
    -PLAG_PROXY_URL="https://<your-cloud-run-service>/api/diagnose" \
    -PENABLE_AI_EXPLAINER=true \
    -PDAILY_GEMINI_LIMIT=5
  ```
- [ ] **Upload Keystore Env Vars (CI / Local Release Only):** Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` outside version control (`my-upload-key.jks` must never be committed). Do not alter `debug.keystore`.

---

## 2. Domain, HTTPS & Static SEO Hosting (`/public/`)

- [ ] **Custom Domain DNS:** Point your custom domain (`A` / `AAAA` / `CNAME`) to Firebase Hosting, Cloud Run domain mapping, or Nginx reverse proxy.
- [ ] **Canonical URL Swap:** If deploying on a custom domain other than `ais-pre-iklxczfwpnyvnucmikxzqh-983517743711.asia-southeast1.run.app`, update the canonical, `og:url`, `og:image`, `twitter:image`, JSON-LD URLs, `robots.txt`, and `sitemap.xml` inside `/public/` to your custom HTTPS domain.
- [ ] **Enforce HTTPS + HSTS:** Verify SSL certificate provisioning finishes and HTTP cleanly 301-redirects to HTTPS.
- [ ] **Apply Security Headers:** Deploy `/security/firebase-hosting-headers.json` or `/security/nginx-security-headers.conf`, replacing `REPLACE_WITH_YOUR_PROXY_HOST` with your Cloud Run proxy hostname. Verify `img-src` allows Steam CDN cover images if rendering Steam artwork on web pages (`https://cdn.akamai.steamstatic.com`, `https://shared.fastly.steamstatic.com`).
- [ ] **Verify 404 & Crawlers:** Confirm `/robots.txt`, `/sitemap.xml`, `/favicon.ico`, and an unknown route (`/does-not-exist` serving `/404.html`) respond with expected status codes and headers.

---

## 3. Billing Alerts, API Key Restrictions & Cost Guards

- [ ] **GCP Billing Budgets & Alerts:** In Google Cloud Console -> Billing -> Budgets & Alerts, create monthly alerts at **50%, 80%, and 100%** email-routed to `daveshthakur97@gmail.com` on your proxy + Gemini project.
- [ ] **Gemini API Key Restrictions:** In Google Cloud Console -> APIs & Services -> Credentials:
  - Restrict the server-side `GEMINI_API_KEY` API scope strictly to **Generative Language API** (`generativelanguage.googleapis.com`).
  - If restricted by network/IP or caller identity, ensure only your Cloud Run egress / service account can invoke it. Never embed this key in Android `.apk` or client HTTP payloads.
- [ ] **Firebase App Check Enforcement:** In Firebase Console -> App Check, register your Play App Signing SHA-256 certificate and enforce Play Integrity for production release builds.
- [ ] **Kill Switch Drill:** Confirm you can flip `ENABLE_AI_EXPLAINER=false` on Cloud Run (or via Settings Dev-Only toggle) and verify Lag Detective displays the disabled notice + **Show Offline Rule Tips (No AI)** button cleanly with zero Gemini API calls.

---

## 4. Final Pre-Launch Smoke Tests

- [ ] **Cold Boot & Rig Calibration:** Fresh install opens Launch intro -> Rig Calibration -> saves GPU/VRAM/CPU/Target FPS -> checks `My Data` inventory shows `PC saved: 1`.
- [ ] **Analytics Counter & Export Audit (Zero Cookies / Zero PII):** Verify in `Settings -> My Data` that `pc_saved`, `game_opened`, `loadout_copied`, `share_clicked`, `helped_yes`, `helped_no` increment as expected, appear inside `Export as JSON`, contain zero personal info, and reset cleanly on `Delete Everything`.
- [ ] **Version & Changelog Check:** Open `Settings & Tools` -> confirm `v1.0.0-beta.1 (Build 2)` is visible and opens the **What's New in UnLag** Changelog sheet (also reachable by tapping the top-bar `BETA` badge). Test both **English** and **Hinglish**.
- [ ] **Daily Limit Exhaustion Test:** Run or simulate `DAILY_GEMINI_LIMIT` exhaustion inside **Lag Detective** -> verify clear limit-reached card (`0 / 5` remaining) and working **Show Offline Rule Tips (No AI)** fallback.
- [ ] **Store Links & Compliance:** Tap Steam & PlayStation links on multiple games -> verify external browser/app launches safely (`ACTION_VIEW`) without WebViews. Run **Dev Only -> Data Check** audit to confirm 0 missing required metadata fields.
- [ ] **Accessibility & Theme Sweep:** Check Light and Dark themes across phone (360dp/390dp) and tablet (768dp+) viewports, plus unit & Robolectric tests (`gradle :app:testDebugUnitTest`).

---

## 5. Emergency Rollback Procedure

### A. Emergency Stop AI Spend (< 30 Seconds, No App Update Needed)
1. In Google Cloud Run (or CLI), set `ENABLE_AI_EXPLAINER=false` on the `proxy/` service:
   ```bash
   gcloud run services update unlag-proxy \
     --region asia-southeast1 \
     --update-env-vars ENABLE_AI_EXPLAINER=false
   ```
2. Existing installs immediately fall back to offline rule-based tips (`LagDiagnosticEngine.generateOfflineTips`) without calling Gemini.

### B. Roll Back Cloud Run Proxy Revision
```bash
gcloud run revisions list --service unlag-proxy --region asia-southeast1
gcloud run services update-traffic unlag-proxy \
  --region asia-southeast1 \
  --to-revisions=<PREVIOUS_HEALTHY_REVISION>=100
```

### C. Roll Back Android Release
- **Google Play Console:** Halt staged rollout immediately (`Release -> Production -> Halt rollout`), then publish a hotfix build with incremented `versionCode` (e.g., `versionCode = 3`, `versionName = "1.0.1-beta.1"`) reverting the faulty change (Play Store does not allow downgrading `versionCode`).
- **Git / Source:** Revert the release commit cleanly and re-run `gradle :app:testDebugUnitTest` + `compile_applet` before tagging the hotfix.
