package dev.lowtide.permission.health

import dev.lowtide.permission.Permission
import dev.lowtide.permission.PermissionHandler
import dev.lowtide.permission.PermissionModuleApi

/**
 * The Health permission, as the app asks for it: a set of data types to read and a set to write.
 *
 * A class rather than an object because neither platform has one blanket health grant: the user
 * chooses per data type, so the permission an app asks for is the set it uses. Values compare by
 * the two sets, and an instance with both sets empty is a programming error (the constructor
 * throws): Health Connect and HealthKit both have nothing to ask for in that case. The handler is
 * built once per instance, so keep the instance in a `val` and reuse it instead of constructing
 * one per composition or per request.
 *
 * Android: the Health Connect permissions are framework permissions from Android 14 (API 34), so
 * they go through the normal dialog as `android.permission.health.READ_…` and `…WRITE_…` for each
 * requested type, and every one of them must be declared in the app's manifest; a missing
 * declaration makes `PermissionController.request` throw. Below API 34 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]: the Health Connect APK that older Android
 * versions need is a separate client library this module does not support. Health Connect only
 * closes its request screen with no dialog unless the app also has an activity (or alias) exported
 * with the action `android.intent.action.VIEW_PERMISSION_USAGE`, the category
 * `android.intent.category.HEALTH_PERMISSIONS` and the permission
 * `android.permission.START_VIEW_PERMISSION_USAGE` — the screen that explains the app's use of
 * health data (measured on an API 37 emulator; the sample's manifest shows one). A partial grant
 * reads [dev.lowtide.permission.PermissionStatus.Limited] with
 * [dev.lowtide.permission.LimitedReason.PartialHealthData].
 *
 * iOS: the same types through HealthKit, requested with `requestAuthorizationToShareTypes` and
 * read with `getRequestStatusForAuthorizationToShareTypes`. Types HealthKit has no counterpart for
 * are dropped, and a request left with nothing is
 * [dev.lowtide.permission.PermissionStatus.Unavailable]. iOS never reveals a read refusal: a
 * denied read type still reads as authorized and simply returns no samples, so only write access
 * (`HKAuthorizationStatusSharingAuthorized`) distinguishes granted, limited and permanently denied
 * here. Clinical records (`MedicalData*`) are read-only, so a write request for them is dropped.
 * The app declares `NSHealthShareUsageDescription` when it reads anything,
 * `NSHealthUpdateUsageDescription` when it writes anything, and
 * `NSHealthClinicalHealthRecordsShareUsageDescription` when it reads clinical records; a missing
 * key makes `PermissionController.request` throw.
 *
 * The app must also enable the HealthKit capability in Xcode, which adds the entitlement
 * `com.apple.developer.healthkit` to its signature. Reading clinical records needs
 * `com.apple.developer.healthkit.access` containing `health-records`, and background delivery (see
 * [HealthBackgroundPermission]) needs `com.apple.developer.healthkit.background-delivery`.
 */
public class HealthPermission(
    public val read: Set<HealthDataType>,
    public val write: Set<HealthDataType> = emptySet(),
) : Permission {

    init {
        require(read.isNotEmpty() || write.isNotEmpty()) {
            "HealthPermission needs at least one read or write data type: neither platform has a " +
                "blanket health permission."
        }
    }

    @PermissionModuleApi
    override val handler: PermissionHandler = healthHandler(read, write)

    override fun equals(other: Any?): Boolean =
        other is HealthPermission && other.read == read && other.write == write

    override fun hashCode(): Int = 31 * read.hashCode() + write.hashCode()

    override fun toString(): String = "HealthPermission(read=$read, write=$write)"
}

/**
 * Reading health data in the background, as the app asks for it.
 *
 * Android 14 (API 34) and later: `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND`, a
 * runtime permission the app must declare in its manifest. Below API 34 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * iOS: [dev.lowtide.permission.PermissionStatus.Granted]. HealthKit has no separate prompt for
 * background delivery: `HKHealthStore.enableBackgroundDelivery(for:)` simply starts delivering
 * updates for types the app may already read. The capability needs the entitlement
 * `com.apple.developer.healthkit.background-delivery`, and the regular read purpose strings.
 */
public object HealthBackgroundPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = healthBackgroundHandler()
}

/**
 * Reading health data older than 30 days, as the app asks for it.
 *
 * Android 14 (API 34) and later: `android.permission.health.READ_HEALTH_DATA_HISTORY`, a runtime
 * permission the app must declare in its manifest. Without it an app reads only the last 30 days of
 * data written by other apps. Below API 34 the status is
 * [dev.lowtide.permission.PermissionStatus.Unavailable].
 *
 * iOS: [dev.lowtide.permission.PermissionStatus.Granted]. HealthKit has no 30-day read limit and
 * no permission for history, so there is nothing to ask for.
 */
public object HealthHistoryPermission : Permission {

    @PermissionModuleApi
    override val handler: PermissionHandler = healthHistoryHandler()
}

/**
 * A Health Connect data type, as [HealthPermission] names it.
 *
 * One entry per data type on API 37, named after the data it holds rather than its permission:
 * `Steps` stands for `READ_STEPS` and `WRITE_STEPS`. The Android permission suffix is internal, so
 * the mapping can differ from the entry name where Health Connect does (exercise routes are
 * `READ_EXERCISE_ROUTES` but `WRITE_EXERCISE_ROUTE`, and every medical data read maps to the one
 * `WRITE_MEDICAL_DATA`). A suffix the platform does not have in that direction contributes no
 * permission.
 *
 * HealthKit does not cover every type. The iOS mapping is internal and returns the
 * `HKObjectType`s a request has to name — several for one type where HealthKit splits it (blood
 * pressure, total energy) and none where it has no counterpart; such a type is dropped from the
 * iOS request.
 */
public enum class HealthDataType(
    internal val androidReadSuffix: String?,
    internal val androidWriteSuffix: String? = androidReadSuffix,
) {

    // Activity and fitness.

    /** Steps taken. HealthKit: step count. */
    Steps("STEPS"),

    /** Distance walked or run. HealthKit: distance walking and running. */
    Distance("DISTANCE"),

    /** Floors climbed. HealthKit: flights climbed. */
    FloorsClimbed("FLOORS_CLIMBED"),

    /** Elevation gained. HealthKit has no counterpart. */
    ElevationGained("ELEVATION_GAINED"),

    /** Active energy burned. HealthKit: active energy burned. */
    ActiveEnergyBurned("ACTIVE_CALORIES_BURNED"),

    /** Total energy burned, active plus basal. HealthKit: active and basal energy burned. */
    TotalCaloriesBurned("TOTAL_CALORIES_BURNED"),

    /** Basal metabolic rate. HealthKit has no counterpart. */
    BasalMetabolicRate("BASAL_METABOLIC_RATE"),

    /** Activity intensity (metabolic-equivalent minutes). HealthKit has no counterpart. */
    ActivityIntensity("ACTIVITY_INTENSITY"),

    /** Workout sessions. HealthKit: workout type. */
    Exercise("EXERCISE"),

    /**
     * Routes of exercise sessions. Health Connect spells the write suffix `EXERCISE_ROUTE`,
     * singular; HealthKit grants routes with the workout and has no separate type to request.
     */
    ExerciseRoutes("EXERCISE_ROUTES", "EXERCISE_ROUTE"),

    /** Planned workouts and training. HealthKit has no counterpart. */
    PlannedExercise("PLANNED_EXERCISE"),

    /** Power output during exercise. HealthKit: running and cycling power. */
    Power("POWER"),

    /** Speed during exercise. HealthKit has no single counterpart. */
    Speed("SPEED"),

    /** VO2 max. HealthKit: VO2 max. */
    Vo2Max("VO"),

    /** Wheelchair pushes. HealthKit: push count. */
    WheelchairPushes("WHEELCHAIR_PUSHES"),

    // Body measurements and vitals.

    /** Height. HealthKit: height. */
    Height("HEIGHT"),

    /** Body weight. HealthKit: body mass. */
    Weight("WEIGHT"),

    /** Body fat percentage. HealthKit: body fat percentage. */
    BodyFat("BODY_FAT"),

    /** Lean body mass. HealthKit: lean body mass. */
    LeanBodyMass("LEAN_BODY_MASS"),

    /** Bone mass. HealthKit has no counterpart. */
    BoneMass("BONE_MASS"),

    /** Body water mass. HealthKit has no counterpart. */
    BodyWaterMass("BODY_WATER_MASS"),

    /** Heart rate. HealthKit: heart rate. */
    HeartRate("HEART_RATE"),

    /** Resting heart rate. HealthKit: resting heart rate. */
    RestingHeartRate("RESTING_HEART_RATE"),

    /** Heart rate variability. HealthKit: heart rate variability (SDNN). */
    HeartRateVariability("HEART_RATE_VARIABILITY"),

    /**
     * Blood pressure. HealthKit splits it into the systolic and diastolic quantity types; the
     * correlation type itself cannot be authorized.
     */
    BloodPressure("BLOOD_PRESSURE"),

    /** Blood glucose. HealthKit: blood glucose. */
    BloodGlucose("BLOOD_GLUCOSE"),

    /** Blood oxygen saturation. HealthKit: oxygen saturation. */
    OxygenSaturation("OXYGEN_SATURATION"),

    /** Body temperature. HealthKit: body temperature. */
    BodyTemperature("BODY_TEMPERATURE"),

    /** Basal body temperature. HealthKit: basal body temperature. */
    BasalBodyTemperature("BASAL_BODY_TEMPERATURE"),

    /** Skin temperature. HealthKit has no counterpart. */
    SkinTemperature("SKIN_TEMPERATURE"),

    /** Respiratory rate. HealthKit: respiratory rate. */
    RespiratoryRate("RESPIRATORY_RATE"),

    // Nutrition and hydration.

    /** Water intake. HealthKit: dietary water. */
    Hydration("HYDRATION"),

    /**
     * Nutrition, energy and nutrients. HealthKit: dietary energy consumed; its other dietary
     * types are separate and are not requested here.
     */
    Nutrition("NUTRITION"),

    /** Alcohol consumption. HealthKit: number of alcoholic beverages. */
    AlcoholConsumption("ALCOHOL_CONSUMPTION"),

    /** Nicotine intake. HealthKit has no counterpart. */
    NicotineIntake("NICOTINE_INTAKE"),

    // Sleep and mindfulness.

    /** Sleep sessions. HealthKit: sleep analysis category. */
    Sleep("SLEEP"),

    /** Mindfulness sessions. HealthKit: mindful session category. */
    Mindfulness("MINDFULNESS"),

    // Reproductive health.

    /** Menstrual flow. HealthKit: menstrual flow category. */
    Menstruation("MENSTRUATION"),

    /** Intermenstrual bleeding. HealthKit: intermenstrual bleeding category. */
    IntermenstrualBleeding("INTERMENSTRUAL_BLEEDING"),

    /** Cervical mucus. HealthKit: cervical mucus quality category. */
    CervicalMucus("CERVICAL_MUCUS"),

    /** Menstrual cycle phase. HealthKit has no counterpart. */
    MenstrualCyclePhase("MENSTRUAL_CYCLE_PHASE"),

    /** Ovulation test result. HealthKit: ovulation test result category. */
    OvulationTest("OVULATION_TEST"),

    /** Sexual activity. HealthKit: sexual activity category. */
    SexualActivity("SEXUAL_ACTIVITY"),

    // Symptoms. HealthKit has a symptom category for most, not all, of these.

    /** Abdominal pain. HealthKit: abdominal cramps. */
    SymptomAbdominalPain("SYMPTOM_ABDOMINAL_PAIN"),

    /** Acne. HealthKit: acne. */
    SymptomAcne("SYMPTOM_ACNE"),

    /** Back pain. HealthKit has only lower back pain. */
    SymptomBackPain("SYMPTOM_BACK_PAIN"),

    /** Bloating. HealthKit: bloating. */
    SymptomBloating("SYMPTOM_BLOATING"),

    /** Brain fog. HealthKit has no counterpart. */
    SymptomBrainFog("SYMPTOM_BRAIN_FOG"),

    /** Breast tenderness. HealthKit: breast pain. */
    SymptomBreastTenderness("SYMPTOM_BREAST_TENDERNESS"),

    /** Brittle nails. HealthKit has no counterpart. */
    SymptomBrittleNails("SYMPTOM_BRITTLE_NAILS"),

    /** Burning mouth. HealthKit has no counterpart. */
    SymptomBurningMouth("SYMPTOM_BURNING_MOUTH"),

    /** Chest pain. HealthKit: chest tightness or pain. */
    SymptomChestPain("SYMPTOM_CHEST_PAIN"),

    /** Chest tightness. HealthKit: chest tightness or pain. */
    SymptomChestTightness("SYMPTOM_CHEST_TIGHTNESS"),

    /** Chills. HealthKit: chills. */
    SymptomChills("SYMPTOM_CHILLS"),

    /** Constipation. HealthKit: constipation. */
    SymptomConstipation("SYMPTOM_CONSTIPATION"),

    /** Cough. HealthKit: coughing. */
    SymptomCough("SYMPTOM_COUGH"),

    /** Cramps. HealthKit: abdominal cramps. */
    SymptomCramps("SYMPTOM_CRAMPS"),

    /** Cravings. HealthKit: appetite changes. */
    SymptomCravings("SYMPTOM_CRAVINGS"),

    /** Dehydration. HealthKit has no counterpart. */
    SymptomDehydration("SYMPTOM_DEHYDRATION"),

    /** Diarrhea. HealthKit: diarrhea. */
    SymptomDiarrhea("SYMPTOM_DIARRHEA"),

    /** Difficulty swallowing. HealthKit has no counterpart. */
    SymptomDifficultySwallowing("SYMPTOM_DIFFICULTY_SWALLOWING"),

    /** Dizziness. HealthKit: dizziness. */
    SymptomDizziness("SYMPTOM_DIZZINESS"),

    /** Dry skin. HealthKit: dry skin. */
    SymptomDrySkin("SYMPTOM_DRY_SKIN"),

    /** Earache. HealthKit has no counterpart. */
    SymptomEaraches("SYMPTOM_EARACHES"),

    /** Fatigue. HealthKit: fatigue. */
    SymptomFatigue("SYMPTOM_FATIGUE"),

    /** Fever. HealthKit: fever. */
    SymptomFever("SYMPTOM_FEVER"),

    /** Generalized body ache. HealthKit: generalized body ache. */
    SymptomGeneralizedBodyAche("SYMPTOM_GENERALIZED_BODY_ACHE"),

    /** Hair loss. HealthKit: hair loss. */
    SymptomHairLoss("SYMPTOM_HAIR_LOSS"),

    /** Headache. HealthKit: headache. */
    SymptomHeadache("SYMPTOM_HEADACHE"),

    /** Heartburn. HealthKit: heartburn. */
    SymptomHeartburn("SYMPTOM_HEARTBURN"),

    /** Heart palpitations. HealthKit: rapid pounding or fluttering heartbeat. */
    SymptomHeartPalpitations("SYMPTOM_HEART_PALPITATIONS"),

    /** Hot flashes. HealthKit: hot flashes. */
    SymptomHotFlashes("SYMPTOM_HOT_FLASHES"),

    /** Insomnia. HealthKit has no counterpart. */
    SymptomInsomnia("SYMPTOM_INSOMNIA"),

    /** Joint pain. HealthKit has no counterpart. */
    SymptomJointPain("SYMPTOM_JOINT_PAIN"),

    /** Joint stiffness. HealthKit has no counterpart. */
    SymptomJointStiffness("SYMPTOM_JOINT_STIFFNESS"),

    /** Loss of appetite. HealthKit: appetite changes. */
    SymptomLossOfAppetite("SYMPTOM_LOSS_OF_APPETITE"),

    /** Loss of consciousness. HealthKit: fainting. */
    SymptomLossOfConsciousness("SYMPTOM_LOSS_OF_CONSCIOUSNESS"),

    /** Lower back pain. HealthKit: lower back pain. */
    SymptomLowerBackPain("SYMPTOM_LOWER_BACK_PAIN"),

    /** Memory lapse. HealthKit: memory lapse. */
    SymptomMemoryLapse("SYMPTOM_MEMORY_LAPSE"),

    /** Mood change. HealthKit: mood changes. */
    SymptomMoodChange("SYMPTOM_MOOD_CHANGE"),

    /** Muscle pain. HealthKit has no counterpart. */
    SymptomMusclePain("SYMPTOM_MUSCLE_PAIN"),

    /** Nausea. HealthKit: nausea. */
    SymptomNausea("SYMPTOM_NAUSEA"),

    /** Night sweats. HealthKit: night sweats. */
    SymptomNightSweats("SYMPTOM_NIGHT_SWEATS"),

    /** Pelvic pain. HealthKit: pelvic pain. */
    SymptomPelvicPain("SYMPTOM_PELVIC_PAIN"),

    /** Rapid, pounding or fluttering heartbeat. HealthKit: same symptom category. */
    SymptomRapidPoundingOrFlutteringHeartbeat("SYMPTOM_RAPID_POUNDING_OR_FLUTTERING_HEARTBEAT"),

    /** Reduced capacity for exercise. HealthKit has no counterpart. */
    SymptomReducedCapacityForExercise("SYMPTOM_REDUCED_CAPACITY_FOR_EXERCISE"),

    /** Runny nose. HealthKit: runny nose. */
    SymptomRunnyNose("SYMPTOM_RUNNY_NOSE"),

    /** Shortness of breath. HealthKit: shortness of breath. */
    SymptomShortnessOfBreath("SYMPTOM_SHORTNESS_OF_BREATH"),

    /** Skipped heartbeat. HealthKit: skipped heartbeat. */
    SymptomSkippedHeartbeat("SYMPTOM_SKIPPED_HEARTBEAT"),

    /** Sleepiness. HealthKit has no counterpart. */
    SymptomSleepiness("SYMPTOM_SLEEPINESS"),

    /** Sleep changes. HealthKit: sleep changes. */
    SymptomSleepChanges("SYMPTOM_SLEEP_CHANGES"),

    /** Sneezing. HealthKit has no counterpart. */
    SymptomSneezing("SYMPTOM_SNEEZING"),

    /** Snoring. HealthKit has no counterpart. */
    SymptomSnore("SYMPTOM_SNORE"),

    /** Sore throat. HealthKit: sore throat. */
    SymptomSoreThroat("SYMPTOM_SORE_THROAT"),

    /** Stomach ache. HealthKit: abdominal cramps. */
    SymptomStomachAche("SYMPTOM_STOMACH_ACHE"),

    /** Stuffy nose. HealthKit: sinus congestion. */
    SymptomStuffyNose("SYMPTOM_STUFFY_NOSE"),

    /** Unexplained weight changes. HealthKit has no counterpart. */
    SymptomUnexplainedWeightChanges("SYMPTOM_UNEXPLAINED_WEIGHT_CHANGES"),

    /** Vaginal dryness. HealthKit: vaginal dryness. */
    SymptomVaginalDryness("SYMPTOM_VAGINAL_DRYNESS"),

    /** Vaginal itchiness. HealthKit has no counterpart. */
    SymptomVaginalItchiness("SYMPTOM_VAGINAL_ITCHINESS"),

    /** Vomiting. HealthKit: vomiting. */
    SymptomVomiting("SYMPTOM_VOMITING"),

    /** Water retention. HealthKit has no counterpart. */
    SymptomWaterRetention("SYMPTOM_WATER_RETENTION"),

    /** Wheezing. HealthKit: wheezing. */
    SymptomWheezing("SYMPTOM_WHEEZING"),

    // Medical records. Health Connect names the write side once, WRITE_MEDICAL_DATA.

    /** Allergies and intolerances. HealthKit: allergy clinical record. */
    MedicalDataAllergiesIntolerances("MEDICAL_DATA_ALLERGIES_INTOLERANCES", "MEDICAL_DATA"),

    /** Conditions. HealthKit: condition clinical record. */
    MedicalDataConditions("MEDICAL_DATA_CONDITIONS", "MEDICAL_DATA"),

    /** Laboratory results. HealthKit: lab result clinical record. */
    MedicalDataLaboratoryResults("MEDICAL_DATA_LABORATORY_RESULTS", "MEDICAL_DATA"),

    /** Medications. HealthKit: medication clinical record. */
    MedicalDataMedications("MEDICAL_DATA_MEDICATIONS", "MEDICAL_DATA"),

    /** Personal details. HealthKit has no clinical record type. */
    MedicalDataPersonalDetails("MEDICAL_DATA_PERSONAL_DETAILS", "MEDICAL_DATA"),

    /** Practitioner details. HealthKit has no clinical record type. */
    MedicalDataPractitionerDetails("MEDICAL_DATA_PRACTITIONER_DETAILS", "MEDICAL_DATA"),

    /** Pregnancy. HealthKit has no clinical record type. */
    MedicalDataPregnancy("MEDICAL_DATA_PREGNANCY", "MEDICAL_DATA"),

    /** Procedures. HealthKit: procedure clinical record. */
    MedicalDataProcedures("MEDICAL_DATA_PROCEDURES", "MEDICAL_DATA"),

    /** Social history. HealthKit has no clinical record type. */
    MedicalDataSocialHistory("MEDICAL_DATA_SOCIAL_HISTORY", "MEDICAL_DATA"),

    /** Vaccinations. HealthKit: immunization clinical record. */
    MedicalDataVaccines("MEDICAL_DATA_VACCINES", "MEDICAL_DATA"),

    /** Visits. HealthKit has no clinical record type. */
    MedicalDataVisits("MEDICAL_DATA_VISITS", "MEDICAL_DATA"),

    /** Vital signs. HealthKit: vital sign clinical record. */
    MedicalDataVitalSigns("MEDICAL_DATA_VITAL_SIGNS", "MEDICAL_DATA"),
}

/**
 * The platform implementation of [HealthPermission].
 *
 * An `expect` function rather than an `expect object`, because `expect`/`actual` on classes and
 * objects is still a beta feature, and because the handler needs the requested type sets.
 */
internal expect fun healthHandler(
    read: Set<HealthDataType>,
    write: Set<HealthDataType>,
): PermissionHandler

/** The platform implementation of [HealthBackgroundPermission]. */
internal expect fun healthBackgroundHandler(): PermissionHandler

/** The platform implementation of [HealthHistoryPermission]. */
internal expect fun healthHistoryHandler(): PermissionHandler
