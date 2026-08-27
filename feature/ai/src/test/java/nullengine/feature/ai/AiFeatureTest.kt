package nullengine.feature.ai

import kotlinx.coroutines.runBlocking
import nullengine.core.kernel.RuntimeKernel
import nullengine.feature.ai.orchestrator.AiOrchestrator
import nullengine.feature.ai.tools.AiToolRegistry
import nullengine.runtime.capability.CapabilityRegistry
import nullengine.runtime.data.InMemoryDataStore
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.mutation.MutationEngine
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import nullengine.runtime.workflow.WorkflowExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiFeatureTest {

    @Test
    fun testAiToolExecutionAndOrchestrator() = runBlocking {
        val kernel = RuntimeKernel()
        val dataStore = InMemoryDataStore(kernel.eventBus)
        val dispatcher = ActionDispatcher(emptyList())
        val executor = WorkflowExecutor(dispatcher, kernel.eventBus)
        val workflowEngine = WorkflowEngine(executor, kernel.eventBus)
        val permissionEngine = PermissionEngine()
        val capabilityRegistry = CapabilityRegistry()
        val packageManager = PackageManager(
            stateStore = kernel.stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine,
            eventBus = kernel.eventBus
        )
        val mutationEngine = MutationEngine(
            stateStore = kernel.stateStore,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            permissionEngine = permissionEngine,
            packageManager = packageManager,
            eventBus = kernel.eventBus
        )

        val toolRegistry = AiToolRegistry(
            kernel = kernel,
            dataStore = dataStore,
            workflowEngine = workflowEngine,
            capabilityRegistry = capabilityRegistry,
            packageManager = packageManager,
            mutationEngine = mutationEngine
        )

        // 1. Tool execution test
        val descJson = toolRegistry.executeTool("system.describe", "{}")
        assertTrue(descJson.contains("runtimeVersion"))

        // 2. Mock AI orchestrator test
        val aiProvider = MockAiProvider()
        val orchestrator = AiOrchestrator(aiProvider, toolRegistry)

        orchestrator.sendMessage("Inspect the system state please")
        val messages = orchestrator.messages.value

        assertTrue(messages.size >= 3)
        assertTrue(messages.any { it.role == "tool" && it.toolName == "system.describe" })

        // 3. AI creating schema
        orchestrator.sendMessage("I want to track water intake")
        val waterSchema = dataStore.getSchema("water", "log")
        assertNotNull(waterSchema)
        assertEquals("water.log", waterSchema?.qualifiedName)
    }
}
