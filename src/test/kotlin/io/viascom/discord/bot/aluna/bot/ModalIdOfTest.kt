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

package io.viascom.discord.bot.aluna.bot

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import io.mockk.every
import io.mockk.mockk
import net.dv8tion.jda.api.interactions.callbacks.IModalCallback
import net.dv8tion.jda.api.modals.Modal
import net.dv8tion.jda.api.requests.RestAction
import net.dv8tion.jda.internal.interactions.InteractionImpl
import net.dv8tion.jda.internal.requests.restaction.interactions.ModalCallbackActionImpl
import org.junit.jupiter.api.Test

/** Pins the private JDA field [modalIdOf] reads, so a JDA upgrade that moves it fails here instead of in production. */
class ModalIdOfTest {

    @Test
    fun `reads the id of the modal a modal reply opens`() {
        val callback = mockk<InteractionImpl>(relaxed = true, moreInterfaces = arrayOf(IModalCallback::class)) {
            every { id } returns "1"
            every { token } returns "token"
        }
        val modal = mockk<Modal> { every { id } returns "api-key" }

        expect(modalIdOf(ModalCallbackActionImpl(callback as IModalCallback, modal))).toEqual("api-key")
    }

    @Test
    fun `returns null for any other action`() {
        expect(modalIdOf(mockk<RestAction<Void>>())).toEqual(null)
    }
}
