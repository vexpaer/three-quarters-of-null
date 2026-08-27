package nullengine.core.kernel

import nullengine.core.kernel.event.EventBus
import nullengine.core.kernel.event.InMemoryEventBus
import nullengine.core.kernel.inspector.SystemInspector
import nullengine.core.kernel.recovery.RecoveryManager
import nullengine.core.kernel.state.InMemoryStateTreeStore
import nullengine.core.kernel.state.StateTreeStore

class RuntimeKernel(
    val stateStore: StateTreeStore = InMemoryStateTreeStore(),
    val eventBus: EventBus = InMemoryEventBus()
) {
    val inspector: SystemInspector = SystemInspector(stateStore)
    val recovery: RecoveryManager = RecoveryManager(stateStore, eventBus)
}
