package nullengine.core.kernel.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nullengine.core.model.capability.CapabilityDeclaration
import nullengine.core.model.data.DataSchema
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.permission.PermissionGrant
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.WorkflowDefinition
import java.io.File

@Serializable
data class RuntimeState(
    val activePages: Map<String, UiNode> = emptyMap(),
    val activeSchemas: Map<String, DataSchema> = emptyMap(),
    val activeWorkflows: Map<WorkflowId, WorkflowDefinition> = emptyMap(),
    val installedPackages: Map<PackageId, PackageDefinition> = emptyMap(),
    val activeCapabilities: Map<CapabilityId, CapabilityDeclaration> = emptyMap(),
    val permissionGrants: Map<String, PermissionGrant> = emptyMap(),
    val mutationHistory: List<ChangeSet> = emptyList(),
    val isSafeMode: Boolean = false,
    val runtimeVersion: String = "1.0.0"
)

interface StateTreeStore {
    val state: StateFlow<RuntimeState>
    fun getSnapshot(): RuntimeState
    fun updateState(transform: (RuntimeState) -> RuntimeState)
    fun resetToDefaults()
}

class InMemoryStateTreeStore(
    initialState: RuntimeState = RuntimeState()
) : StateTreeStore {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<RuntimeState> = _state.asStateFlow()

    override fun getSnapshot(): RuntimeState = _state.value

    override fun updateState(transform: (RuntimeState) -> RuntimeState) {
        _state.update(transform)
    }

    override fun resetToDefaults() {
        _state.value = RuntimeState()
    }
}

class PersistentStateTreeStore(
    private val stateFile: File,
    initialState: RuntimeState = RuntimeState()
) : StateTreeStore {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(loadPersistedState() ?: initialState)
    override val state: StateFlow<RuntimeState> = _state.asStateFlow()

    private fun loadPersistedState(): RuntimeState? {
        return try {
            if (stateFile.exists() && stateFile.length() > 0) {
                json.decodeFromString<RuntimeState>(stateFile.readText())
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun persistState(state: RuntimeState) {
        try {
            val parent = stateFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val tempFile = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tempFile.writeText(json.encodeToString(state))
            tempFile.renameTo(stateFile)
        } catch (_: Exception) {
            // Best effort persistence
        }
    }

    override fun getSnapshot(): RuntimeState = _state.value

    override fun updateState(transform: (RuntimeState) -> RuntimeState) {
        _state.update { current ->
            val updated = transform(current)
            persistState(updated)
            updated
        }
    }

    override fun resetToDefaults() {
        _state.value = RuntimeState()
        persistState(_state.value)
    }
}
