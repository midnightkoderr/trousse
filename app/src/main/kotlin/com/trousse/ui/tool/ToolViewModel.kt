package com.trousse.ui.tool

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trousse.TrousseApplication
import com.trousse.data.LevelOffsets
import com.trousse.data.PreferencesRepository
import com.trousse.data.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Keeps the calibration of the tools that have one. */
class ToolViewModel(private val repository: PreferencesRepository) : ViewModel() {
    /** Null until loaded. */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRulerScale(scale: Float) {
        viewModelScope.launch { repository.setRulerScale(scale) }
    }

    fun setLevelOffsets(offsets: LevelOffsets) {
        viewModelScope.launch { repository.setLevelOffsets(offsets) }
    }

    fun setTrueNorth(enabled: Boolean) {
        viewModelScope.launch { repository.setTrueNorth(enabled) }
    }

    fun setDeclination(degrees: Float) {
        viewModelScope.launch { repository.setDeclination(degrees) }
    }

    fun setSoundOffset(decibels: Float) {
        viewModelScope.launch { repository.setSoundOffset(decibels) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ToolViewModel((this[APPLICATION_KEY] as TrousseApplication).preferences) }
        }
    }
}
