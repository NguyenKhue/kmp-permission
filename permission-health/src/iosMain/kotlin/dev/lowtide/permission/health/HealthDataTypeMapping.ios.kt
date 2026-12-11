@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.lowtide.permission.health

import platform.HealthKit.HKCategoryType
import platform.HealthKit.HKCategoryTypeIdentifierAbdominalCramps
import platform.HealthKit.HKCategoryTypeIdentifierAcne
import platform.HealthKit.HKCategoryTypeIdentifierAppetiteChanges
import platform.HealthKit.HKCategoryTypeIdentifierBloating
import platform.HealthKit.HKCategoryTypeIdentifierBreastPain
import platform.HealthKit.HKCategoryTypeIdentifierCervicalMucusQuality
import platform.HealthKit.HKCategoryTypeIdentifierChestTightnessOrPain
import platform.HealthKit.HKCategoryTypeIdentifierChills
import platform.HealthKit.HKCategoryTypeIdentifierConstipation
import platform.HealthKit.HKCategoryTypeIdentifierCoughing
import platform.HealthKit.HKCategoryTypeIdentifierDiarrhea
import platform.HealthKit.HKCategoryTypeIdentifierDizziness
import platform.HealthKit.HKCategoryTypeIdentifierDrySkin
import platform.HealthKit.HKCategoryTypeIdentifierFainting
import platform.HealthKit.HKCategoryTypeIdentifierFatigue
import platform.HealthKit.HKCategoryTypeIdentifierFever
import platform.HealthKit.HKCategoryTypeIdentifierGeneralizedBodyAche
import platform.HealthKit.HKCategoryTypeIdentifierHairLoss
import platform.HealthKit.HKCategoryTypeIdentifierHeadache
import platform.HealthKit.HKCategoryTypeIdentifierHeartburn
import platform.HealthKit.HKCategoryTypeIdentifierHotFlashes
import platform.HealthKit.HKCategoryTypeIdentifierIntermenstrualBleeding
import platform.HealthKit.HKCategoryTypeIdentifierLowerBackPain
import platform.HealthKit.HKCategoryTypeIdentifierMemoryLapse
import platform.HealthKit.HKCategoryTypeIdentifierMenstrualFlow
import platform.HealthKit.HKCategoryTypeIdentifierMindfulSession
import platform.HealthKit.HKCategoryTypeIdentifierMoodChanges
import platform.HealthKit.HKCategoryTypeIdentifierNausea
import platform.HealthKit.HKCategoryTypeIdentifierNightSweats
import platform.HealthKit.HKCategoryTypeIdentifierOvulationTestResult
import platform.HealthKit.HKCategoryTypeIdentifierPelvicPain
import platform.HealthKit.HKCategoryTypeIdentifierRapidPoundingOrFlutteringHeartbeat
import platform.HealthKit.HKCategoryTypeIdentifierRunnyNose
import platform.HealthKit.HKCategoryTypeIdentifierSexualActivity
import platform.HealthKit.HKCategoryTypeIdentifierShortnessOfBreath
import platform.HealthKit.HKCategoryTypeIdentifierSinusCongestion
import platform.HealthKit.HKCategoryTypeIdentifierSkippedHeartbeat
import platform.HealthKit.HKCategoryTypeIdentifierSleepAnalysis
import platform.HealthKit.HKCategoryTypeIdentifierSleepChanges
import platform.HealthKit.HKCategoryTypeIdentifierSoreThroat
import platform.HealthKit.HKCategoryTypeIdentifierVaginalDryness
import platform.HealthKit.HKCategoryTypeIdentifierVomiting
import platform.HealthKit.HKCategoryTypeIdentifierWheezing
import platform.HealthKit.HKClinicalTypeIdentifierAllergyRecord
import platform.HealthKit.HKClinicalTypeIdentifierConditionRecord
import platform.HealthKit.HKClinicalTypeIdentifierImmunizationRecord
import platform.HealthKit.HKClinicalTypeIdentifierLabResultRecord
import platform.HealthKit.HKClinicalTypeIdentifierMedicationRecord
import platform.HealthKit.HKClinicalTypeIdentifierProcedureRecord
import platform.HealthKit.HKClinicalTypeIdentifierVitalSignRecord
import platform.HealthKit.HKObjectType
import platform.HealthKit.HKQuantityType
import platform.HealthKit.HKQuantityTypeIdentifierActiveEnergyBurned
import platform.HealthKit.HKQuantityTypeIdentifierBasalBodyTemperature
import platform.HealthKit.HKQuantityTypeIdentifierBasalEnergyBurned
import platform.HealthKit.HKQuantityTypeIdentifierBloodGlucose
import platform.HealthKit.HKQuantityTypeIdentifierBloodPressureDiastolic
import platform.HealthKit.HKQuantityTypeIdentifierBloodPressureSystolic
import platform.HealthKit.HKQuantityTypeIdentifierBodyFatPercentage
import platform.HealthKit.HKQuantityTypeIdentifierBodyMass
import platform.HealthKit.HKQuantityTypeIdentifierBodyTemperature
import platform.HealthKit.HKQuantityTypeIdentifierCyclingPower
import platform.HealthKit.HKQuantityTypeIdentifierDietaryEnergyConsumed
import platform.HealthKit.HKQuantityTypeIdentifierDietaryWater
import platform.HealthKit.HKQuantityTypeIdentifierDistanceWalkingRunning
import platform.HealthKit.HKQuantityTypeIdentifierFlightsClimbed
import platform.HealthKit.HKQuantityTypeIdentifierHeartRate
import platform.HealthKit.HKQuantityTypeIdentifierHeartRateVariabilitySDNN
import platform.HealthKit.HKQuantityTypeIdentifierHeight
import platform.HealthKit.HKQuantityTypeIdentifierLeanBodyMass
import platform.HealthKit.HKQuantityTypeIdentifierNumberOfAlcoholicBeverages
import platform.HealthKit.HKQuantityTypeIdentifierOxygenSaturation
import platform.HealthKit.HKQuantityTypeIdentifierPushCount
import platform.HealthKit.HKQuantityTypeIdentifierRespiratoryRate
import platform.HealthKit.HKQuantityTypeIdentifierRestingHeartRate
import platform.HealthKit.HKQuantityTypeIdentifierRunningPower
import platform.HealthKit.HKQuantityTypeIdentifierStepCount
import platform.HealthKit.HKQuantityTypeIdentifierVO2Max
import platform.HealthKit.clinicalTypeForIdentifier

/**
 * The HealthKit object types a [HealthDataType] names in a request.
 *
 * Most types map to one object type; [HealthDataType.BloodPressure] and
 * [HealthDataType.TotalCaloriesBurned] map to two because HealthKit stores them split, and
 * [HealthDataType.Exercise] maps to the workout type. An empty set means HealthKit has no
 * counterpart: the handler drops the type from the request instead of asking for something else
 * under its name. Clinical records are included — read authorization covers them — but the handler
 * never passes them as write types, because HealthKit only shares clinical records for reading.
 */
internal fun HealthDataType.iosObjectTypes(): Set<HKObjectType> = when (this) {

    // Activity and fitness.
    HealthDataType.Steps -> quantityTypes(HKQuantityTypeIdentifierStepCount)
    HealthDataType.Distance -> quantityTypes(HKQuantityTypeIdentifierDistanceWalkingRunning)
    HealthDataType.FloorsClimbed -> quantityTypes(HKQuantityTypeIdentifierFlightsClimbed)
    HealthDataType.ActiveEnergyBurned -> quantityTypes(HKQuantityTypeIdentifierActiveEnergyBurned)
    HealthDataType.TotalCaloriesBurned -> quantityTypes(
        HKQuantityTypeIdentifierActiveEnergyBurned,
        HKQuantityTypeIdentifierBasalEnergyBurned,
    )
    HealthDataType.Exercise -> setOf(HKObjectType.workoutType())
    HealthDataType.Power -> quantityTypes(
        HKQuantityTypeIdentifierRunningPower,
        HKQuantityTypeIdentifierCyclingPower,
    )
    HealthDataType.Vo2Max -> quantityTypes(HKQuantityTypeIdentifierVO2Max)
    HealthDataType.WheelchairPushes -> quantityTypes(HKQuantityTypeIdentifierPushCount)
    HealthDataType.Height -> quantityTypes(HKQuantityTypeIdentifierHeight)
    HealthDataType.Weight -> quantityTypes(HKQuantityTypeIdentifierBodyMass)
    HealthDataType.BodyFat -> quantityTypes(HKQuantityTypeIdentifierBodyFatPercentage)
    HealthDataType.LeanBodyMass -> quantityTypes(HKQuantityTypeIdentifierLeanBodyMass)
    HealthDataType.HeartRate -> quantityTypes(HKQuantityTypeIdentifierHeartRate)
    HealthDataType.RestingHeartRate -> quantityTypes(HKQuantityTypeIdentifierRestingHeartRate)
    HealthDataType.HeartRateVariability -> quantityTypes(HKQuantityTypeIdentifierHeartRateVariabilitySDNN)
    HealthDataType.BloodPressure -> quantityTypes(
        HKQuantityTypeIdentifierBloodPressureSystolic,
        HKQuantityTypeIdentifierBloodPressureDiastolic,
    )
    HealthDataType.BloodGlucose -> quantityTypes(HKQuantityTypeIdentifierBloodGlucose)
    HealthDataType.OxygenSaturation -> quantityTypes(HKQuantityTypeIdentifierOxygenSaturation)
    HealthDataType.BodyTemperature -> quantityTypes(HKQuantityTypeIdentifierBodyTemperature)
    HealthDataType.BasalBodyTemperature -> quantityTypes(HKQuantityTypeIdentifierBasalBodyTemperature)
    HealthDataType.RespiratoryRate -> quantityTypes(HKQuantityTypeIdentifierRespiratoryRate)
    HealthDataType.Hydration -> quantityTypes(HKQuantityTypeIdentifierDietaryWater)
    HealthDataType.Nutrition -> quantityTypes(HKQuantityTypeIdentifierDietaryEnergyConsumed)
    HealthDataType.AlcoholConsumption -> quantityTypes(HKQuantityTypeIdentifierNumberOfAlcoholicBeverages)

    // Sleep, mindfulness, reproductive health and symptoms.
    HealthDataType.Sleep -> categoryTypes(HKCategoryTypeIdentifierSleepAnalysis)
    HealthDataType.Mindfulness -> categoryTypes(HKCategoryTypeIdentifierMindfulSession)
    HealthDataType.Menstruation -> categoryTypes(HKCategoryTypeIdentifierMenstrualFlow)
    HealthDataType.IntermenstrualBleeding -> categoryTypes(HKCategoryTypeIdentifierIntermenstrualBleeding)
    HealthDataType.CervicalMucus -> categoryTypes(HKCategoryTypeIdentifierCervicalMucusQuality)
    HealthDataType.OvulationTest -> categoryTypes(HKCategoryTypeIdentifierOvulationTestResult)
    HealthDataType.SexualActivity -> categoryTypes(HKCategoryTypeIdentifierSexualActivity)
    HealthDataType.SymptomAbdominalPain -> categoryTypes(HKCategoryTypeIdentifierAbdominalCramps)
    HealthDataType.SymptomAcne -> categoryTypes(HKCategoryTypeIdentifierAcne)
    HealthDataType.SymptomBloating -> categoryTypes(HKCategoryTypeIdentifierBloating)
    HealthDataType.SymptomBreastTenderness -> categoryTypes(HKCategoryTypeIdentifierBreastPain)
    HealthDataType.SymptomChestPain -> categoryTypes(HKCategoryTypeIdentifierChestTightnessOrPain)
    HealthDataType.SymptomChestTightness -> categoryTypes(HKCategoryTypeIdentifierChestTightnessOrPain)
    HealthDataType.SymptomChills -> categoryTypes(HKCategoryTypeIdentifierChills)
    HealthDataType.SymptomConstipation -> categoryTypes(HKCategoryTypeIdentifierConstipation)
    HealthDataType.SymptomCough -> categoryTypes(HKCategoryTypeIdentifierCoughing)
    HealthDataType.SymptomCramps -> categoryTypes(HKCategoryTypeIdentifierAbdominalCramps)
    HealthDataType.SymptomCravings -> categoryTypes(HKCategoryTypeIdentifierAppetiteChanges)
    HealthDataType.SymptomDiarrhea -> categoryTypes(HKCategoryTypeIdentifierDiarrhea)
    HealthDataType.SymptomDizziness -> categoryTypes(HKCategoryTypeIdentifierDizziness)
    HealthDataType.SymptomDrySkin -> categoryTypes(HKCategoryTypeIdentifierDrySkin)
    HealthDataType.SymptomFatigue -> categoryTypes(HKCategoryTypeIdentifierFatigue)
    HealthDataType.SymptomFever -> categoryTypes(HKCategoryTypeIdentifierFever)
    HealthDataType.SymptomGeneralizedBodyAche -> categoryTypes(HKCategoryTypeIdentifierGeneralizedBodyAche)
    HealthDataType.SymptomHairLoss -> categoryTypes(HKCategoryTypeIdentifierHairLoss)
    HealthDataType.SymptomHeadache -> categoryTypes(HKCategoryTypeIdentifierHeadache)
    HealthDataType.SymptomHeartburn -> categoryTypes(HKCategoryTypeIdentifierHeartburn)
    HealthDataType.SymptomHeartPalpitations -> categoryTypes(
        HKCategoryTypeIdentifierRapidPoundingOrFlutteringHeartbeat,
    )
    HealthDataType.SymptomHotFlashes -> categoryTypes(HKCategoryTypeIdentifierHotFlashes)
    HealthDataType.SymptomLossOfAppetite -> categoryTypes(HKCategoryTypeIdentifierAppetiteChanges)
    HealthDataType.SymptomLossOfConsciousness -> categoryTypes(HKCategoryTypeIdentifierFainting)
    HealthDataType.SymptomLowerBackPain -> categoryTypes(HKCategoryTypeIdentifierLowerBackPain)
    HealthDataType.SymptomMemoryLapse -> categoryTypes(HKCategoryTypeIdentifierMemoryLapse)
    HealthDataType.SymptomMoodChange -> categoryTypes(HKCategoryTypeIdentifierMoodChanges)
    HealthDataType.SymptomNausea -> categoryTypes(HKCategoryTypeIdentifierNausea)
    HealthDataType.SymptomNightSweats -> categoryTypes(HKCategoryTypeIdentifierNightSweats)
    HealthDataType.SymptomPelvicPain -> categoryTypes(HKCategoryTypeIdentifierPelvicPain)
    HealthDataType.SymptomRapidPoundingOrFlutteringHeartbeat -> categoryTypes(
        HKCategoryTypeIdentifierRapidPoundingOrFlutteringHeartbeat,
    )
    HealthDataType.SymptomRunnyNose -> categoryTypes(HKCategoryTypeIdentifierRunnyNose)
    HealthDataType.SymptomShortnessOfBreath -> categoryTypes(HKCategoryTypeIdentifierShortnessOfBreath)
    HealthDataType.SymptomSkippedHeartbeat -> categoryTypes(HKCategoryTypeIdentifierSkippedHeartbeat)
    HealthDataType.SymptomSleepChanges -> categoryTypes(HKCategoryTypeIdentifierSleepChanges)
    HealthDataType.SymptomSoreThroat -> categoryTypes(HKCategoryTypeIdentifierSoreThroat)
    HealthDataType.SymptomStomachAche -> categoryTypes(HKCategoryTypeIdentifierAbdominalCramps)
    HealthDataType.SymptomStuffyNose -> categoryTypes(HKCategoryTypeIdentifierSinusCongestion)
    HealthDataType.SymptomVaginalDryness -> categoryTypes(HKCategoryTypeIdentifierVaginalDryness)
    HealthDataType.SymptomVomiting -> categoryTypes(HKCategoryTypeIdentifierVomiting)
    HealthDataType.SymptomWheezing -> categoryTypes(HKCategoryTypeIdentifierWheezing)

    // Medical records: clinical types, readable only.
    HealthDataType.MedicalDataAllergiesIntolerances -> clinicalTypes(HKClinicalTypeIdentifierAllergyRecord)
    HealthDataType.MedicalDataConditions -> clinicalTypes(HKClinicalTypeIdentifierConditionRecord)
    HealthDataType.MedicalDataLaboratoryResults -> clinicalTypes(HKClinicalTypeIdentifierLabResultRecord)
    HealthDataType.MedicalDataMedications -> clinicalTypes(HKClinicalTypeIdentifierMedicationRecord)
    HealthDataType.MedicalDataProcedures -> clinicalTypes(HKClinicalTypeIdentifierProcedureRecord)
    HealthDataType.MedicalDataVaccines -> clinicalTypes(HKClinicalTypeIdentifierImmunizationRecord)
    HealthDataType.MedicalDataVitalSigns -> clinicalTypes(HKClinicalTypeIdentifierVitalSignRecord)

    // HealthKit has no counterpart for the rest: ActivityIntensity, BasalMetabolicRate,
    // BoneMass, BodyWaterMass, ElevationGained, ExerciseRoutes, MenstrualCyclePhase,
    // NicotineIntake, PlannedExercise, SkinTemperature, Speed, the medical records without
    // a clinical type (PersonalDetails, PractitionerDetails, Pregnancy, SocialHistory,
    // Visits), and the symptoms Apple does not model: BackPain, BrainFog, BrittleNails,
    // BurningMouth, Dehydration, DifficultySwallowing, Earaches, Insomnia, JointPain,
    // JointStiffness, MusclePain, ReducedCapacityForExercise, Sleepiness, Sneezing, Snore,
    // UnexplainedWeightChanges, VaginalItchiness, WaterRetention.
    else -> emptySet()
}

private fun quantityTypes(vararg identifiers: String?): Set<HKObjectType> {
    val types = linkedSetOf<HKObjectType>()
    identifiers.forEach { identifier ->
        HKQuantityType.quantityTypeForIdentifier(identifier)?.let { types.add(it) }
    }
    return types
}

private fun categoryTypes(vararg identifiers: String?): Set<HKObjectType> {
    val types = linkedSetOf<HKObjectType>()
    identifiers.forEach { identifier ->
        HKCategoryType.categoryTypeForIdentifier(identifier)?.let { types.add(it) }
    }
    return types
}

private fun clinicalTypes(vararg identifiers: String?): Set<HKObjectType> {
    val types = linkedSetOf<HKObjectType>()
    identifiers.forEach { identifier ->
        HKObjectType.clinicalTypeForIdentifier(identifier)?.let { types.add(it) }
    }
    return types
}
