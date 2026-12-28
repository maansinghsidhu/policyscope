# PolicyScope — Design Identity & Bespoke Craft Specification

## 1. Brand & Design Archetype
- **App:** PolicyScope (`com.northfield.policyscope`)
- **Archetype:** **Swiss Utility** — *Underwriter Matrix with Slate & Cobalt Hairlines*
- **Personality:** Clinical, transparent, audit-grade precision. Built like an independent actuarial worksheet rather than a noisy lead-gen insurance portal. Every deductible, sub-limit, and ACV/RCV depreciation delta is laid out along crisp `1dp` slate hairlines with tabular monospace alignment.

## 2. Verified WCAG AA+ Color System (`>= 4.5:1` Contrast)
Material You dynamic color is available as an **optional** toggle in Settings (default **OFF**) so the Swiss Utility Slate & Cobalt brand palette remains unmistakable on launch and in screenshots.

### Light Theme (`Surface #F8FAFC`)
- `surface` / `background`: `#F8FAFC`
- `surfaceContainerLowest`: `#FFFFFF`
- `surfaceContainerLow`: `#F1F5F9`
- `surfaceContainer`: `#E2E8F0`
- `onSurface` / `onBackground`: `#0F172A` (> 15:1 on `#F8FAFC`)
- `onSurfaceVariant`: `#475569` (~6.8:1 on `#F8FAFC`)
- `primary` (Cobalt Accent): `#0369A1` (~5.9:1 with `#FFFFFF` `onPrimary`, ~5.7:1 on `#F8FAFC`)
- `primaryContainer`: `#E0F2FE` / `onPrimaryContainer`: `#0C4A6E`
- `secondary` (Underwriter Slate-Blue): `#1E40AF` / `onSecondary`: `#FFFFFF`
- `error` (Gap / Exposure Red Accent): `#DC2626` (~4.8:1 with `#FFFFFF` `onError`, ~4.6:1 on `#F8FAFC`)
- `errorContainer`: `#FEE2E2` / `onErrorContainer`: `#7F1D1D`
- `tertiary` (Protected / RCV Verified): `#047857` (~5.4:1 on `#F8FAFC`)
- `outline`: `#CBD5E1` / `outlineVariant`: `#E2E8F0`

### Dark Theme (`Surface #0F172A`)
- `surface` / `background`: `#0F172A`
- `surfaceContainerLowest`: `#0B1120`
- `surfaceContainerLow`: `#1E293B`
- `surfaceContainer`: `#334155`
- `onSurface` / `onBackground`: `#F8FAFC` (> 15:1 on `#0F172A`)
- `onSurfaceVariant`: `#CBD5E1` (> 9:1 on `#0F172A`)
- `primary`: `#38BDF8` (~9.2:1 on `#0F172A`) / `onPrimary`: `#082F49`
- `primaryContainer`: `#075985` / `onPrimaryContainer`: `#E0F2FE`
- `secondary`: `#93C5FD` / `onSecondary`: `#0F172A`
- `error`: `#FCA5A5` (>= 8:1 on `#0F172A` and `#1E293B`) / `onError`: `#450A0A`
- `errorContainer`: `#7F1D1D` / `onErrorContainer`: `#FEE2E2`
- `tertiary`: `#34D399` / `onTertiary`: `#022C22`
- `outline`: `#334155` / `outlineVariant`: `#1E293B`

## 3. Typography & Tabular Discipline
- **UI & Headlines:** Geometric sans (`DM Sans` / bundled geometric sans in `res/font/`) with tight tracking on display metrics and crisp `1.25–1.4x` line heights.
- **Limits, Deductibles & Exposure Numerals:** `JetBrains Mono` (`res/font/`) with `fontFeatureSettings = "tnum"` on every dollar limit, percentage deductible, waterfall tick, and matrix cell so columns align vertically to the pixel.
- **150% Font Scale Resilience:** Matrix rows, action chips, and bottom-bar buttons avoid fixed heights (`heightIn(min = 48.dp)` + `verticalScroll` / `LazyColumn`) so `1.5x` system font scaling never clips text.

## 4. Bespoke UX Paradigm: Side-by-Side Matrix Grid Comparator
No generic tab-clutter or dashboard boilerplate:
- **Sticky Matrix Rail:** Top bar (`statusBarsPadding()`) houses the policy-pair/multi-carrier selector strip, active claim scenario pill, and quick-import/Pro entry without blocking cold start.
- **Unified Coverage Matrix:** Synchronized horizontal/vertical Swiss grid comparing Policy A vs. Policy B (plus 3+ carriers in Pro) across Dwelling/Coverage A, Other Structures/B, Personal Property/C, Loss of Use/D, Liability, Medical Payments, Wind/Hail Deductible, Roof Settlement (RCV vs. ACV), Auto Comp/Collision/UM, and Endorsement Gaps (Water Backup, Ordinance/Law, Auto Gap).
- **Signature Interactive Compose `Canvas`:** **Claim Payout & Deductible Waterfall Bar** — dual synchronized horizontal/stacked actuarial bars drawn with `Canvas` comparing Policy A vs. Policy B out-of-pocket exposure (Flat vs. Percentage Deductible, ACV Roof Depreciation haircut, Sub-limit cap, and Carrier Net Payout) dynamically as the user drags the Claim Loss Amount slider (`$1,000` to `$100,000`) with subtle `TextHandleMove` haptics at `$5k` detents.
- **Contextual Drawers & Sheets:** Agent Question Checklist & CSV/Broker PDF export sheet, Policy Editor / Dec-Page Importer (with Gemini 2.5 Flash multimodal PDF/Photo extractor), and Settings / Household Binder Sync / Pro Upgrade sheet.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`PolicyWatchGlanceWidget`):** Displays active policy renewal countdown days, primary dwelling/auto deductible quick-card, and one-tap deep link to the Claim Simulator or Matrix.
2. **Android Share Sheet PDF / Image Receiver (`ACTION_SEND` / `ACTION_VIEW`):** Receives insurance declaration PDFs or screenshots shared directly from carrier emails or Files app into PolicyScope's parser queue with zero runtime storage permissions.
