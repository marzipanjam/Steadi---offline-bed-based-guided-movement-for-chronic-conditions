package com.example.entitlement

import java.math.BigInteger
import java.security.MessageDigest

/**
 * Sleeper entitlement gate configuration.
 * Keep ENFORCEMENT_ENABLED = false for all open/early builds so every feature stays unlocked.
 * Flip to true only when live MarzipanJam Ed25519 signing keys are issued.
 */
object MonetisationGateConfig {
    const val ENFORCEMENT_ENABLED: Boolean = false

    /**
     * TODO (Pre-Launch): Replace with production MarzipanJam Ed25519 32-byte public key hex
     * before publishing live STDP- / ECOB- license keys.
     */
    const val SHARED_ED25519_PUBLIC_KEY_HEX: String =
        "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"

    const val PRODUCT_BIT_STEADIPACE: Int = 0x01
    const val PRODUCT_BIT_SOMATRIX: Int = 0x02
    const val PRODUCT_BIT_BUNDLE: Int = 0x03
}

enum class SteadiTier(
    val code: Int,
    val label: String,
    val priceHint: String,
    val exportMoveCeiling: Int
) {
    COMMUNITY_CORE(0, "Community Core", "$0", 3),
    UPGRADED(1, "Upgraded", "$8", 5),
    PREMIUM(2, "Premium", "$16", 10),
    PATRON(3, "Patron", "$28", 20);

    companion object {
        fun fromCode(code: Int): SteadiTier = entries.firstOrNull { it.code == code } ?: COMMUNITY_CORE
        fun fromName(name: String?): SteadiTier? =
            name?.let { n -> entries.firstOrNull { it.name.equals(n, ignoreCase = true) } }
    }
}

enum class SteadiCapability(
    val alwaysFreeSafetyCore: Boolean,
    val minimumTier: SteadiTier
) {
    // Non-negotiable $0 forever safety, autonomy, and accessibility capabilities
    FIVE_GUARDS(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    CUSTOM_EXERCISES(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    ROUTINE_BUILDER(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    ROUTINE_IMPORT(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    PIN_PT_TOGGLE(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    LOCAL_FULL_BACKUP(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    EMERGENCY_STOP(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    RED_MIGRAINE_FILTER(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),
    BASE_PIPER_TTS(alwaysFreeSafetyCore = true, minimumTier = SteadiTier.COMMUNITY_CORE),

    // Sleeper enhancement capabilities (unlocked while ENFORCEMENT_ENABLED == false)
    ENERGY_SCALING_ENGINE(alwaysFreeSafetyCore = false, minimumTier = SteadiTier.UPGRADED),
    SOMATRIX_AUTO_PROMPT(alwaysFreeSafetyCore = false, minimumTier = SteadiTier.UPGRADED),
    RECOVERY_TAPER_CYCLES(alwaysFreeSafetyCore = false, minimumTier = SteadiTier.PREMIUM),
    EXTRA_THEMES(alwaysFreeSafetyCore = false, minimumTier = SteadiTier.PREMIUM)
}

sealed interface LicenseVerificationResult {
    data class Valid(
        val prefix: String,
        val productMask: Int,
        val editionMask: Int,
        val tier: SteadiTier,
        val keyIdHex: String
    ) : LicenseVerificationResult

    data class Invalid(val reason: String) : LicenseVerificationResult
}

data class EntitlementSnapshot(
    val activeTier: SteadiTier,
    val enforcementEnabled: Boolean,
    val simulatedTier: SteadiTier? = null,
    val verifiedLicense: LicenseVerificationResult.Valid? = null
) {
    val exportMoveCeiling: Int
        get() = if (!enforcementEnabled) Int.MAX_VALUE else activeTier.exportMoveCeiling

    val displayExportCeiling: Int
        get() = activeTier.exportMoveCeiling

    fun isUnlocked(capability: SteadiCapability): Boolean {
        if (capability.alwaysFreeSafetyCore) return true
        if (!enforcementEnabled) return true
        return activeTier.code >= capability.minimumTier.code
    }

    fun canExportMoves(moveCount: Int): Boolean {
        if (!enforcementEnabled) return true
        return moveCount <= activeTier.exportMoveCeiling
    }
}

/**
 * Offline Ed25519 + Crockford Base32 license verifier and entitlement resolver.
 * Zero device fingerprinting, zero seat counters, zero network calls.
 *
 * Binary layout (72 bytes):
 * version (1B) | productMask (1B) | editionMask (1B) | tierCode (1B) | keyId (4B) | signature (64B)
 */
object SteadiEntitlementRegistry {
    private const val PAYLOAD_SIZE = 8
    private const val SIGNATURE_SIZE = 64
    private const val TOTAL_KEY_BYTES = PAYLOAD_SIZE + SIGNATURE_SIZE

    fun resolve(
        storedLicenseKey: String,
        simulatedTierName: String? = null,
        enforcementEnabled: Boolean = MonetisationGateConfig.ENFORCEMENT_ENABLED,
        publicKeyHex: String = MonetisationGateConfig.SHARED_ED25519_PUBLIC_KEY_HEX
    ): EntitlementSnapshot {
        val simulated = SteadiTier.fromName(simulatedTierName)
        val verified = storedLicenseKey
            .takeIf { it.isNotBlank() }
            ?.let { verifyLicenseKey(it, publicKeyHex) as? LicenseVerificationResult.Valid }

        val effectiveTier = simulated ?: verified?.tier ?: SteadiTier.COMMUNITY_CORE
        return EntitlementSnapshot(
            activeTier = effectiveTier,
            enforcementEnabled = enforcementEnabled,
            simulatedTier = simulated,
            verifiedLicense = verified
        )
    }

    fun parseLicenseEnvelope(rawKey: String): LicenseVerificationResult.Valid? {
        val normalized = rawKey.trim().uppercase()
        val prefix = when {
            normalized.startsWith("STDP-") -> "STDP"
            normalized.startsWith("ECOB-") -> "ECOB"
            else -> return null
        }
        val body = normalized.removePrefix("$prefix-").replace("-", "").replace(" ", "")
        val decoded = CrockfordBase32.decode(body) ?: return null
        if (decoded.size != TOTAL_KEY_BYTES) return null

        val version = decoded[0].toInt() and 0xFF
        val productMask = decoded[1].toInt() and 0xFF
        val editionMask = decoded[2].toInt() and 0xFF
        val tierCode = decoded[3].toInt() and 0xFF
        if (version != 1) return null
        if (productMask != MonetisationGateConfig.PRODUCT_BIT_STEADIPACE &&
            productMask != MonetisationGateConfig.PRODUCT_BIT_BUNDLE
        ) return null
        if (tierCode !in 0..3) return null

        val keyIdHex = decoded.copyOfRange(4, 8).joinToString("") { "%02X".format(it) }
        return LicenseVerificationResult.Valid(
            prefix = prefix,
            productMask = productMask,
            editionMask = editionMask,
            tier = SteadiTier.fromCode(tierCode),
            keyIdHex = keyIdHex
        )
    }

    fun verifyLicenseKey(
        rawKey: String,
        publicKeyHex: String = MonetisationGateConfig.SHARED_ED25519_PUBLIC_KEY_HEX
    ): LicenseVerificationResult {
        val normalized = rawKey.trim().uppercase()
        val prefix = when {
            normalized.startsWith("STDP-") -> "STDP"
            normalized.startsWith("ECOB-") -> "ECOB"
            else -> return LicenseVerificationResult.Invalid("Key must start with STDP- or ECOB-.")
        }
        val body = normalized.removePrefix("$prefix-").replace("-", "").replace(" ", "")
        val decoded = CrockfordBase32.decode(body)
            ?: return LicenseVerificationResult.Invalid("Invalid Crockford Base32 characters.")
        if (decoded.size != TOTAL_KEY_BYTES) {
            return LicenseVerificationResult.Invalid("Unexpected key length (${decoded.size} bytes).")
        }

        val version = decoded[0].toInt() and 0xFF
        val productMask = decoded[1].toInt() and 0xFF
        val editionMask = decoded[2].toInt() and 0xFF
        val tierCode = decoded[3].toInt() and 0xFF
        if (version != 1) return LicenseVerificationResult.Invalid("Unsupported license version $version.")
        if (productMask != MonetisationGateConfig.PRODUCT_BIT_STEADIPACE &&
            productMask != MonetisationGateConfig.PRODUCT_BIT_BUNDLE
        ) {
            return LicenseVerificationResult.Invalid("Key is not valid for SteadiPace.")
        }
        if (tierCode !in 0..3) return LicenseVerificationResult.Invalid("Unknown tier code.")

        val payload = decoded.copyOfRange(0, PAYLOAD_SIZE)
        val signature = decoded.copyOfRange(PAYLOAD_SIZE, TOTAL_KEY_BYTES)
        val pubBytes = hexToBytes(publicKeyHex)
            ?: return LicenseVerificationResult.Invalid("Public key configuration error.")
        if (!PureEd25519Verifier.verify(payload, signature, pubBytes)) {
            return LicenseVerificationResult.Invalid("Offline signature verification failed.")
        }

        val keyIdHex = decoded.copyOfRange(4, 8).joinToString("") { "%02X".format(it) }
        return LicenseVerificationResult.Valid(
            prefix = prefix,
            productMask = productMask,
            editionMask = editionMask,
            tier = SteadiTier.fromCode(tierCode),
            keyIdHex = keyIdHex
        )
    }

    private fun hexToBytes(hex: String): ByteArray? {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return null
        return runCatching {
            ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

/**
 * Pure Kotlin Crockford Base32 codec (supports I/L -> 1 and O -> 0 normalization).
 */
object CrockfordBase32 {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    fun encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                sb.append(ALPHABET[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            sb.append(ALPHABET[index])
        }
        return sb.toString()
    }

    fun decode(input: String): ByteArray? {
        val cleaned = input.trim().uppercase()
            .replace("-", "")
            .replace(" ", "")
            .replace('O', '0')
            .replace('I', '1')
            .replace('L', '1')
        if (cleaned.isEmpty()) return null
        val out = ArrayList<Byte>((cleaned.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        for (c in cleaned) {
            val idx = ALPHABET.indexOf(c)
            if (idx < 0) return null
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}

/**
 * Pure Kotlin RFC 8032 Ed25519 signature verifier compatible with Android minSdk 24+
 * without adding BouncyCastle/Tink APK weight.
 */
object PureEd25519Verifier {
    private val P = BigInteger.valueOf(2).pow(255).subtract(BigInteger.valueOf(19))
    private val L = BigInteger.valueOf(2).pow(252)
        .add(BigInteger("27742317777372353535851937790883648493"))
    private val D = BigInteger("-121665")
        .multiply(BigInteger("121666").modInverse(P)).mod(P)
    private val I = BigInteger.valueOf(2).modPow(P.subtract(BigInteger.ONE).divide(BigInteger.valueOf(4)), P)
    private val TWO = BigInteger.valueOf(2)
    private val BASE_Y = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P)
    private val BASE_POINT = recoverPoint(BASE_Y, false)!!

    private data class Point(val x: BigInteger, val y: BigInteger, val z: BigInteger, val t: BigInteger)

    private val NEUTRAL = Point(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)

    fun verify(message: ByteArray, signature: ByteArray, publicKey: ByteArray): Boolean {
        if (signature.size != 64 || publicKey.size != 32) return false
        return runCatching {
            val rBytes = signature.copyOfRange(0, 32)
            val sBytes = signature.copyOfRange(32, 64)
            val s = fromLittleEndian(sBytes)
            if (s.signum() < 0 || s >= L) return false

            val aPoint = decodePoint(publicKey) ?: return false
            val rPoint = decodePoint(rBytes) ?: return false

            val sha512 = MessageDigest.getInstance("SHA-512")
            sha512.update(rBytes)
            sha512.update(publicKey)
            sha512.update(message)
            val k = fromLittleEndian(sha512.digest()).mod(L)

            val lhs = scalarMul(BASE_POINT, s)
            val rhs = add(rPoint, scalarMul(aPoint, k))
            equal(lhs, rhs)
        }.getOrDefault(false)
    }

    private fun fromLittleEndian(bytes: ByteArray): BigInteger =
        BigInteger(1, bytes.reversedArray())

    private fun modP(v: BigInteger): BigInteger = v.mod(P)

    private fun decodePoint(enc: ByteArray): Point? {
        if (enc.size != 32) return null
        val copy = enc.copyOf()
        val sign = ((copy[31].toInt() and 0x80) != 0)
        copy[31] = (copy[31].toInt() and 0x7F).toByte()
        val y = fromLittleEndian(copy)
        if (y >= P) return null
        return recoverPoint(y, sign)
    }

    private fun recoverPoint(y: BigInteger, xSign: Boolean): Point? {
        val y2 = modP(y.multiply(y))
        val u = modP(y2.subtract(BigInteger.ONE))
        val v = modP(D.multiply(y2).add(BigInteger.ONE))
        val v3 = modP(v.multiply(v).multiply(v))
        val v7 = modP(v3.multiply(v3).multiply(v))
        val exp = P.subtract(BigInteger.valueOf(5)).divide(BigInteger.valueOf(8))
        var x = modP(u.multiply(v3).multiply(u.multiply(v7).modPow(exp, P)))
        val check = modP(v.multiply(x).multiply(x))
        if (check != u) {
            if (check == modP(u.negate())) {
                x = modP(x.multiply(I))
            } else {
                return null
            }
        }
        if (x == BigInteger.ZERO && xSign) return null
        if (x.testBit(0) != xSign) x = modP(P.subtract(x))
        return Point(x, y, BigInteger.ONE, modP(x.multiply(y)))
    }

    private fun add(p1: Point, p2: Point): Point {
        val a = modP(p1.y.subtract(p1.x).multiply(p2.y.subtract(p2.x)))
        val b = modP(p1.y.add(p1.x).multiply(p2.y.add(p2.x)))
        val c = modP(TWO.multiply(D).multiply(p1.t).multiply(p2.t))
        val d = modP(TWO.multiply(p1.z).multiply(p2.z))
        val e = modP(b.subtract(a))
        val f = modP(d.subtract(c))
        val g = modP(d.add(c))
        val h = modP(b.add(a))
        return Point(modP(e.multiply(f)), modP(g.multiply(h)), modP(f.multiply(g)), modP(e.multiply(h)))
    }

    private fun scalarMul(point: Point, scalar: BigInteger): Point {
        var result = NEUTRAL
        var addend = point
        var k = scalar
        while (k.signum() > 0) {
            if (k.testBit(0)) result = add(result, addend)
            addend = add(addend, addend)
            k = k.shiftRight(1)
        }
        return result
    }

    private fun equal(p1: Point, p2: Point): Boolean {
        val xEq = modP(p1.x.multiply(p2.z)) == modP(p2.x.multiply(p1.z))
        val yEq = modP(p1.y.multiply(p2.z)) == modP(p2.y.multiply(p1.z))
        return xEq && yEq
    }
}
