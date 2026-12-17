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

package io.viascom.discord.bot.aluna.model

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import io.viascom.discord.bot.aluna.bot.handler.DiscordInteractionHandler
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalDateTime

class ObserveInteractionTest {

    private fun observer(modalId: String? = null, messageId: String? = null, uniqueId: String? = "instance") =
        ObserveInteraction(DiscordInteractionHandler::class, uniqueId, LocalDateTime.now(), Duration.ofMinutes(14), modalId = modalId, messageId = messageId)

    @Test
    fun `a known modal id accepts that modal and other modals opened from a recorded component message`() {
        val observer = observer(modalId = "api-key")
        observer.componentMessageIds.add("menu")

        expect(observer.matchesModal("api-key", null)).toEqual(true)
        expect(observer.matchesModal("edit", "menu")).toEqual(true)
        expect(observer.matchesModal("void_lounge_auto_rankup", "post")).toEqual(false)
    }

    @Test
    fun `a known message accepts modals opened from it or from a recorded component message`() {
        val observer = observer(messageId = "menu")
        observer.componentMessageIds.add("next-menu")

        expect(observer.matchesModal("edit", "menu")).toEqual(true)
        expect(observer.matchesModal("edit", "next-menu")).toEqual(true)
        expect(observer.matchesModal("void_lounge_auto_rankup", "post")).toEqual(false)
        expect(observer.matchesModal("command-modal", null)).toEqual(false)
    }

    @Test
    fun `an observer without modal id or message accepts every modal of its user`() {
        expect(observer().matchesModal("anything", null)).toEqual(true)
        expect(observer().matchesModal("anything", "post")).toEqual(true)
    }

    @Test
    fun `a click is recorded only when it was routed to the same handler instance`() {
        val observer = observer(modalId = "api-key")
        observer.recordComponentMessage("instance", "menu")
        observer.recordComponentMessage("other", "other-menu")
        observer.recordComponentMessage(null, "null-menu")
        expect(observer.matchesModal("edit", "menu")).toEqual(true)
        expect(observer.matchesModal("edit", "other-menu")).toEqual(false)
        expect(observer.matchesModal("edit", "null-menu")).toEqual(false)

        val emptyInstance = observer(modalId = "api-key", uniqueId = "")
        emptyInstance.recordComponentMessage("", "menu")
        expect(emptyInstance.matchesModal("edit", "menu")).toEqual(false)
    }

    @Test
    fun `a re-registered listener keeps the recorded messages of the same handler instance only`() {
        val previous = observer(modalId = "api-key")
        previous.recordComponentMessage("instance", "menu")

        val sameInstance = observer(modalId = "next")
        sameInstance.keepComponentMessagesOf(previous)
        expect(sameInstance.matchesModal("edit", "menu")).toEqual(true)

        val otherInstance = observer(modalId = "next", uniqueId = "other")
        otherInstance.keepComponentMessagesOf(previous)
        expect(otherInstance.matchesModal("edit", "menu")).toEqual(false)
    }
}
