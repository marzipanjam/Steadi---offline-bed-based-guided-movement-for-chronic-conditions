# *SteadiPace* Android™ APK — Self-Contained Build & "Sleeper Agent" Handoff Plan

> **Build-Agent Handoff Note**: Upload this standalone specification when implementing the next build of ***SteadiPace · Bed Movement*** (from the live `Steadi` repository). Every schema contract, entitlement rule, safety invariant, and roadmap boundary is embedded below—no external companion docs are required to execute cleanly.

> [!IMPORTANT]
> **Non-Negotiable Safety, Privacy & Launch Invariants**:
> - **Pre-Launch Sleeper Posture**: `MonetisationGateConfig.ENFORCEMENT_ENABLED = false` by default—all capabilities ship unlocked while a hidden **Developer Tier Simulator** in `SettingsScreen` lets QA test `COMMUNITY_CORE ($0)`, `UPGRADED ($8)`, `PREMIUM ($16)`, and `PATRON ($28)`.
> - **Zero-Internet APK Hygiene**: Maintain zero `INTERNET` permission in the Android™ manifest (`VIBRATE` and optional `POST_NOTIFICATIONS` only). Across the broader ecosystem, **internet connectivity is only for initial payments, updates, and optional barometric pressure tracking** (the barometer itself lives only in *(Your) Somatrix*, leaving *SteadiPace* 100% air-gapped).
> - **Never Gate Patient Safety**: All 5 sensitivity guards, custom PT/personal exercise entry, in-app routine builder, `.steadipace.json`/QR import, Landing `"Pin PT"` toggle, private full-app backup/restore, Emergency Stop, Red Migraine Filter, and base *Piper™* TTS stay **100% free forever (`$0`)**.

---

## 1. Current Repo Baseline vs. Next-Build Parity Scope

The existing *Steadi* codebase provides Room DB v2 (`exercises`, `routines`, `workout_sessions`, `custom_tags`, `pt_visits`), bundled offline *Piper™* neural voices (`alba`, `eoin`), ambient Brownian/pink/green noise (`OfflineAudioEngine`), optical `darkroomRedFilter`, `eyesClosedAutoDim`, 4 breathing cadences, 4 safety filters (`supineOnly`, `neckSafe`, `wristSafe`, `noTwist`), `PtExerciseCreatorSheet`, and session CSV/JSON history export.

### Seven Required Upgrades
1. **Identity, Package Lock & Manifest Hygiene**:
   - Rename display branding from *Steadi* to ***SteadiPace · Bed Movement*** and replace starter `com.aistudio.steadi.kxmpzt` with a permanent release `applicationId` before public *Obtainium™* / *F-Droid™* / *GitHub Releases™* signing locks in.
   - Verify zero `INTERNET` permission, zero analytics SDKs, and reproducible Gradle builds.
2. **5th Sensitivity Guard (`Migraine / Visual`)**:
   - Extend `ExerciseEntity`, `SafetyFilters`, and `PreferencesRepository` with `isMigraineSafe: Boolean` (low visual complexity, no rapid head inversion, eyes-closed audio compatibility). Keep all 5 guards `$0` forever.
3. **Deterministic 3-Gear Energy Scaling & Custom Cadence Scripts**:
   - Add `energy1SwapTitle`, `energy1DurationSec`, `energy3DurationSec`, `energy5DurationSec`, and per-exercise inhale/hold/exhale TTS cue fields so offline *Piper™* adapts pacing deterministically with zero runtime AI.
4. **48-Hour Post-Emergency-Stop Step-Back & Taper Rules**:
   - Add `RecoveryGuardState` inspecting recent `WorkoutSessionEntity` rows: any `EMERGENCY_STOPPED` event within the past 48 hours triggers a calm, guilt-free `−20%` duration step-back suggestion/auto-adjustment with zero broken-streak penalties.
   - Support gradual deterministic micro-cycle step-ups (`PREMIUM` gate once enforcement activates).
5. **Opt-In PT Pinning, QR / Deep-Link Import & Export Ceilings**:
   - Add `originSource` (`LOCAL`, `PT_PRESCRIBED`, `COMMUNITY_SHARED`), `prescriberHeader`, `prescriberFooter`, `flareGuidanceNote`, and `externalImportId` to `RoutineEntity` (Room v2 → v3).
   - Add `pinPtRoutinesOnHome: Boolean` (`TodayScreen` toggle) lifting all `PT_PRESCRIBED` routines to a featured top card when opted in.
   - Implement `SteadiPortabilityEngine` supporting:
     - Uncapped private local full-app backup/restore (`steadipace_backup.json`, `$0` always).
     - Shareable `.steadipace.json` files, deep links (`steadipace://import?v=1&z=...`), and offline camera/image QR scanning (bundled ZXing offline—zero cloud ML Kit).
     - Recurring per-export move ceiling (`3` moves Core / `5` Upgraded / `10` Premium / `20` Patron; unlimited exports; counts either a batch of individual moves or a single routine per export).
6. ***(Your) Somatrix* Offline Bridge (`steadipace.somatrix.v1`)**:
   - Emit deduplicated session/stop payloads via `ACTION_SEND` (`application/json`), `somatrix://ingest`, and optional SAF queue on completion or Emergency Stop.
   - Receive `steadipace://launch?energy=1..5&flags=...` intents from *(Your) Somatrix* to pre-filter `TodayScreen` routines safely.
7. **Sleeper Entitlement Registry & Settings Developer Tier Simulator**:
   - Embed shared *MarzipanJam* Ed25519 public verification key accepting `STDP-...` (`productMask = 0x01`) and Dual-App Bundle `ECOB-...` (`productMask = 0x03`) keys offline, plus a hidden `"Developer Tier Simulator"` accordion in `SettingsScreen` (debug build or 5-tap version badge).

---

## 2. Canonical Cross-App Contracts (Keep Synchronized With Pro & *(Your) Somatrix*)

### A. Routine Import / Export Schema (`steadipace.routine.v1`)
```json
{
  "schema": "steadipace.routine.v1",
  "localeTag": "en",
  "title": "POTS & Post-Viral Bed Conditioning",
  "originTag": "PT Prescribed",
  "allowLandingPin": true,
  "defaultEnergyBand": 2,
  "sensitivityGuards": ["Orthostatic / HR", "Cervical Load"],
  "prescriber": {
    "clinicName": "Bayside Autonomic & Rehab Physio",
    "contact": "Dr. Sarah Patel (PT) · (03) 9012 4400",
    "flareGuidance": "Stop immediately if dizzy, nauseated, or pain rises > 2 points."
  },
  "energyScaling": {
    "energy1": "Micro-holds (50% duration) · +20s rest buffers",
    "energy3": "75% holds · gentle transition cue",
    "energy5": "Full prescribed holds"
  },
  "steps": [
    { "id": "ankle-pumps", "holdSec": 50, "energy1Sec": 25 }
  ]
}
```
*Backward Compatibility*: Importer must gracefully ignore unknown additive fields (`localeTag`, future `v2` hints) and default missing `localeTag` to `"en"`. Never require clinician accounts or patient PII.

### B. Session Handoff Schema (`steadipace.somatrix.v1`)
```json
{
  "schema": "steadipace.somatrix.v1",
  "externalSessionId": "uuid-v4",
  "timestampIso": "2027-01-01T10:15:00Z",
  "status": "COMPLETED | EMERGENCY_STOPPED",
  "energyBand": 2,
  "durationSec": 240,
  "onsetMinute": 4,
  "flareTags": ["Dizzy / POTS"],
  "routineTitle": "POTS Morning Supine Prep"
}
```

### C. Shared Offline Ed25519 License Key Layout
- Format: Crockford Base32 encoding of `version (1B) | productMask (1B) | editionMask (1B) | tierCode (1B) | keyId (4B) | signature (64B)`.
- `productMask`: `0x01` = *SteadiPace*, `0x02` = *(Your) Somatrix*, `0x03` = *Dual-App Bundle (`ECOB-...`)*.
- `editionMask`: `0x00` = *Global / Western*, `0x01` = *Regional*, `0x02` = *Institutional (`ORG-...`)*.
- *SteadiPace* accepts `productMask ∈ {0x01, 0x03}` exclusively offline with zero device fingerprinting or seat counters. Annual renewal checks and browser `instanceId` seat locking live strictly in the separate ***SteadiPace Pro*** web portal.

---

## 3. Feature-to-Tier Capability Matrix (Dormant Until Flag Flips)

| Feature Module | `COMMUNITY_CORE ($0)` | `UPGRADED ($8)` | `PREMIUM ($16)` | `PATRON ($28)` |
| --- | --- | --- | --- | --- |
| 5 Sensitivity Guards (`Supine`, `Neck`, `Wrist`, `No-Twist`, `Migraine`) | **Always Free** | Always Free | Always Free | Always Free |
| Custom PT/Personal Exercises & In-App Routine Builder | **Always Free** | Always Free | Always Free | Always Free |
| `.steadipace.json` / QR Import + `"Pin PT"` Toggle | **Always Free** | Always Free | Always Free | Always Free |
| Private Full-App Backup & Restore (`steadipace_backup.json`) | **Always Free** | Always Free | Always Free | Always Free |
| Emergency Stop + Red Migraine Filter + Base *Piper™* TTS | **Always Free** | Always Free | Always Free | Always Free |
| Recurring Share Export Ceiling (per export) | **Up to 3 moves** | **Up to 5 moves** | **Up to 10 moves** | **Up to 20 moves** |
| 3-Gear Deterministic Energy (`1 / 3 / 5`) Scaling & Custom TTS Cadence | Manual pick | **Unlocked** | Unlocked | Unlocked |
| *(Your) Somatrix* Session Handoff | Manual Share | **1-Tap Auto-Prompt** | **Full Alignment** | Full Alignment |
| Extra *Nothing OS™* Hardware Colorway Themes | Core Light/Dark/Red | **Unlocked** | Unlocked | Unlocked |
| 48h Post-Stop Step-Back + Taper Cycles + POTS/hEDS Packs + Soundscapes | Manual / Base | Base | **Unlocked** | Unlocked |
| Patron Triple-Key Equity Pool (issued off-device via Web Checkout) | — | — | — | **1 + Peer + Pool** |

---

## 4. Build Sequence

1. **Room v2 → v3 Schema Migration**: Add `isMigraineSafe`, custom TTS script fields, Energy `1/3/5` metadata, `originSource`, `prescriber*`, `flareGuidance`, `externalImportId`, and `sessionUuid`.
2. **Pre-Fork Localization Abstraction**: Extract UI strings, safety labels, flare tags, and exercise cues into `strings.xml` + locale-keyed asset JSON; wrap *Piper™* behind a `LocalizedCueProvider` interface (zero extra APK weight now).
3. **`SteadiEntitlementRegistry` + Developer Tier Simulator**: Implement offline Ed25519 verifier, `ENFORCEMENT_ENABLED = false`, DataStore override key, and hidden Settings simulator accordion.
4. **`SteadiPortabilityEngine`**: Build uncapped local backup, capped `.steadipace.json` / QR export (`steadipace.routine.v1`), and offline ZXing QR + deep-link importer.
5. **Pacing, Recovery Guard & Cross-App Bridge**: Implement `EnergyScalingEngine`, `RecoveryGuardEngine` (`48h −20%`), `SomatrixBridgeEmitter` (`steadipace.somatrix.v1`), and `steadipace://launch` receiver.
6. **Hardening & QA**: Confirm reproducible *F-Droid™* build compliance, clean `applicationId`, and Robolectric tests verifying zero safety guards ever lock under any simulated tier.

---

## 5. Demand-Gated Internationalization & Collaborative Partner Forking Roadmap

*Build partner forks strictly upon confirmed institutional, NGO, or research interest—never bloat the primary English APK with unused foreign `.onnx` voices (~15–60 MB each).*

```text
Single Upstream Repo (Gradle distribution / localePack flavors)
  ├── upstreamEn   (Default F-Droid™ / GitHub™ English build · alba & eoin)
  └── partner<Lang> (Built on demand · side-by-side applicationIdSuffix)
        ├── Translated strings.xml + culturally adapted bed-movement JSON
        └── LocalizedCueProvider →
              • Mode A: Piper™ .onnx (Sherpa-ONNX + espeak-ng-data: 50+ langs incl.
                        hi_IN, fr_FR, es_*, ar_JO, sw_CD)
              • Mode B: Pre-recorded mono Opus (.ogg) local clinician narration
              • Mode C: Device offline system TTS fallback (0 MB APK overhead)
```

- **Partner Onboarding & Pricing**: No public self-serve "Free for NGOs" button. Verify `.org`, `.edu`, hospital, or ministry affiliation via email, issue batch air-gapped institutional keys (`ORG-...`), and frame any custom translated build as **tailored care with grounded, non-intimidating negotiated pricing** (inviting partners to view `$8 / $16 / $28` consumer unlocks and `$39–$249/yr` *SteadiPace Pro* as an honest ballpark).
- **Post-Grant Continuity**: Partner agreements keep daily bed-rehab access `$0` for target communities after pilot grants end, while keeping upstream *F-Droid™* builds neutral and open source.
