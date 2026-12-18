/*
 * Copyright 2025 Viascom Ltd liab. Co
 *
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.viascom.discord.bot.aluna.scriptengine

import io.viascom.discord.bot.aluna.bot.DiscordBot
import io.viascom.discord.bot.aluna.property.AlunaProperties
import net.dv8tion.jda.api.sharding.ShardManager
import org.jetbrains.kotlin.cli.common.environment.setIdeaIoUseFallback
import kotlin.reflect.KClass
import kotlin.script.experimental.jsr223.KotlinJsr223DefaultScriptEngineFactory

/**
 * Runs Kotlin scripts for [KotlinScriptService] and [KotlinScriptV2Service] on Kotlin's JSR-223 engine
 * (`org.jetbrains.kotlin:kotlin-scripting-jsr223`, which the host app provides).
 *
 * Every script gets the imports of all loaded `io.viascom.discord.bot.aluna` packages plus [additionalImports],
 * and one `val` per binding, so scripts use `shardManager` instead of `bindings["shardManager"]`.
 * The default bindings are `shardManager`, `discordBot` and `alunaProperties`. The name `alunaBindings` is reserved.
 */
internal class KotlinScriptRunner(shardManager: ShardManager, discordBot: DiscordBot, alunaProperties: AlunaProperties) {

    private val defaultBindings: List<Triple<String, Any, KClass<out Any>>> = listOf(
        Triple("shardManager", shardManager, ShardManager::class),
        Triple("discordBot", discordBot, DiscordBot::class),
        Triple("alunaProperties", alunaProperties, AlunaProperties::class),
    )

    private val engine = KotlinJsr223DefaultScriptEngineFactory().scriptEngine

    private val imports: String

    init {
        val os = System.getProperty("os.name").lowercase()
        if (os.startsWith("win")) {
            setIdeaIoUseFallback()
        }

        imports = buildString {
            // Import every aluna package
            Package.getPackages().map { it.name }.filter { it.startsWith("io.viascom.discord.bot.aluna") }.forEach { append("import ", it, ".*\n") }
            // Include some miscellaneous imports for quality of life
            additionalImports.forEach { append("import ", it, "\n") }
            append("\n\n")
        }
    }

    /**
     * Evaluates [kotlin] with the default bindings, [providedBindings] and [providedImports].
     * Calls run one at a time, so the bindings map written to the shared engine stays in place until its script has read it.
     *
     * @param kotlin script source; leading `import` lines are moved in front of the generated binding declarations
     * @param providedBindings name, value and declared type of each variable the binding providers add
     * @param providedImports imports from the binding providers
     * @return the script's result, or `"n/a - no return value"`
     * @throws IllegalArgumentException if a provided binding uses the reserved name `alunaBindings`
     */
    @Synchronized
    fun eval(kotlin: String, providedBindings: List<Triple<String, Any, KClass<out Any>>>, providedImports: List<String>): Any {
        require(providedBindings.none { it.first == BINDINGS_NAME }) { "The script binding name '$BINDINGS_NAME' is reserved by Aluna." }
        val bindings = defaultBindings + providedBindings

        // The engine declares a script variable per engine binding, typed by the value's runtime class. Proxy classes
        // (Spring CGLIB, mocks) have names that do not compile, so all values travel in one HashMap.
        engine.put(BINDINGS_NAME, HashMap(bindings.associate { it.first to it.second }))

        // Declare each binding with its declared type, so we don't have to use alunaBindings["name"]
        val variables = bindings.joinToString("\n", postfix = "\n\n") { (name, _, type) ->
            """val $name = $BINDINGS_NAME["$name"] as ${type.qualifiedName}"""
        }

        // Before we begin constructing the script, we need to find any additional imports
        val importLines = kotlin.lines().takeWhile { it.startsWith("import") }
        val additionalImports = importLines.joinToString("\n", postfix = "\n\n") + providedImports.joinToString("\n", postfix = "\n\n")
        val script = kotlin.lines().filterNot { it in importLines }.joinToString("\n")

        return engine.eval(imports + additionalImports + variables + script) ?: "n/a - no return value"
    }

    private companion object {
        private const val BINDINGS_NAME = "alunaBindings"

        private val additionalImports = arrayOf(
            "java.awt.Color", "java.util.*",
            "java.time.OffsetDateTime",
            "net.dv8tion.jda.api.interactions.commands.*", "net.dv8tion.jda.api.interactions.commands.build.*",
            "net.dv8tion.jda.api.interactions.components.*", "net.dv8tion.jda.api.interactions.components.buttons.*",
            "net.dv8tion.jda.api.interactions.components.selections.*", "net.dv8tion.jda.api.*",
            "net.dv8tion.jda.api.entities.*"
        )
    }
}
