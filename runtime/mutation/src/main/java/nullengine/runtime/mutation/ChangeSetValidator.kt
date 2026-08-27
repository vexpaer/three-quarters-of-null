package nullengine.runtime.mutation

import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.MutationOp

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val errors: List<String>) : ValidationResult
}

class ChangeSetValidator {
    fun validate(changeSet: ChangeSet): ValidationResult {
        val errors = mutableListOf<String>()

        if (changeSet.id.value.isBlank()) {
            errors.add("ChangeSet ID cannot be blank")
        }
        if (changeSet.requesterId.isBlank()) {
            errors.add("ChangeSet requesterId cannot be blank")
        }
        if (changeSet.operations.isEmpty()) {
            errors.add("ChangeSet must contain at least one operation")
        }

        for ((index, op) in changeSet.operations.withIndex()) {
            when (op) {
                is MutationOp.UpsertUiPage -> {
                    if (op.pageKey.isBlank()) errors.add("Op $index: Page key cannot be blank")
                }
                is MutationOp.CreateDataSchema -> {
                    if (op.schema.namespace.isBlank()) errors.add("Op $index: Schema namespace cannot be blank")
                    if (op.schema.entityName.isBlank()) errors.add("Op $index: Schema entityName cannot be blank")
                }
                is MutationOp.InsertDataRecord -> {
                    if (op.record.namespace.isBlank() || op.record.entityName.isBlank()) {
                        errors.add("Op $index: Record schema namespace and entityName cannot be blank")
                    }
                }
                is MutationOp.UpsertWorkflow -> {
                    if (op.workflow.id.value.isBlank()) errors.add("Op $index: Workflow ID cannot be blank")
                }
                is MutationOp.InstallPackage -> {
                    if (op.pkg.manifest.id.value.isBlank()) errors.add("Op $index: Package ID cannot be blank")
                }
                else -> { /* other operations are valid by structural typing */ }
            }
        }

        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }
}
