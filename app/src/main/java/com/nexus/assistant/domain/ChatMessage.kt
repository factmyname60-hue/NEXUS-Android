package com.nexus.assistant.domain

data class ChatMessage(
    val text: String,
    val fromUser: Boolean,
    val isError: Boolean = false
)
