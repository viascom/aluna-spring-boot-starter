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
import io.viascom.discord.bot.aluna.configuration.condition.ConditionalOnJdaEnabled
import io.viascom.discord.bot.aluna.property.AlunaProperties
import net.dv8tion.jda.api.sharding.ShardManager
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Service
import kotlin.reflect.KClass

/**
 * Kotlin script service which can be used to execute kotlin scripts during runtime.
 *
 * !! Attention: This does not provide any security or sandbox like feature. !!
 *
 * By default, all classes from the io.viascom.discord.bot.aluna.* package are imported.
 * You can directly access shardManager, discordBot, alunaProperties. If you need other binding and or imports, you have to implement KotlinScriptBindingProvider
 *
 * Default Bindings:
 * - shardManager: ShardManager
 * - discordBot: DiscordBot
 * - alunaProperties: AlunaProperties
 *
 * Default imports:
 * - io.viascom.discord.bot.aluna.*
 * - java.awt.Color
 * - java.util.*
 * - java.time.OffsetDateTime",
 * - net.dv8tion.jda.api.interactions.commands.*
 * - net.dv8tion.jda.api.interactions.commands.build.*
 * - net.dv8tion.jda.api.interactions.components.*
 * - net.dv8tion.jda.api.interactions.components.buttons.*
 * - net.dv8tion.jda.api.interactions.components.selections.*
 * - net.dv8tion.jda.api.*
 * - net.dv8tion.jda.api.entities.*
 */
@Service
@ConditionalOnJdaEnabled
@ConditionalOnProperty(name = ["command.system-command.enable-kotlin-script-evaluate"], prefix = "aluna", matchIfMissing = false)
public class KotlinScriptService(
    private val shardManager: ShardManager,
    private val discordBot: DiscordBot,
    private val alunaProperties: AlunaProperties,
    private val bindingProviders: List<KotlinScriptBindingProvider>
) {

    private val runner = KotlinScriptRunner()

    /**
     * Evaluates [kotlin] with the default bindings and the bindings and imports of all binding providers.
     *
     * @param kotlin script source
     * @return the script's result, or `"n/a - no return value"`
     */
    public fun eval(kotlin: String): Any {
        val bindings = arrayListOf(
            Binding("shardManager", shardManager, ShardManager::class),
            Binding("discordBot", discordBot, DiscordBot::class),
            Binding("alunaProperties", alunaProperties, AlunaProperties::class),
        )
        bindingProviders.forEach { bindings.addAll(it.getBindings()) }

        return runner.eval(kotlin, bindings.map { Triple(it.name, it.obj, it.type) }, bindingProviders.flatMap { it.getImports() })
    }

    public open class Binding(public val name: String, public val obj: Any, public val type: KClass<out Any>)
}
