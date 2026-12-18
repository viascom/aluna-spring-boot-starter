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
import io.mockk.mockk
import io.viascom.discord.bot.aluna.property.AlunaProperties
import org.jetbrains.kotlin.script.jsr223.KotlinJsr223JvmLocalScriptEngineFactory
import org.junit.jupiter.api.Test
import javax.script.ScriptEngine
import javax.script.ScriptEngineManager

/**
 * Checks that Aluna exposes the K1 Kotlin script engine factory only to [KotlinScriptV2Service],
 * so host apps on Kotlin 2.5.0+ can run `ScriptEngineManager` lookups while evaluate is off.
 */
class KotlinScriptEngineRegistrationTest {

    @Test
    fun `ScriptEngineManager lookup never loads the K1 factory`() {
        // Simulates Kotlin 2.5.0, where loading the K1 factory fails because its base class is gone.
        val withoutK1 = object : ClassLoader(javaClass.classLoader) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> {
                if (name.startsWith(K1_JSR223_PACKAGE)) throw NoClassDefFoundError(name)
                return super.loadClass(name, resolve)
            }
        }

        val factories = ScriptEngineManager(withoutK1).engineFactories

        expect(factories.map { it.javaClass.name }).notToHaveElementsOrNone { toStartWith(K1_JSR223_PACKAGE) }
    }

    @Test
    fun `evaluate service registers the K1 factory for its own engine`() {
        val service = KotlinScriptV2Service(mockk(relaxed = true), mockk(relaxed = true), AlunaProperties(), emptyList())

        // shortcut: checks the engine, not eval; the K1 engine cannot compile on Kotlin 2.3.20+, upgrade once evaluate moves engines
        val engine = KotlinScriptV2Service::class.java.getDeclaredField("engine").apply { isAccessible = true }.get(service) as ScriptEngine?

        expect(engine?.factory).toBeAnInstanceOf<KotlinJsr223JvmLocalScriptEngineFactory>()
    }

    private companion object {
        const val K1_JSR223_PACKAGE = "org.jetbrains.kotlin.script.jsr223."
    }
}
