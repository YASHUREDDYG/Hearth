package app.hearth.server.repository

import app.hearth.core.model.AppTemplate
import app.hearth.core.model.PresetAppTemplates
import app.hearth.core.model.TemplateStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TemplateDeploymentRepository @Inject constructor() {

    private val _templates = MutableStateFlow<List<AppTemplate>>(PresetAppTemplates.defaultTemplates)
    val templates: StateFlow<List<AppTemplate>> = _templates.asStateFlow()

    fun deployTemplate(templateId: String) {
        updateTemplateStatus(templateId, TemplateStatus.DEPLOYING)
        // Instant simulation transition to INSTALLED
        updateTemplateStatus(templateId, TemplateStatus.INSTALLED)
    }

    fun uninstallTemplate(templateId: String) {
        updateTemplateStatus(templateId, TemplateStatus.AVAILABLE)
    }

    fun toggleTemplateStatus(templateId: String) {
        val current = _templates.value.find { it.id == templateId } ?: return
        if (current.status == TemplateStatus.INSTALLED) {
            uninstallTemplate(templateId)
        } else {
            deployTemplate(templateId)
        }
    }

    fun getTemplateById(templateId: String): AppTemplate? {
        return _templates.value.find { it.id == templateId }
    }

    private fun updateTemplateStatus(templateId: String, newStatus: TemplateStatus) {
        _templates.value = _templates.value.map { template ->
            if (template.id == templateId) {
                template.copy(status = newStatus)
            } else {
                template
            }
        }
    }
}
