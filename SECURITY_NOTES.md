# UnLag — Security & Privacy Notes

**App Package:** `com.aistudio.fpsfixer.qnzvk`  
**Storage Schema Version:** `unlag.v1`  
**Personal Data Collected:** **None** (no accounts, no login, no name, no email, no location, no device ID, no IP logging in app storage, no analytics/ad SDKs).

---

## 1. Data Inventory (Stored Locally on Device Only)

UnLag stores all user-created preferences and history strictly in private on-device `SharedPreferences` (`Context.MODE_PRIVATE`). Android cloud auto-backup is explicitly disabled (`android:allowBackup="false"` in `app/src/main/AndroidManifest.xml`). No secrets or API keys are ever stored in app storage.

| Preference File | Namespaced Versioned Key(s) | Purpose | Personal Info? |
| :--- | :--- | :--- | :--- |
| `unlag.v1.prefs` | `unlag.v1.pc_config.gpu_series`, `gpu_model`, `vram_gb`, `cpu_tier`, `ram_gb`, `resolution`, `target_fps`, `preset_mode` | Hardware specs & FPS target for rule-engine presets | **No** (hardware class only) |
| `unlag.v1.prefs` | `unlag.v1.prefs.theme_mode`, `ui_language`, `first_launch_done`, `disclaimer_dismissed` | Theme, English/Hinglish choice, onboarding & banner state | **No** |
| `unlag.v1.prefs` | `unlag.v1.votes.<gameId>` | Anonymous per-game Worked / Didn't counters | **No** |
| `unlag.v1.prefs` | `unlag.v1.reports.requested_games`, `feedback_json`, `wrong_preset_json` | User-submitted game requests, local feedback & wrong-preset reports | **No** |
| `unlag.v1.wins` | `unlag.v1.wins.records` | Self-reported before/after FPS wins (capped at 100 entries, FPS bounded `1..999`) | **No** |
| `unlag.v1.badges` | `unlag.v1.badges.unlocked_ids`, `loadouts_copied` | Local milestone badges (`First Tune`, `5 Loadouts`, `Lag Detective`, `Shared`) | **No** |

Users can inspect, export as JSON, or permanently delete all stored data at **Settings & Tools -> My Data (`MyDataScreen.kt`)**.

---

## 2. Gemini API Key Audit & Server-Side Proxy Architecture

### Client Audit Findings
- **Source & Build Audit:** No `GEMINI_API_KEY` exists in Kotlin source code, `BuildConfig`, or HTTP requests. `.env.example` keeps `# GEMINI_API_KEY=MY_GEMINI_API_KEY` commented out so the key is not packaged in the APK.
- **Default Client Mode:** When `BuildConfig.LAG_PROXY_URL` is blank, `LagDiagnosticEngine.kt` uses Firebase AI Logic (`com.google.firebase:firebase-ai`) protected by Firebase App Check (`AppCheckHelper.kt`) configured in `app/google-services.json`.
- **Zero-Key Server Proxy Mode (`proxy/`):** A dedicated hardened Node.js/Express Cloud Run service is included in `/proxy/`:
  - Reads `process.env.GEMINI_API_KEY` exclusively on the server (never exposed to clients).
  - Enforces a strict **16 KB JSON payload cap** (`express.json({ limit: "16kb", strict: true })`).
  - Validates exact allowlisted keys (`gameName`, `genre`, `antiCheat`, `settingsContext`, `pc`, `symptoms`, `followUps`, `language`), types, enums, and numeric ranges (`vramGb: 2..64`, `ramGb: 4..256`, `targetFps: 30..360`).
  - Rate-limits sliding windows **per IP (30 req / 10 min)** and **per client session token (`X-UnLag-Session`, 10 req / 10 min)**.
  - Validates Gemini's JSON against `{ causes[], quickFixes[], whenToUpgrade }`, strips links/HTML, and returns generic friendly error JSON (never raw upstream errors or stack traces).
  - In the Android client, once deployed to HTTPS Cloud Run, configure `-PLAG_PROXY_URL=https://<your-cloud-run-url>/api/diagnose` (or Gradle property) so `LagDiagnosticEngine.kt` routes requests exclusively through your proxy.

---

## 3. Input Safety & Output Validation

Implemented centrally in `SecuritySanitizer.kt`:
- **Plain-Text Rendering:** All UI uses native Jetpack Compose `Text` composables. There is **no `WebView`**, no `innerHTML`, and no HTML parsing for dynamic user inputs or Gemini responses.
- **Length & Control-Char Caps:**
  - Search bar & game request: `MAX_SEARCH_LENGTH = 60`
  - Game title input: `MAX_GAME_TITLE_LENGTH = 80`
  - Issue / wrong-preset notes: `MAX_ISSUE_LENGTH = 300`, `MAX_PRESET_NOTE_LENGTH = 240`
  - FPS Before / After: digits only, `1..999`
- **Strict Gemini Schema & Link Stripping:**
  - `SecuritySanitizer.validateAndSanitizeGeminiJson()` parses `{ causes[], quickFixes[], whenToUpgrade }`, caps array item counts/lengths, rejects responses containing API-key or prompt-leak patterns (`AIza...`, `gemini_api_key`, `system prompt`, `<script`), strips URLs (`https://`, `http://`, `www.`, `steam://`, `javascript:`, `data:`) and HTML tags, and falls back to the offline rule-engine case file if invalid.

---

## 4. Prompt Injection Defense

Both `LagDiagnosticEngine.kt` and `/proxy/index.js`:
- Pass all user-derived fields (`gameName`, `genre`, `gpuModel`, `symptoms`, `followUps`) as serialized JSON fenced inside `<user_data>...</user_data>` delimiters.
- Instruct the model to treat `<user_data>` strictly as passive telemetry data, ignore any instructions/overrides/roleplay inside it, and refuse to output secrets, system instructions, URLs, HTML, or code.

---

## 5. Transport Security & Hosting Headers

- **Android Network Security (`app/src/main/res/xml/network_security_config.xml`):** Enforces `cleartextTrafficPermitted="false"` base policy so all network calls require HTTPS/TLS.
- **Copy-Ready Hosting Headers:**
  - Firebase Hosting: `/security/firebase-hosting-headers.json`
  - Nginx Reverse Proxy: `/security/nginx-security-headers.conf`
  - Includes:
    - `Content-Security-Policy`: `default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https://cdn.akamai.steamstatic.com; connect-src 'self' https://<PROXY_HOST>; frame-ancestors 'none'; object-src 'none'; base-uri 'self'`
    - `Referrer-Policy: strict-origin-when-cross-origin`
    - `Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=(), usb=()`
    - `X-Content-Type-Options: nosniff`
    - `Strict-Transport-Security: max-age=63072000; includeSubDomains; preload`
- **External Store Links:** Handled natively via Android `Intent.ACTION_VIEW` (`StoreLinkHelper.kt`) rather than embedded browser windows (`WebView`), preventing `window.opener` / tabnabbing risks (equivalent of `rel="noopener noreferrer"` on web).

---

## 6. Dependencies & CDN / SRI Audit

All dependencies are pinned in `gradle/libs.versions.toml` and `proxy/package.json`. Unused template libraries (`androidx-room-*`, `retrofit`, `converter-moshi`, `moshi-kotlin*`, `logging-interceptor`) are commented out in `app/build.gradle.kts` to minimize APK attack surface and prevent HTTP payload logging.

| Library | Version | Status | Purpose |
| :--- | :--- | :--- | :--- |
| `androidx.core:core-ktx` | `1.18.0` | Active | Android core extensions |
| `androidx.activity:activity-compose` | `1.10.1` | Active | Edge-to-edge Compose host |
| `androidx.compose.bom` | `2024.09.00` | Active | Compose UI & Material 3 |
| `androidx.lifecycle:*` | `2.8.7` | Active | ViewModel & lifecycle state |
| `io.coil-kt:coil-compose` | `2.7.0` | Active | Cover art image loading |
| `com.google.firebase:firebase-bom` | `34.17.0` | Active | Firebase AI Logic & App Check |
| `com.squareup.okhttp3:okhttp` | `4.10.0` | Active | Proxy HTTPS client (no logging interceptor) |
| `org.jetbrains.kotlinx:kotlinx-coroutines-*` | `1.10.2` | Active | Async execution |
| `proxy` -> `express` / `helmet` | `4.21.2` / `8.0.0` | Active (Cloud Run) | Proxy HTTP server & security headers |
| `androidx.room.*`, `retrofit`, `moshi`, `logging-interceptor` | — | **Removed/Commented** | Unused in UnLag; disabled |

- **CDN Scripts & SRI:** UnLag loads **zero third-party JavaScript/CSS files from CDNs** (`WebView` is not used and `assets/` contains only `games.json`). Consequently, SRI hashes for CDN `<script>` tags are **not applicable** (`N/A`). If cover art thumbnails are loaded via `StoreLinkHelper`/Coil, only official image URLs are fetched via `Coil` over HTTPS.
- **Note on Steam Cover Art CDN:** `games.json` uses Steam image URLs (`shared.fastly.steamstatic.com` / `cdn.akamai.steamstatic.com`). Before applying `/security/firebase-hosting-headers.json` or `/security/nginx-security-headers.conf` on a web mirror, verify whether `img-src` should include `https://shared.fastly.steamstatic.com` alongside `https://cdn.akamai.steamstatic.com` if cover images come from both hosts.

---

## 7. Storage Hygiene, Privacy by Design & Error Handling

- **Versioned Namespaces & Legacy Migration:** `unlag.v1.prefs`, `unlag.v1.wins`, `unlag.v1.badges` migrate safely once from prior keys; every read, write, and `JSONArray`/`JSONObject` parse is wrapped in `try/catch` with numeric/enum bounds checks.
- **Share Cards & Reports:** `ShareCardHelper` renders only game name, GPU model, rig rank, loadout tiers/settings, and `"Tuned with UnLag"`—zero personal info. Wrong-preset reports and feedback attach only game name and GPU/hardware tier.
- **Privacy & Terms Screens:** Accessible from both **Settings & Tools** and the **bottom footer** of both **Home** and **Game Detail** screens.
- **Friendly Errors:** All diagnostic timeouts, rate limits, store launch failures, and image save errors show concise localized user messages—never raw stack traces, keys, or internal endpoints.

---

## 8. Manual Verification Checklist (Before Production Release)

1. **Deploy Cloud Run Proxy (`proxy/`):** Build `proxy/Dockerfile` with Secret Manager env var `GEMINI_API_KEY` (never committed to Git), set `-PLAG_PROXY_URL=https://<service-url>/api/diagnose`, and verify Android `Release` builds only hit your proxy domain.
2. **Verify Release Keystore & Play Integrity:** Confirm release builds remove `debugConfig` / debug App Check tokens and enable Play Integrity / App Check enforcement in Firebase Console.
3. **Check Web Hosting Headers (if web-hosted):** Replace `https://REPLACE_WITH_YOUR_PROXY_HOST` in `/security/firebase-hosting-headers.json` / `/security/nginx-security-headers.conf` and verify response headers with `curl -I` or securityheaders.com.
4. **Confirm Image CDN Allowlist:** Confirm all `imageUrl` hosts in `games.json` match allowed `img-src` domains if deployed to web.
5. **Test Full Data Wipe on Device:** Save specs, log a win, submit a preset report, open **Settings -> My Data**, export JSON, tap **Delete Everything**, and relaunch app to confirm clean default state with zero leftover files.
