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

import io.viascom.discord.bot.aluna.AlunaDispatchers
import io.viascom.discord.bot.aluna.bot.DiscordBot
import io.viascom.discord.bot.aluna.bot.handler.DiscordInteractionHandler
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.slf4j.Logger
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.reflect.KClass

/**
 * A registered listener that routes component or modal events to an interaction handler.
 *
 * @property modalId Modal observers only: the id of the modal the handler opened, when known.
 * @property messageId Modal observers only: the message whose components open the handler's modals, when known.
 */
public class ObserveInteraction(
    public val interaction: KClass<out DiscordInteractionHandler>,
    public val uniqueId: String?,
    public val startTime: LocalDateTime,
    public val duration: Duration,
    public val stayActive: Boolean = false,
    public val authorIds: ArrayList<String>? = null,
    public val interactionUserOnly: Boolean = false,
    public var timeoutTask: ScheduledFuture<*>? = null,
    public val modalId: String? = null,
    public val messageId: String? = null
) {

    /**
     * Whether a submitted modal is the one this modal observer waits for. Modal observers are keyed by user, so a
     * modal another feature opened for the same user must not reach this handler.
     *
     * With a [modalId], only a modal with that id matches. Otherwise, with a [messageId], only a modal opened from a
     * component on that message, or on a message [isMessageOfSameInteraction] accepts, matches. An observer with
     * neither matches every modal of its user.
     *
     * @param submittedModalId id of the submitted modal
     * @param sourceMessageId id of the message whose component opened the modal; null for a modal opened by a command
     * @param isMessageOfSameInteraction whether a message id is observed by the same interaction instance
     * @return true if the modal belongs to this observer
     */
    public fun matchesModal(submittedModalId: String, sourceMessageId: String?, isMessageOfSameInteraction: (String) -> Boolean): Boolean {
        if (modalId != null) {
            return submittedModalId == modalId
        }
        if (messageId == null) {
            return true
        }
        return sourceMessageId != null && (sourceMessageId == messageId || isMessageOfSameInteraction(sourceMessageId))
    }

    public companion object {
        public fun scheduleButtonTimeout(
            interaction: DiscordInteractionHandler,
            duration: Duration,
            messageId: String,
            discordBot: DiscordBot,
            logger: Logger
        ): ScheduledFuture<*> {
            return discordBot.messagesToObserveScheduledThreadPool.schedule({
                runBlocking(AlunaDispatchers.Internal) {
                    launch(AlunaDispatchers.Interaction) {
                        try {
                            interaction.handleOnButtonInteractionTimeout()
                        } catch (e: Exception) {
                            logger.debug("Could not run onButtonInteractionTimeout for interaction '${discordBot.getInteractionName(interaction)}'\n${e.stackTraceToString()}")
                        }
                    }
                    launch(AlunaDispatchers.Interaction) {
                        discordBot.removeMessageForButtonEvents(messageId)
                    }
                }
            }, duration.seconds, TimeUnit.SECONDS)
        }

        public fun scheduleStringSelectTimeout(
            interaction: DiscordInteractionHandler,
            duration: Duration,
            messageId: String,
            discordBot: DiscordBot,
            logger: Logger
        ): ScheduledFuture<*> {
            return discordBot.messagesToObserveScheduledThreadPool.schedule({
                runBlocking(AlunaDispatchers.Internal) {
                    launch(AlunaDispatchers.Interaction) {
                        try {
                            interaction.handleOnStringSelectInteractionTimeout()
                        } catch (e: Exception) {
                            logger.debug("Could not run onStringSelectInteractionTimeout for interaction '${discordBot.getInteractionName(interaction)}'\n${e.stackTraceToString()}")
                        }
                    }
                    launch(AlunaDispatchers.Interaction) {
                        discordBot.removeMessageForStringSelectEvents(messageId)
                    }
                }
            }, duration.seconds, TimeUnit.SECONDS)
        }

        public fun scheduleEntitySelectTimeout(
            interaction: DiscordInteractionHandler,
            duration: Duration,
            messageId: String,
            discordBot: DiscordBot,
            logger: Logger
        ): ScheduledFuture<*> {
            return discordBot.messagesToObserveScheduledThreadPool.schedule({
                runBlocking(AlunaDispatchers.Internal) {
                    launch(AlunaDispatchers.Interaction) {
                        try {
                            interaction.handleOnEntitySelectInteractionTimeout()
                        } catch (e: Exception) {
                            logger.debug("Could not run onEntitySelectInteractionTimeout for interaction '${discordBot.getInteractionName(interaction)}'\n${e.stackTraceToString()}")
                        }
                    }
                    launch(AlunaDispatchers.Interaction) {
                        discordBot.removeMessageForStringSelectEvents(messageId)
                    }
                }
            }, duration.seconds, TimeUnit.SECONDS)
        }

        public fun scheduleModalTimeout(
            interaction: DiscordInteractionHandler,
            duration: Duration,
            authorId: String,
            discordBot: DiscordBot,
            logger: Logger
        ): ScheduledFuture<*> {
            return discordBot.messagesToObserveScheduledThreadPool.schedule({
                runBlocking(AlunaDispatchers.Internal) {
                    launch(AlunaDispatchers.Interaction) {
                        try {
                            interaction.handleOnModalInteractionTimeout()
                        } catch (e: Exception) {
                            logger.debug("Could not run onModalInteractionTimeout for interaction '${discordBot.getInteractionName(interaction)}'\n${e.stackTraceToString()}")
                        }
                    }
                    launch(AlunaDispatchers.Interaction) {
                        discordBot.removeMessageForModalEvents(authorId)
                    }
                }
            }, duration.seconds, TimeUnit.SECONDS)
        }
    }


}
