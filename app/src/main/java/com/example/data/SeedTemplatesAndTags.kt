package com.example.data

object SeedTemplatesAndTags {

    fun defaultTags(): List<CustomTagEntity> = listOf(
        CustomTagEntity(label = "Dizziness", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Pain Spike", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Fatigue", category = "Energy", isPreset = true),
        CustomTagEntity(label = "High Heart Rate", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Brain Fog", category = "Energy", isPreset = true),
        CustomTagEntity(label = "Short of Breath", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Nausea", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Joint Sublux / Ache", category = "Symptom", isPreset = true),
        CustomTagEntity(label = "Interrupted", category = "Environment", isPreset = true),
        CustomTagEntity(label = "Just Checking In", category = "Energy", isPreset = true),
        CustomTagEntity(label = "Walking", category = "Sport", isPreset = true),
        CustomTagEntity(label = "Swimming", category = "Sport", isPreset = true),
        CustomTagEntity(label = "Walking Up Stairs", category = "Sport", isPreset = true),
        CustomTagEntity(label = "Lifting Weight", category = "Sport", isPreset = true),
        CustomTagEntity(label = "Sex / Intimacy", category = "Sport", isPreset = true)
    )

    fun defaultRoutines(exercises: List<ExerciseEntity>): List<RoutineEntity> {
        fun idOf(title: String): Long? = exercises.firstOrNull { it.title == title }?.id
        fun encode(vararg pairs: Pair<String, Int>): String {
            val steps = pairs.mapNotNull { (title, sec) ->
                idOf(title)?.let { RoutineStep(it, sec) }
            }
            return RoutineEntity.encodeSteps(steps)
        }

        return listOf(
            RoutineEntity(
                name = "60s Zero-Spoon Reset",
                description = "Ultra-short breathing and circulation cue for the hardest days.",
                targetEnergy = 1,
                stepsEncoded = encode(
                    "Sigh of Relief Breathing" to 30,
                    "Ankle Pumps (Circulation)" to 30
                ),
                propSummary = "No props needed · stay under the blanket",
                isCurated = true,
                isFavorite = true,
                isMicroReset = true
            ),
            RoutineEntity(
                name = "Low-Spoon Flare Relief",
                description = "Pure supine stillness, light breath, and supported joint relief.",
                targetEnergy = 1,
                stepsEncoded = encode(
                    "Belly Hand Breathing" to 60,
                    "Supine Constructive Rest" to 60,
                    "Neck-Back Softening Breath" to 45,
                    "Wall-Free Legs Up Pillow" to 75,
                    "Progressive Body Melt" to 60
                ),
                propSummary = "1–2 pillows under calves · blanket optional",
                isCurated = true,
                isFavorite = true
            ),
            RoutineEntity(
                name = "Morning Bed Wake-Up",
                description = "Gentle circulation and full-body opening before standing up.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Ankle Pumps (Circulation)" to 45,
                    "Wrist & Finger Blossom" to 45,
                    "Full-Body Morning Yawn" to 40,
                    "Micro Windshield Wipers" to 60,
                    "Gentle Calf & Heel Reach" to 50,
                    "Slow Ankle Circles" to 45
                ),
                propSummary = "Soft head pillow · stay horizontal",
                isCurated = true
            ),
            RoutineEntity(
                name = "POTS Supine Circulation",
                description = "Flat-on-back pacing designed for orthostatic days without upright strain.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Ankle Pumps (Circulation)" to 60,
                    "Heel Slides in Bed" to 60,
                    "Supine Knee Fall-Outs" to 60,
                    "Coherent 5-5 Bed Breath" to 60,
                    "Wall-Free Legs Up Pillow" to 90
                ),
                propSummary = "2 stacked pillows under calves",
                isCurated = true
            ),
            RoutineEntity(
                name = "Hip & Lower Back Ease",
                description = "Decompress a sore lumbar spine and tight hips with zero standing.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Subtle Pelvic Tilt" to 60,
                    "Supported Reclined Butterfly" to 75,
                    "Pelvic Clock Micro-Circles" to 60,
                    "Single Knee to Chest" to 60,
                    "Supine Constructive Rest" to 60
                ),
                propSummary = "2 pillows under knees for Butterfly",
                isCurated = true
            ),
            RoutineEntity(
                name = "Neck & Jaw Release",
                description = "Soften upper-trap tension, clenched jaw, and tight shoulder blades.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Neck-Back Softening Breath" to 45,
                    "Supine Chin Nod (Tiny)" to 45,
                    "Shoulder Rolls in Bed" to 45,
                    "Supine Scapula Glides" to 50,
                    "Cross-Body Shoulder Hug" to 60,
                    "Sigh of Relief Breathing" to 45
                ),
                propSummary = "Low contoured pillow or rolled towel",
                isCurated = true
            ),
            RoutineEntity(
                name = "Evening Unwind",
                description = "Long-exhale bed yoga and restorative melt for calmer sleep.",
                targetEnergy = 1,
                stepsEncoded = encode(
                    "4-6 Extended Exhale" to 60,
                    "Supine Banana Side Bend" to 70,
                    "Ribcage Side Expansion" to 60,
                    "Cross-Body Shoulder Hug" to 60,
                    "Progressive Body Melt" to 90
                ),
                propSummary = "Eye mask optional · cozy blanket",
                isCurated = true
            ),
            RoutineEntity(
                name = "Steady Bed Pilates",
                description = "Low-impact core and glute awakening for higher-battery days.",
                targetEnergy = 4,
                stepsEncoded = encode(
                    "Ribcage Side Expansion" to 50,
                    "Subtle Pelvic Tilt" to 50,
                    "Heel Slides in Bed" to 60,
                    "Supine Knee Fall-Outs" to 60,
                    "Gentle Bridge Hover" to 60,
                    "Dead Bug Single Tap" to 60,
                    "Supine Constructive Rest" to 60
                ),
                propSummary = "Low/no head pillow for bridge",
                isCurated = true
            ),
            RoutineEntity(
                name = "Wheelchair Circulation & Vagal Tone",
                description = "Seated down-regulation, scapular decompression, and calf circulation for wheelchair users.",
                targetEnergy = 1,
                stepsEncoded = encode(
                    "Wheelchair Diaphragmatic Breath" to 60,
                    "Wheelchair Scapula Glides" to 50,
                    "Wheelchair Ankle Pumps & Toe Flexes" to 45,
                    "Seated Forearm Nerve Glides" to 50,
                    "Wheelchair Torso Pendulum Sways" to 60
                ),
                propSummary = "Wheelchair with armrests · wheel locks engaged",
                isCurated = true
            ),
            RoutineEntity(
                name = "Seated Spinal Ease & Decompress",
                description = "Gentle chair-seated mobility, chest opening, and hip crease release without floor descent.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Chair Seated Torso Spirals" to 50,
                    "Chair Seated Cat-Cow" to 60,
                    "Chair Seated Eagle Arm Hug" to 60,
                    "Chair Seated Psoas Softener" to 50,
                    "Belly Hand Breathing" to 60
                ),
                propSummary = "Firm sturdy chair with backrest",
                isCurated = true
            ),
            RoutineEntity(
                name = "Seated Joint-Safe Core Stability",
                description = "PT-guided deep core bracing and isometric quadriceps activation in an upright chair.",
                targetEnergy = 3,
                stepsEncoded = encode(
                    "Wheelchair Isometric Core Bracing" to 45,
                    "Chair Supported Hamstring Reach" to 50,
                    "Seated Single Leg Extension Hover" to 45,
                    "Chair Seated Cat-Cow" to 60,
                    "4-6 Extended Exhale" to 60
                ),
                propSummary = "Firm chair with arm or back support",
                isCurated = true
            ),
            RoutineEntity(
                name = "Floor Mat Restorative Unwind",
                description = "Deep somatic release, supported child's pose, and 90-90 leg elevation on carpet or mat.",
                targetEnergy = 2,
                stepsEncoded = encode(
                    "Floor Supported Child's Pose" to 75,
                    "Prone Sphinx Chest Open" to 60,
                    "Floor Side-Lying Book Openings" to 60,
                    "Quadruped Cat-Cow Wave" to 60,
                    "Floor Supine 90-90 Rest" to 90
                ),
                propSummary = "Yoga mat or soft carpet · bolster or 2 pillows",
                isCurated = true
            )
        )
    }
}
