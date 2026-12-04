package org.telegram.plugin

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ApplicationVariant
import com.android.build.gradle.internal.res.LinkApplicationAndroidResourcesTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.register
import org.telegram.tasks.GenerateStringResourceIdsAssetTask
import org.telegram.tasks.GenerateLottieMetadataAssetFileTask
import org.telegram.tasks.TelegramStringsTask

/**
 * `telegramApp { apkName = "app.apk" }` in an app module: the file name of every APK it builds.
 */
abstract class TelegramAppExtension {
    abstract val apkName: Property<String>
}

class TelegramBuildAppPlugin : Plugin<Project> {

    private companion object {
        // Last digit of the APK/AAB version code, by the "minApi" flavor.
        val ABI_VERSION_CODES = mapOf("bundleAfat" to 1, "afat" to 9)
    }

    override fun apply(project: Project) {
        // Arkgram is a single-application-module project: the module that applies this
        // plugin IS :TMessagesProj. Upstream's TelegramBuildAppPlugin assumed an umbrella
        // app module that reads :TMessagesProj sources, which would be a self-reference here.
        val androidComponents =
            project.extensions.findByType(ApplicationAndroidComponentsExtension::class.java)
                ?: error("Apply com.android.application before org.telegram.build-app-plugin")
        val telegramApp = project.extensions.create("telegramApp", TelegramAppExtension::class.java)

        // Only release is built for every flavor; other build types only for afat.
        // Arkgram 是单模块 app，没有 afat/minApi 风味维度：flavors 为空时不要禁用任何 buildType。
        androidComponents.beforeVariants { variant ->
            val flavors = variant.productFlavors.map { it.second }
            if (flavors.isNotEmpty() && variant.buildType != "release" && "afat" !in flavors) {
                variant.enable = false
            }
        }

        androidComponents.onVariants { variant ->
            val flavor = variant.productFlavors.firstOrNull { it.first == "minApi" }?.second
            (variant as ApplicationVariant).outputs.forEach { output ->
                if (flavor != null) {
                    val abiVersionCode = ABI_VERSION_CODES[flavor]
                        ?: error("No version code digit for flavor '$flavor' in ${project.path}")
                    val baseVersionCode = project.extensions.getByType(ApplicationExtension::class.java)
                        .defaultConfig.versionCode
                        ?: error("defaultConfig.versionCode is not set in ${project.path}")
                    output.versionCode.set(baseVersionCode * 10 + abiVersionCode)
                }
                if (telegramApp.apkName.isPresent) {
                    output.outputFileName.set(telegramApp.apkName)
                }
            }
        }

        androidComponents.onVariants { variant ->
            val suffix = variant.name.replaceFirstChar { it.uppercase() }

            val task = project.tasks.register<TelegramStringsTask>(
                "generate${suffix}TelegramStrings"
            ) {
                // Upstream's umbrella-app plugin only knows about the official
                // strings.xml files. Arkgram is a single application module and
                // its fork strings live in strings_na.xml, strings_nax.xml and
                // strings_neko.xml. They must participate in the generated hash
                // localization assets too; otherwise LocaleController.getString(
                // R.string.*) returns "LOC_ERR:null" for every fork-only key.
                stringsXml.from(
                    project.fileTree("src/main/res/values") {
                        include("strings*.xml")
                    }
                )

                localizationFiles.from(
                    project.fileTree("src/main/res") {
                        include("values-*/strings*.xml")
                    }
                )

                stringsOutputDir.set(
                    project.layout.buildDirectory.dir(
                        "generated/telegramStrings/${variant.name}/res"
                    )
                )

                assetsOutputDir.set(
                    project.layout.buildDirectory.dir(
                        "generated/telegramStrings/${variant.name}/assets"
                    )
                )

                stableIdsFile.set(
                    project.layout.buildDirectory.file(
                        "generated/telegramStrings/${variant.name}/stable-ids.txt"
                    )
                )

                resourcePackageName.set((variant as ApplicationVariant).applicationId)
            }

            variant.sources.res?.addGeneratedSourceDirectory(
                task,
                TelegramStringsTask::stringsOutputDir
            )

            variant.sources.assets?.addGeneratedSourceDirectory(
                task,
                TelegramStringsTask::assetsOutputDir
            )

            (variant as ApplicationVariant).androidResources.aaptAdditionalParameters.addAll(
                task.flatMap { telegramStringsTask ->
                    telegramStringsTask.stableIdsFile.map { stableIdsFile ->
                        listOf(
                            "--stable-ids",
                            stableIdsFile.asFile.absolutePath
                        )
                    }
                }
            )

            project.tasks.withType(LinkApplicationAndroidResourcesTask::class.java).configureEach {
                if (name == "process${suffix}Resources") {
                    dependsOn(task)

                    doFirst {
                        println("=== $path ===")
                        println("AAPT additional parameters:")
                        aaptAdditionalParameters.get().forEach {
                            println("  $it")
                        }
                    }
                }
            }
        }

        androidComponents.onVariants { variant ->
            val suffix = variant.name.replaceFirstChar { it.uppercase() }
            val task = project.tasks.register<GenerateStringResourceIdsAssetTask>("generate${suffix}StringResourceIdsAsset") {
                runtimeSymbolList.set(variant.artifacts.get(SingleArtifact.RUNTIME_SYMBOL_LIST))
                outputDir.set(project.layout.buildDirectory.dir("generated/stringResourceIds/${variant.name}/assets"))
            }
            variant.sources.assets?.addGeneratedSourceDirectory(task, GenerateStringResourceIdsAssetTask::outputDir)
        }

        androidComponents.onVariants { variant ->
            val suffix = variant.name.replaceFirstChar { it.uppercase() }
            val lottieTask = project.tasks.register<GenerateLottieMetadataAssetFileTask>("generate${suffix}LottieMeta") {
                runtimeSymbolList.set(variant.artifacts.get(SingleArtifact.RUNTIME_SYMBOL_LIST))
                variant.sources.res?.all?.let { layers ->
                    rawResourceDirs.from(
                        project.fileTree("src/main/res") {
                            include("raw*/*.json")
                        }
                    )
                }
            }

            variant.sources.assets?.addGeneratedSourceDirectory(lottieTask, GenerateLottieMetadataAssetFileTask::outputDir)
        }
    }
}
