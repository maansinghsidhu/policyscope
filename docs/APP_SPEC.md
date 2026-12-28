# PolicyScope (`policyscope`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #71 of 150 (Wave 3 · Position #11/30)
- **Package ID:** `com.northfield.policyscope`
- **Google Play Title (`<= 30` chars):** `PolicyScope: Dec Page Compare`
- **Cluster & Pillar:** `B1` — Contracts, Bills, Estimates, Policies & Fine-Print Multimodal AI Decoders (Pillar B — Multimodal AI Scanner, Vision, Audio & Document Studios)
- **Research Rubric Score:** **90/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `policyscope-fmysz`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `policyscope`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#policyscope`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Compare insurance dec pages, deductibles, and exclusions offline.
- **Competitor Gap Verified:** Insurer carrier apps on Google Play face constant 1-star reviews for broken login/MFA loops, biometric sign-in failures, and inability to compare competing homeowners, renters, or auto declaration pages side by side—forcing users into ad-laden broker lead sites just to understand deductibles, roof ACV vs. RCV, and sub-limits.
- **Primary ASO Keyword:** `insurance policy comparator`
- **Secondary ASO Keywords:** `declaration page scanner`, `homeowners deductible calculator`, `insurance exclusion checker`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Side-by-Side Matrix Grid Comparator**
- **Design Archetype:** Swiss Utility (Underwriter Matrix with Slate & Cobalt Hairlines)
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F8FAFC` · Dark Surface: `#0F172A`
  - Primary Accent: `#0369A1` · Secondary Accent: `#DC2626`
- **Typography Pairing:** DM Sans (Geometric UI) + JetBrains Mono (Tabular Limits & Deductibles) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Compose Canvas Claim Payout & Deductible Waterfall Bar comparing two policies side-by-side as user drags loss amount slider
- **Native Android Superpower:** Jetpack Glance Home Screen Widget displaying active policy renewal countdowns & emergency deductible quick-card + Android Share Sheet PDF receiver
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Local insurance declaration comparison & gap-calculation engine: normalizes Coverage A/B/C/D, Liability, Medical Payments, Comprehensive/Collision, Uninsured Motorist, and percentage wind/hail deductibles into a unified schema; computes actual out-of-pocket exposure for user-simulated claim scenarios (e.g., $18k roof hail claim under 2% ACV vs. $1k flat RCV) and flags missing endorsements (water backup, ordinance/law, gap).

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline zero-permission declaration-page coverage & deductible calculator with zero login wall and zero ads
- Interactive Storm/Fender-Bender Out-of-Pocket Simulator showing exact payout under flat vs. percentage deductibles and ACV vs. RCV
- Single side-by-side 2-policy coverage gap checker highlighting sub-limits (jewelry, electronics, water backup)
- Plain-text agent-question checklist & CSV coverage table export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`policyscope_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`policyscope_pro_yearly`): `$29.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`policyscope_pro_lifetime`): `$54.99`
- **Pro Features:**
- Multimodal Gemini 2.5 Flash declaration & exclusion extractor converting messy multi-page insurer PDFs into structured JSON comparison matrices
- Encrypted household policy binder sync via Firebase Auth (Google Sign-In + Identity Platform Tenant) and named Cloud Firestore DB
- Branded Coverage Comparison & Renewal Negotiation PDF packet for independent insurance brokers
- Unlimited 3+ carrier comparison matrix, multi-year renewal premium creep tracker, and auto+home bundle analyzer
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal Firebase AI Logic (gemini-2.5-flash) multi-carrier declaration page & policy-jacket PDF reader extracting structured JSON limits, sub-limits, ACV/RCV roof rules, and hidden exclusion deltas across quotes.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`policy_profiles`, `coverage_comparisons`, `claim_simulations`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `android-qa-testing`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-offline-deductible-payout-simulator.yaml`
- `.maestro/02-two-policy-gap-matrix-check.yaml`
- `.maestro/03-pro-ai-dec-page-compare-pdf.yaml`
