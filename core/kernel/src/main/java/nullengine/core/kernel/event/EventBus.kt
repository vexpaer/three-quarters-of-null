package nullengine.core.kernel.event

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterIsInstance
import nullengine.core.model.event.RuntimeEvent

interface EventBus {
    val events: Flow<RuntimeEvent>
    suspend fun publish(event: RuntimeEvent)
}

inline fun <reified T : RuntimeEvent> EventBus.subscribe(): Flow<T> {
    return events.filterIsInstance<T>()
}

class InMemoryEventBus(
    replay: Int = 10,
    extraBufferCapacity: Int = 64
) : EventBus {
    private val _events = MutableSharedFlow<RuntimeEvent>(
        replay = replay,
        extraBufferCapacity = extraBufferCapacity
    )
    override val events: Flow<RuntimeEvent> = _events.asSharedFlow()

    override suspend fun publish(event: RuntimeEvent) {
        _events.emit(event)
    }
}
