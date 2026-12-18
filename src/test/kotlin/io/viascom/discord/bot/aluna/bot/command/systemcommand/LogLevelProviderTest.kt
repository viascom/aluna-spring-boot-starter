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

package io.viascom.discord.bot.aluna.bot.command.systemcommand

import ch.tutteli.atrium.api.fluent.en_GB.*
import ch.tutteli.atrium.api.verbs.expect
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.boot.logging.LoggingSystem
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.util.function.Supplier

/**
 * Checks that the log_level system command needs only Spring Boot's [LoggingSystem], not the actuator loggers endpoint.
 */
class LogLevelProviderTest {

    @Test
    fun `system command context starts without the actuator loggers endpoint`() {
        ApplicationContextRunner()
            .withPropertyValues("aluna.command.system-command.enabled=true")
            // Spring Boot registers this bean in every app (springBootLoggingSystem); the runner skips that listener.
            .withBean(LoggingSystem::class.java, Supplier { LoggingSystem.get(javaClass.classLoader) })
            .withBean(SystemCommandEmojiProvider::class.java, Supplier { mockk<SystemCommandEmojiProvider>(relaxed = true) })
            .withUserConfiguration(LogLevelProvider::class.java)
            .run { context ->
                expect(context.startupFailure).toEqual(null)
                expect(context.getBeansOfType(LogLevelProvider::class.java).size).toEqual(1)
            }
    }
}
