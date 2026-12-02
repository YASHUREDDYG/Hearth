package app.hearth.ui.screens.routines

import androidx.lifecycle.ViewModel
import app.hearth.core.model.Routine
import app.hearth.server.manager.RoutineEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val routineEngine: RoutineEngine
) : ViewModel() {

    val routines: StateFlow<List<Routine>> = routineEngine.routines

    fun toggleRoutine(routineId: String) {
        try {
            routineEngine.toggleRoutine(routineId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun deleteRoutine(routineId: String) {
        try {
            routineEngine.removeRoutine(routineId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun createRoutine(routine: Routine) {
        try {
            routineEngine.addRoutine(routine)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
