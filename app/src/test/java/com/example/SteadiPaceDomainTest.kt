package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExerciseEntity
import com.example.data.RoutineOrigin
import com.example.data.SafetyFilters
import com.example.data.SessionStatus
import com.example.data.WorkoutSessionEntity
import com.example.entitlement.CrockfordBase32
import com.example.entitlement.MonetisationGateConfig
import com.example.entitlement.PureEd25519Verifier
import com.example.entitlement.SteadiCapability
import com.example.entitlement.SteadiEntitlementRegistry
import com.example.entitlement.SteadiTier
import com.example.pacing.EnergyScalingEngine
import com.example.pacing.RecoveryGuardEngine
import com.example.portability.PortableMove
import com.example.portability.PortableRoutinePayload
import com.example.portability.SomatrixBridgeEmitter
import com.example.portability.SteadiPortabilityEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SteadiPaceDomainTest {

    @Test
    fun `sleeper mode ships unlocked and app name is SteadiPace`() {
        assertFalse(MonetisationGateConfig.ENFORCEMENT_ENABLED)
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SteadiPace", context.getString(R.string.app_name))
    }

    @Test
    fun `manifest declares zero INTERNET permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse("SteadiPace must never declare INTERNET permission", "android.permission.INTERNET" in perms)
    }

    @Test
    fun `zero safety or core capabilities ever lock under any simulated tier`() {
        val alwaysFree = SteadiCapability.entries.filter { it.alwaysFreeSafetyCore }
        assertTrue(alwaysFree.isNotEmpty())

        SteadiTier.entries.forEach { tier ->
            val snapshot = SteadiEntitlementRegistry.resolve(
                storedLicenseKey = "",
                simulatedTierName = tier.name,
                enforcementEnabled = true
            )
            alwaysFree.forEach { cap ->
                assertTrue(
                    "Capability $cap must NEVER lock on tier ${tier.name}",
                    snapshot.isUnlocked(cap)
                )
            }
        }
    }

    @Test
    fun `export move ceiling respects tier limits when enforced and unlocks in sleeper mode`() {
        assertEquals(3, SteadiTier.COMMUNITY_CORE.exportMoveCeiling)
        assertEquals(5, SteadiTier.UPGRADED.exportMoveCeiling)
        assertEquals(10, SteadiTier.PREMIUM.exportMoveCeiling)
        assertEquals(20, SteadiTier.PATRON.exportMoveCeiling)

        val coreEnforced = SteadiEntitlementRegistry.resolve("", SteadiTier.COMMUNITY_CORE.name, enforcementEnabled = true)
        assertTrue(coreEnforced.canExportMoves(3))
        assertFalse(coreEnforced.canExportMoves(4))

        val coreSleeper = SteadiEntitlementRegistry.resolve("", SteadiTier.COMMUNITY_CORE.name, enforcementEnabled = false)
        assertTrue(coreSleeper.canExportMoves(99))
    }

    @Test
    fun `recovery guard applies minus 20 percent step back inside 48h and expires after`() {
        val now = 1_700_000_000_000L
        val recentStop = WorkoutSessionEntity(
            timestampMs = now - (12L * 60L * 60L * 1000L),
            routineName = "Morning Ease",
            status = SessionStatus.EMERGENCY_STOPPED.name,
            batteryBefore = 2,
            stoppedExerciseTitle = "Cat-Cow"
        )
        val active = RecoveryGuardEngine.evaluate(listOf(recentStop), now)
        assertTrue(active.isActive)
        assertEquals(36, active.hoursRemaining)
        assertEquals(0.80f, active.recommendedMultiplier, 0.001f)
        assertEquals(40, RecoveryGuardEngine.applyStepBack(50, active.recommendedMultiplier))

        val oldStop = recentStop.copy(timestampMs = now - (49L * 60L * 60L * 1000L))
        val expired = RecoveryGuardEngine.evaluate(listOf(oldStop), now)
        assertFalse(expired.isActive)
        assertEquals(1.0f, expired.recommendedMultiplier, 0.001f)
    }

    @Test
    fun `energy scaling engine scales deterministically across gears 1 3 and 5`() {
        val ex = ExerciseEntity(
            title = "Ankle Pumps",
            modality = "MOBILITY",
            difficulty = "FEATHER",
            minEnergy = 1,
            targetZonesCsv = "ankles_feet",
            avoidIfZonesCsv = "",
            isSupineOnly = true,
            isNeckSafe = true,
            isWristSafe = true,
            isNoTwist = true,
            isBilateral = false,
            defaultSeconds = 60,
            propTip = "Pillow optional",
            flareMod = "Pause gently",
            prepCue = "Lie flat.",
            coachingCue = "Point and flex.",
            breathCue = "Breathe easily.",
            midCue = "Stay relaxed.",
            exitCue = "Release.",
            isMigraineSafe = true,
            energy1SwapTitle = "Micro Ankle Rest",
            energy1DurationSec = 25,
            energy3DurationSec = 45,
            energy5DurationSec = 60
        )

        val micro = EnergyScalingEngine.scaleStep(ex, 60, EnergyScalingEngine.EnergyGear.MICRO)
        val steady = EnergyScalingEngine.scaleStep(ex, 60, EnergyScalingEngine.EnergyGear.STEADY)
        val full = EnergyScalingEngine.scaleStep(ex, 60, EnergyScalingEngine.EnergyGear.FULL)

        assertEquals(25, micro.durationSec)
        assertEquals(20, micro.bufferRestSec)
        assertTrue(micro.usedMicroSwap)
        assertEquals(45, steady.durationSec)
        assertEquals(60, full.durationSec)
    }

    @Test
    fun `migraine visual safety guard filters out non migraine safe moves`() {
        val unsafe = ExerciseEntity(
            title = "Legs Up Wall",
            modality = "STRETCH",
            difficulty = "GENTLE",
            minEnergy = 2,
            targetZonesCsv = "legs_knees",
            avoidIfZonesCsv = "",
            isSupineOnly = true,
            isNeckSafe = true,
            isWristSafe = true,
            isNoTwist = true,
            isBilateral = false,
            defaultSeconds = 60,
            propTip = "Pillow",
            flareMod = "Lower legs",
            prepCue = "",
            coachingCue = "",
            breathCue = "",
            midCue = "",
            exitCue = "",
            isMigraineSafe = false
        )
        assertFalse(unsafe.matchesSafety(SafetyFilters(migraineSafe = true)))
        assertTrue(unsafe.matchesSafety(SafetyFilters(migraineSafe = false)))
    }

    @Test
    fun `portability engine round trips routine v1 ignores unknown fields and defaults localeTag`() {
        val payload = PortableRoutinePayload(
            id = "rt-pots-1",
            localeTag = "en",
            origin = RoutineOrigin.PT_PRESCRIBED,
            title = "POTS Morning Prep",
            prescriberHeader = "Bayside Physio",
            flareGuidanceNote = "Stop if dizzy",
            targetEnergy = 2,
            moves = listOf(
                PortableMove(id = "ankle-pumps", title = "Ankle Pumps", durationSec = 50, energy1DurationSec = 25)
            )
        )
        val json = SteadiPortabilityEngine.encodeRoutineJson(payload)
        val deepLink = SteadiPortabilityEngine.encodeDeepLink(payload)
        assertTrue(deepLink.startsWith("steadipace://import?v=1&z="))

        val decoded = SteadiPortabilityEngine.decodeFromDeepLinkOrJson(deepLink)
        assertNotNull(decoded)
        assertEquals("POTS Morning Prep", decoded!!.title)
        assertEquals(RoutineOrigin.PT_PRESCRIBED, decoded.origin)
        assertEquals("Bayside Physio", decoded.prescriberHeader)
        assertEquals("Stop if dizzy", decoded.flareGuidanceNote)

        // Compact Pro schema without localeTag + unknown additive v2 field
        val proJson = """
            {
              "schema": "steadipace.routine.v1",
              "title": "Compact PT Routine",
              "originTag": "PT Prescribed",
              "futureAdditiveField": { "ignored": true },
              "defaultEnergyBand": 2,
              "prescriber": { "clinicName": "Clinic A", "contact": "555", "flareGuidance": "Pause early" },
              "steps": [{ "id": "ankle-pumps", "holdSec": 50, "energy1Sec": 25 }]
            }
        """.trimIndent()
        val parsedPro = SteadiPortabilityEngine.decodeRoutineJson(proJson)
        assertNotNull(parsedPro)
        assertEquals("en", parsedPro!!.localeTag)
        assertEquals(RoutineOrigin.PT_PRESCRIBED, parsedPro.origin)
        assertEquals("Clinic A", parsedPro.prescriberHeader)
        assertEquals(50, parsedPro.moves.first().durationSec)
    }

    @Test
    fun `somatrix bridge builds canonical payload and parses launch intent`() {
        val session = WorkoutSessionEntity(
            timestampMs = 1_700_000_000_000L,
            routineName = "POTS Morning Supine Prep",
            status = SessionStatus.EMERGENCY_STOPPED.name,
            batteryBefore = 2,
            durationSec = 210,
            tagsCsv = "Dizzy / POTS,Fatigue",
            sessionUuid = "abc-123-uuid"
        )
        val obj = JSONObject(SomatrixBridgeEmitter.buildSessionPayloadJson(session))
        assertEquals("steadipace.somatrix.v1", obj.getString("schema"))
        assertEquals("abc-123-uuid", obj.getString("externalSessionId"))
        assertEquals("EMERGENCY_STOPPED", obj.getString("status"))
        assertEquals(2, obj.getInt("energyBand"))
        assertEquals(4, obj.getInt("onsetMinute"))
        assertEquals("Dizzy / POTS", obj.getJSONArray("flareTags").getString(0))

        val launch = SomatrixBridgeEmitter.parseLaunchUri(
            Uri.parse("steadipace://launch?energy=2&flags=supine,migraine,neck")
        )
        assertNotNull(launch)
        assertEquals(2, launch!!.energyLevel)
        assertTrue(launch.safetyFilters!!.supineOnly)
        assertTrue(launch.safetyFilters!!.migraineSafe)
        assertTrue(launch.safetyFilters!!.neckSafe)
        assertFalse(launch.safetyFilters!!.wristSafe)
    }

    @Test
    fun `entitlement registry parses Crockford Base32 masks and rejects Somatrix-only key`() {
        fun makeFakeKey(prefix: String, productMask: Int, tierCode: Int): String {
            val raw = ByteArray(72)
            raw[0] = 1 // version
            raw[1] = productMask.toByte()
            raw[2] = 0 // editionMask global
            raw[3] = tierCode.toByte()
            raw[4] = 0x12; raw[5] = 0x34; raw[6] = 0x56; raw[7] = 0x78
            return "$prefix-${CrockfordBase32.encode(raw)}"
        }

        val stdp = SteadiEntitlementRegistry.parseLicenseEnvelope(makeFakeKey("STDP", 0x01, 2))
        assertNotNull(stdp)
        assertEquals(SteadiTier.PREMIUM, stdp!!.tier)

        val bundle = SteadiEntitlementRegistry.parseLicenseEnvelope(makeFakeKey("ECOB", 0x03, 3))
        assertNotNull(bundle)
        assertEquals(SteadiTier.PATRON, bundle!!.tier)

        // productMask 0x02 belongs strictly to (Your) Somatrix and must be rejected by SteadiPace
        assertNull(SteadiEntitlementRegistry.parseLicenseEnvelope(makeFakeKey("STDP", 0x02, 2)))

        // RFC 8032 test vector #1 sanity check for pure-Kotlin Ed25519 verifier
        val rfcPub = hexToBytes("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
        val rfcSig = hexToBytes(
            "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b"
        )
        assertTrue(PureEd25519Verifier.verify(ByteArray(0), rfcSig, rfcPub))
        assertFalse(PureEd25519Verifier.verify(byteArrayOf(1), rfcSig, rfcPub))
    }

    @Test
    fun `exercise bank contains 60 scientifically grounded exercises across all postures`() {
        val all = com.example.data.SeedExercises.allExercises()
        assertEquals(60, all.size)

        val wheelchairMoves = all.filter { it.supportsPosture(com.example.data.MovementPosture.WHEELCHAIR) }
        val chairMoves = all.filter { it.supportsPosture(com.example.data.MovementPosture.CHAIR_SEATED) }
        val floorMoves = all.filter { it.supportsPosture(com.example.data.MovementPosture.FLOOR_MAT) }
        val bedMoves = all.filter { it.supportsPosture(com.example.data.MovementPosture.BED_SUPINE) }

        assertTrue("Must have at least 8 wheelchair-compatible moves", wheelchairMoves.size >= 8)
        assertTrue("Must have at least 8 chair-compatible moves", chairMoves.size >= 8)
        assertTrue("Must have at least 8 floor-compatible moves", floorMoves.size >= 8)
        assertTrue("Must have at least 30 bed-compatible moves", bedMoves.size >= 30)
    }

    @Test
    fun `tailored routine generation strictly respects selected movement posture`() {
        val all = com.example.data.SeedExercises.allExercises()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.data.SteadiDatabase.getInstance(context)
        val repo = com.example.data.SteadiRepository(db)

        // 1. Wheelchair test
        val (wheelchairRoutine, wheelchairPicked) = repo.generateTailoredRoutine(
            allExercises = all,
            batteryLevel = 3,
            zoneStates = emptyMap(),
            safetyFilters = SafetyFilters(),
            targetMinutes = 5,
            movementPosture = com.example.data.MovementPosture.WHEELCHAIR
        )
        assertTrue(wheelchairPicked.isNotEmpty())
        wheelchairPicked.forEach { ex ->
            assertTrue(
                "Exercise '${ex.title}' must support WHEELCHAIR posture",
                ex.supportsPosture(com.example.data.MovementPosture.WHEELCHAIR)
            )
        }
        assertTrue(wheelchairRoutine.name.contains("Wheelchair"))

        // 2. Chair seated test
        val (chairRoutine, chairPicked) = repo.generateTailoredRoutine(
            allExercises = all,
            batteryLevel = 2,
            zoneStates = emptyMap(),
            safetyFilters = SafetyFilters(),
            targetMinutes = 5,
            movementPosture = com.example.data.MovementPosture.CHAIR_SEATED
        )
        assertTrue(chairPicked.isNotEmpty())
        chairPicked.forEach { ex ->
            assertTrue(
                "Exercise '${ex.title}' must support CHAIR_SEATED posture",
                ex.supportsPosture(com.example.data.MovementPosture.CHAIR_SEATED)
            )
        }
        assertTrue(chairRoutine.name.contains("Seated"))

        // 3. Floor mat test
        val (floorRoutine, floorPicked) = repo.generateTailoredRoutine(
            allExercises = all,
            batteryLevel = 2,
            zoneStates = emptyMap(),
            safetyFilters = SafetyFilters(),
            targetMinutes = 5,
            movementPosture = com.example.data.MovementPosture.FLOOR_MAT
        )
        assertTrue(floorPicked.isNotEmpty())
        floorPicked.forEach { ex ->
            assertTrue(
                "Exercise '${ex.title}' must support FLOOR_MAT posture",
                ex.supportsPosture(com.example.data.MovementPosture.FLOOR_MAT)
            )
        }
        assertTrue(floorRoutine.name.contains("Floor Mat"))
    }

    @Test
    fun `curated routines include clinical wheelchair chair and floor templates`() {
        val all = com.example.data.SeedExercises.allExercises()
        val routines = com.example.data.SeedTemplatesAndTags.defaultRoutines(all)

        val wheelchair = routines.firstOrNull { it.name == "Wheelchair Circulation & Vagal Tone" }
        assertNotNull(wheelchair)
        assertTrue(wheelchair!!.decodeSteps().isNotEmpty())

        val seatedSpinal = routines.firstOrNull { it.name == "Seated Spinal Ease & Decompress" }
        assertNotNull(seatedSpinal)
        assertTrue(seatedSpinal!!.decodeSteps().isNotEmpty())

        val seatedCore = routines.firstOrNull { it.name == "Seated Joint-Safe Core Stability" }
        assertNotNull(seatedCore)
        assertTrue(seatedCore!!.decodeSteps().isNotEmpty())

        val floorUnwind = routines.firstOrNull { it.name == "Floor Mat Restorative Unwind" }
        assertNotNull(floorUnwind)
        assertTrue(floorUnwind!!.decodeSteps().isNotEmpty())
    }

    private fun hexToBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
