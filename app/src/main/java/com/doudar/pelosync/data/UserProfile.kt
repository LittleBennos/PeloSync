package com.doudar.pelosync.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_profile")

enum class Gender { MALE, FEMALE, OTHER }
enum class FitnessLevel { BEGINNER, INTERMEDIATE, ADVANCED }
enum class Units { METRIC, IMPERIAL }

data class UserProfile(
    val weightKg: Float = 70f,
    val age: Int = 30,
    val gender: Gender = Gender.MALE,
    val fitnessLevel: FitnessLevel = FitnessLevel.INTERMEDIATE,
    val units: Units = Units.METRIC
) {
    val weightLbs: Float get() = weightKg * 2.20462f

    // Efficiency factor based on fitness level (for calorie calculation)
    val efficiencyFactor: Float
        get() = when (fitnessLevel) {
            FitnessLevel.BEGINNER -> 0.20f
            FitnessLevel.INTERMEDIATE -> 0.22f
            FitnessLevel.ADVANCED -> 0.25f
        }
}

class UserProfileRepository(private val context: Context) {
    private val dataStore = context.userProfileDataStore

    private object Keys {
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val AGE = intPreferencesKey("age")
        val GENDER = stringPreferencesKey("gender")
        val FITNESS_LEVEL = stringPreferencesKey("fitness_level")
        val UNITS = stringPreferencesKey("units")
    }

    val profile: Flow<UserProfile> = dataStore.data.map { prefs ->
        UserProfile(
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70f,
            age = prefs[Keys.AGE] ?: 30,
            gender = prefs[Keys.GENDER]?.let { Gender.valueOf(it) } ?: Gender.MALE,
            fitnessLevel = prefs[Keys.FITNESS_LEVEL]?.let { FitnessLevel.valueOf(it) } ?: FitnessLevel.INTERMEDIATE,
            units = prefs[Keys.UNITS]?.let { Units.valueOf(it) } ?: Units.METRIC
        )
    }

    suspend fun updateProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            prefs[Keys.AGE] = profile.age
            prefs[Keys.GENDER] = profile.gender.name
            prefs[Keys.FITNESS_LEVEL] = profile.fitnessLevel.name
            prefs[Keys.UNITS] = profile.units.name
        }
    }

    suspend fun updateWeight(weightKg: Float) {
        dataStore.edit { it[Keys.WEIGHT_KG] = weightKg }
    }

    suspend fun updateAge(age: Int) {
        dataStore.edit { it[Keys.AGE] = age }
    }

    suspend fun updateGender(gender: Gender) {
        dataStore.edit { it[Keys.GENDER] = gender.name }
    }

    suspend fun updateFitnessLevel(level: FitnessLevel) {
        dataStore.edit { it[Keys.FITNESS_LEVEL] = level.name }
    }

    suspend fun updateUnits(units: Units) {
        dataStore.edit { it[Keys.UNITS] = units.name }
    }
}
