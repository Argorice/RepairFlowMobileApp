package com.argorice.repairflow.core

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class MessageTone { Info, Success, Error }

data class UserMessage(val text: UiText, val tone: MessageTone = MessageTone.Info)

/** App-wide snackbar queue: any screen can post, the shell shows. */
class Messenger {
    private val _messages = MutableSharedFlow<UserMessage>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val messages: SharedFlow<UserMessage> = _messages.asSharedFlow()

    fun show(text: UiText, tone: MessageTone = MessageTone.Info) {
        _messages.tryEmit(UserMessage(text, tone))
    }

    fun success(text: UiText) = show(text, MessageTone.Success)

    fun error(text: UiText) = show(text, MessageTone.Error)
}
