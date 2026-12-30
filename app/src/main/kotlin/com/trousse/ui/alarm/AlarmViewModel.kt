package com.trousse.ui.alarm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trousse.TrousseApplication
import com.trousse.alarm.Alarm
import com.trousse.alarm.Alarms
import com.trousse.alarm.CodeHash
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AlarmPage { LIST, EDIT, CHOOSE_CODE, TEST_CODE }

/** [scope] outlives the screen, so that leaving it never loses a change. */
class AlarmViewModel(private val alarms: Alarms, private val scope: CoroutineScope) : ViewModel() {
    /** Null until loaded. */
    val all: StateFlow<List<Alarm>?> = alarms.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var page by mutableStateOf(AlarmPage.LIST)
        private set

    /** The alarm on the edit page, which is only stored by [save]. */
    var draft by mutableStateOf(Alarm())
        private set

    /** What a code says that was created for the [draft]. It is gone after leaving the edit page. */
    var createdCode by mutableStateOf<String?>(null)
        private set

    var saveFailed by mutableStateOf(false)
        private set

    fun edit(alarm: Alarm) {
        draft = alarm
        createdCode = null
        saveFailed = false
        page = AlarmPage.EDIT
    }

    fun change(change: Alarm.() -> Alarm) {
        draft = draft.change()
    }

    fun open(target: AlarmPage) {
        page = target
    }

    fun back() {
        page = if (page == AlarmPage.EDIT) AlarmPage.LIST else AlarmPage.EDIT
    }

    fun chooseCode(content: String) {
        setCode(content)
        createdCode = null
        page = AlarmPage.EDIT
    }

    fun createCode() {
        val content = CodeHash.randomContent()
        setCode(content)
        createdCode = content
    }

    private fun setCode(content: String) = change { copy(code = CodeHash.of(content), codeTested = false) }

    /** Returns whether [content] is the code of the [draft]. */
    fun testCode(content: String): Boolean {
        if (draft.code?.matches(content) != true) return false
        change { copy(codeTested = true) }
        page = AlarmPage.EDIT
        return true
    }

    /** Also turns the alarm on, if its code works. */
    fun save() {
        val alarm = draft.copy(enabled = draft.canBeEnabled, label = draft.label.trim())
        scope.launch {
            val worked = alarms.save(alarm)
            viewModelScope.launch {
                saveFailed = !worked
                if (worked) page = AlarmPage.LIST
            }
        }
    }

    fun delete() {
        val id = draft.id
        scope.launch { alarms.delete(id) }
        page = AlarmPage.LIST
    }

    fun setEnabled(alarm: Alarm, enabled: Boolean) {
        scope.launch { alarms.setEnabled(alarm.id, enabled) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TrousseApplication
                AlarmViewModel(application.alarms, application.scope)
            }
        }
    }
}
