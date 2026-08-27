package nullengine.core.kernel.recovery

import nullengine.core.kernel.event.EventBus
import nullengine.core.kernel.state.StateTreeStore
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.ChangeSetStatus

class RecoveryManager(
    private val stateStore: StateTreeStore,
    private val eventBus: EventBus
) {
    suspend fun enterSafeMode() {
        stateStore.updateState { it.copy(isSafeMode = true) }
        eventBus.publish(RuntimeEvent.StateTreeChanged("System entered Safe Mode"))
    }

    suspend fun exitSafeMode() {
        stateStore.updateState { it.copy(isSafeMode = false) }
        eventBus.publish(RuntimeEvent.StateTreeChanged("System exited Safe Mode"))
    }

    suspend fun resetShellToDefaults() {
        stateStore.updateState {
            it.copy(
                activePages = emptyMap(),
                isSafeMode = false
            )
        }
        eventBus.publish(RuntimeEvent.StateTreeChanged("Shell reset to defaults"))
    }

    suspend fun recordMutation(changeSet: ChangeSet) {
        stateStore.updateState {
            val updatedHistory = it.mutationHistory + changeSet
            it.copy(mutationHistory = updatedHistory)
        }
    }

    suspend fun markLastMutationRolledBack(): ChangeSet? {
        var lastApplied: ChangeSet? = null
        stateStore.updateState { state ->
            val history = state.mutationHistory
            val index = history.indexOfLast { it.status == ChangeSetStatus.APPLIED }
            if (index != -1) {
                lastApplied = history[index]
                val updated = history.toMutableList()
                updated[index] = lastApplied!!.copy(status = ChangeSetStatus.ROLLED_BACK)
                state.copy(mutationHistory = updated)
            } else {
                state
            }
        }
        if (lastApplied != null) {
            eventBus.publish(RuntimeEvent.StateTreeChanged("Rolled back ChangeSet ${lastApplied?.id?.value}"))
        }
        return lastApplied
    }
}
