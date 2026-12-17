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
import java.util.*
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
     * Modal observers only: messages whose button or select clicks Aluna routed to the same handler instance.
     * A modal opened from one of them belongs to this observer.
     */
    internal val componentMessageIds: MutableSet<String> = Collections.synchronizedSet(hashSetOf())

    /**
     * Modal observers only: records [messageId] in [componentMessageIds] when the clicked component's observer belongs to the
     * same handler instance as this one.
     *
     * @param componentUniqueId uniqueId of the observer the click was routed to
     * @param messageId id of the clicked message
     */
    @JvmSynthetic
    internal fun recordComponentMessage(componentUniqueId: String?, messageId: String) {
        if (isSameInstance(componentUniqueId)) componentMessageIds.add(messageId)
    }

    /**
     * Modal observers only: copies the [componentMessageIds] of [previous] into this observer when both belong to the same
     * handler instance, so a re-registered modal listener keeps the messages its handler's clicks came from.
     *
     * @param previous the modal observer this one replaces, if any
     */
    @JvmSynthetic
    internal fun keepComponentMessagesOf(previous: ObserveInteraction?) {
        if (previous != null && isSameInstance(previous.uniqueId)) {
            // Iterating a synchronized set needs its lock: a click can record into previous at the same time.
            val recorded = synchronized(previous.componentMessageIds) { previous.componentMessageIds.toList() }
            componentMessageIds.addAll(recorded)
        }
    }

    // An empty uniqueId is not an instance identity: InteractionScope can hand out "".
    private fun isSameInstance(otherUniqueId: String?): Boolean = !uniqueId.isNullOrEmpty() && uniqueId == otherUniqueId

    /**
     * Whether a submitted modal is one this modal observer waits for. Modal observers are keyed by user, so a
     * modal another feature opened for the same user must not reach this handler.
     *
     * A modal matches when its id equals [modalId], or when it was opened from [messageId] or from one of the
     * [componentMessageIds]. An observer with neither [modalId] nor [messageId] matches every modal of its user.
     *
     * @param submittedModalId id of the submitted modal
     * @param sourceMessageId id of the message whose component opened the modal; null for a modal opened by a command
     * @return true if the modal belongs to this observer
     */
    public fun matchesModal(submittedModalId: String, sourceMessageId: String?): Boolean {
        if (modalId != null && submittedModalId == modalId) return true
        if (modalId == null && messageId == null) return true
        return sourceMessageId != null && (sourceMessageId == messageId || sourceMessageId in componentMessageIds)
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
