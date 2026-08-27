package nullengine.core.model.id

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class EntityId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class PackageId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class WorkflowId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class NodeId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class CapabilityId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class ChangeSetId(val value: String) {
    override fun toString(): String = value
}

@Serializable
data class SchemaVersion(
    val major: Int = 1,
    val minor: Int = 0,
    val patch: Int = 0
) : Comparable<SchemaVersion> {
    override fun compareTo(other: SchemaVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        val INITIAL = SchemaVersion(1, 0, 0)
    }
}
