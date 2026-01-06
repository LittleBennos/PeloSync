package com.doudar.pelosync.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.doudar.pelosync.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserProfileRepository(application)

    val profile = repository.profile.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfile()
    )

    fun updateWeight(weightKg: Float) {
        viewModelScope.launch { repository.updateWeight(weightKg) }
    }

    fun updateAge(age: Int) {
        viewModelScope.launch { repository.updateAge(age) }
    }

    fun updateGender(gender: Gender) {
        viewModelScope.launch { repository.updateGender(gender) }
    }

    fun updateFitnessLevel(level: FitnessLevel) {
        viewModelScope.launch { repository.updateFitnessLevel(level) }
    }

    fun updateUnits(units: Units) {
        viewModelScope.launch { repository.updateUnits(units) }
    }
}
