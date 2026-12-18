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

@Service
@ConditionalOnJdaEnabled
@ConditionalOnProperty(name = ["command.system-command.enable-kotlin-script-evaluate"], prefix = "aluna", matchIfMissing = false)
public class KotlinScriptV2Service(
    shardManager: ShardManager,
    discordBot: DiscordBot,
    alunaProperties: AlunaProperties,
    private val bindingProviders: List<KotlinScriptV2BindingProvider>
) {

    private val runner = KotlinScriptRunner(shardManager, discordBot, alunaProperties)

    /** Evaluates [kotlin] with the default bindings plus the bindings and imports of all binding providers. */
    public fun eval(kotlin: String): Any =
        runner.eval(kotlin, bindingProviders.flatMap { it.getBindings() }.map { Triple(it.name, it.obj, it.type) }, bindingProviders.flatMap { it.getImports() })

    public open class Binding(public val name: String, public val obj: Any, public val type: KClass<out Any>)
}
