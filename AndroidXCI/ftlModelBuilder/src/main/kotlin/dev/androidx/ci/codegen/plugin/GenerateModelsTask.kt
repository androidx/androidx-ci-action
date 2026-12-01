/*
 * Copyright 2021 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.androidx.ci.codegen.plugin

import com.squareup.kotlinpoet.KModifier
import dev.androidx.ci.codegen.DiscoveryDocumentModelGenerator
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Task that generates kotlin model code based on a discovery document.
 */
@DisableCachingByDefault // the models are backed by a network task so it could change on us
internal abstract class GenerateModelsTask : DefaultTask() {
    @get:Input
    abstract val models: ListProperty<GeneratedModelInfo>

    @get:OutputDirectory
    abstract val sourceOutDir: DirectoryProperty

    @TaskAction
    fun generateModels() {
        val outDir = sourceOutDir.asFile.get()
        outDir.deleteRecursively()
        models.get().forEach { input ->
            DiscoveryDocumentModelGenerator(
                outDir = outDir,
                discoveryUrl = input.discoveryFileUrl,
                pkg = input.pkg,
                typeSpecModifiers = if (input.internal) {
                    listOf(KModifier.INTERNAL)
                } else {
                    listOf(KModifier.PUBLIC)
                },
                treatIdAsRequired = input.treatIdAsRequired
            ).generate()
        }
    }
}
