package nullengine.app

import android.app.Application
import nullengine.core.kernel.RuntimeKernel
import nullengine.core.kernel.event.InMemoryEventBus
import nullengine.core.kernel.state.PersistentStateTreeStore
import nullengine.feature.ai.MockAiProvider
import nullengine.feature.ai.orchestrator.AiOrchestrator
import nullengine.feature.ai.tools.AiToolRegistry
import nullengine.runtime.capability.CapabilityRegistry
import nullengine.runtime.data.DataStore
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.capability.action.CapabilityActionHandler
import nullengine.runtime.data.action.DataActionHandler
import nullengine.runtime.mutation.MutationEngine
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import java.io.File

class NullApplication : Application() {

    lateinit var kernel: RuntimeKernel
    lateinit var dataStore: DataStore
    lateinit var capabilityRegistry: CapabilityRegistry
    lateinit var permissionEngine: PermissionEngine
    lateinit var workflowEngine: WorkflowEngine
    lateinit var packageManager: PackageManager
    lateinit var mutationEngine: MutationEngine
    lateinit var actionDispatcher: ActionDispatcher
    lateinit var aiOrchestrator: AiOrchestrator

    override fun onCreate() {
        super.onCreate()
        instance = this

        val eventBus = InMemoryEventBus()
        val stateFile = File(filesDir, "runtime_state.json")
        val stateStore = PersistentStateTreeStore(stateFile)
        kernel = RuntimeKernel(stateStore = stateStore, eventBus = eventBus)

        val dbFile = File(filesDir, "null_database.json")
        dataStore = InMemoryDataStore(kernel.eventBus, persistenceFile = dbFile)
        capabilityRegistry = CapabilityRegistry()
        permissionEngine = PermissionEngine()

        val dataActionHandler = DataActionHandler(dataStore)
        val capabilityActionHandler = CapabilityActionHandler(capabilityRegistry)
        actionDispatcher = ActionDispatcher(listOf(dataActionHandler, capabilityActionHandler))

        val workflowExecutor = WorkflowExecutor(actionDispatcher, kernel.eventBus)
        workflowEngine = WorkflowEngine(workflowExecutor, kernel.eventBus)

        packageManager = PackageManager(
            stateStore = kernel.stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine,
            eventBus = kernel.eventBus
        )

        mutationEngine = MutationEngine(
            stateStore = kernel.stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine,
            packageManager = packageManager,
            eventBus = kernel.eventBus
        )

        val aiToolRegistry = AiToolRegistry(
            kernel = kernel,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            capabilityRegistry = capabilityRegistry,
            packageManager = packageManager,
            mutationEngine = mutationEngine
        )

        val aiProvider = MockAiProvider()
        aiOrchestrator = AiOrchestrator(aiProvider, aiToolRegistry)
    }

    companion object {
        lateinit var instance: NullApplication
            private set
    }
}
