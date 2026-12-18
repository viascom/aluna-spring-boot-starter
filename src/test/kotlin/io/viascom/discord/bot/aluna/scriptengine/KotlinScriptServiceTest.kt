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

import ch.tutteli.atrium.api.fluent.en_GB.*
import ch.tutteli.atrium.api.verbs.expect
import io.mockk.every
import io.mockk.mockk
import io.viascom.discord.bot.aluna.property.AlunaProperties
import net.dv8tion.jda.api.sharding.ShardManager
import org.junit.jupiter.api.Test

/**
 * Runs real scripts through both Kotlin script services on the kotlin-scripting-jsr223 engine.
 */
class KotlinScriptServiceTest {

    // A mock's class name does not compile as a Kotlin type, the same as a Spring CGLIB proxy's.
    private val shardManager = mockk<ShardManager>(relaxed = true) { every { shardsTotal } returns 3 }

    @Test
    fun `v2 evaluates with default bindings and provider bindings and imports`() {
        val provider = object : KotlinScriptV2BindingProvider {
            override fun getBindings() = listOf(KotlinScriptV2Service.Binding("answer", 41, Int::class))
            override fun getImports() = listOf("import java.util.concurrent.TimeUnit")
        }
        val service = KotlinScriptV2Service(shardManager, mockk(relaxed = true), AlunaProperties(), listOf(provider))

        expect(service.eval("shardManager.shardsTotal + answer")).toEqual(44)
        expect(service.eval("TimeUnit.SECONDS.toMillis(1)")).toEqual(1000L)
        expect(service.eval("println()")).toEqual("n/a - no return value")
    }

    @Test
    fun `provider binding with the reserved name is rejected`() {
        val provider = object : KotlinScriptV2BindingProvider {
            override fun getBindings() = listOf(KotlinScriptV2Service.Binding("alunaBindings", 1, Int::class))
            override fun getImports() = emptyList<String>()
        }
        val service = KotlinScriptV2Service(shardManager, mockk(relaxed = true), AlunaProperties(), listOf(provider))

        expect { service.eval("1") }.toThrow<IllegalArgumentException>()
    }

    @Test
    fun `v1 evaluates with default bindings`() {
        val service = KotlinScriptService(shardManager, mockk(relaxed = true), AlunaProperties(), emptyList())

        expect(service.eval("shardManager.shardsTotal")).toEqual(3)
    }
}
