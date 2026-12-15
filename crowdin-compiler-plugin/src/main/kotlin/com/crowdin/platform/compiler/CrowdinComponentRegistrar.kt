package com.crowdin.platform.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey
import org.jetbrains.kotlin.config.KotlinCompilerVersion

/**
 * Component registrar for the Crowdin compiler plugin.
 *
 * This is the entry point for the Kotlin compiler to discover and initialize
 * our plugin. It registers the IR generation extension that performs the
 * Compose resource -> Crowdin Compose resource transformation.
 */
class CrowdinComponentRegistrar : CompilerPluginRegistrar() {

    companion object {
        val KEY_ENABLED = CompilerConfigurationKey<String>("crowdin.enabled")
        const val PLUGIN_ID = "com.crowdin.platform.compiler"
    }

    override val pluginId: String = PLUGIN_ID
    override val supportsK2: Boolean = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val messageCollector = configuration.get(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY, MessageCollector.NONE)
        // Check if the plugin is enabled (defaults to false for release builds)
        val enabled = configuration.get(KEY_ENABLED, "false").toBoolean()
        if (!enabled) {
            // Don't register anything, so a disabled plugin can't break the build.
            messageCollector.report(
                CompilerMessageSeverity.LOGGING,
                "[Crowdin ComponentRegistrar] Plugin disabled, skipping registration"
            )
            return
        }

        val extension = CrowdinIrGenerationExtension(messageCollector, enabled)
        try {
            IrGenerationExtension.registerExtension(extension)
        } catch (e: LinkageError) {
            registerExtensionLegacy(extension, e)
        } catch (e: ClassCastException) {
            registerExtensionLegacy(extension, e)
        }
    }

    /**
     * Registers the extension on Kotlin versions older than 2.4.
     *
     * Kotlin 2.4 changed the parameter type of `registerExtension` from `ProjectExtensionDescriptor`
     * to `ExtensionPointDescriptor`. This plugin is compiled against Kotlin 2.4, so the old method
     * can only be called through reflection.
     *
     * Remove this function and the try/catch above when Kotlin 2.3 is no longer supported.
     *
     * @param newApiError why the Kotlin 2.4 call failed
     */
    private fun ExtensionStorage.registerExtensionLegacy(
        extension: IrGenerationExtension,
        newApiError: Throwable
    ) {
        try {
            val descriptor = IrGenerationExtension::class.java.getField("Companion").get(null)
            val registerExtension = ExtensionStorage::class.java.methods.first {
                it.name == "registerExtension" &&
                    it.parameterCount == 2 &&
                    it.parameterTypes[0].isInstance(descriptor)
            }
            registerExtension.invoke(this, descriptor, extension)
        } catch (e: ReflectiveOperationException) {
            throw unsupportedKotlinVersion(newApiError, e)
        } catch (e: NoSuchElementException) {
            throw unsupportedKotlinVersion(newApiError, e)
        }
    }

    private fun unsupportedKotlinVersion(newApiError: Throwable, legacyApiError: Exception) =
        IllegalStateException(
            "The Crowdin compiler plugin does not support Kotlin ${KotlinCompilerVersion.VERSION}. " +
                "Update the Crowdin SDK, or remove the com.crowdin.platform.gradle plugin and call " +
                "crowdinString() and crowdinPluralString() directly.",
            newApiError
        ).apply { addSuppressed(legacyApiError) }
}
