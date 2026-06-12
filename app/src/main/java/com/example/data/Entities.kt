package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "servers")
data class Server(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val icon: String, // Double or single letters like "AP", "MC"
    val category: String, // e.g. "FPS Shooter", "MMORPG", "Sandbox"
    val inviteCode: String,
    val bannerColor: Int // Color representation for aesthetics
)

@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverId: Int, // Connects to Server.id
    val name: String, // e.g. "general", "cyber-tactics", "Lobby"
    val isVoice: Boolean = false, // True for voice, False for text chat
    val description: String = ""
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val channelId: Int, // Connects to Channel.id
    val senderName: String,
    val senderAvatar: String, // Base hex color code or initial
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "direct_messages")
data class DirectMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chatId: String, // Combined string identifier e.g. "me_gamer_pro" or "me_lfg_bot"
    val senderName: String,
    val recipientId: String, // e.g. "SniperQueen", "LFG_Bot"
    val encryptedContent: String, // AES-CBC Ciphertext
    val iv: String, // Base64 IV used for encryption
    val timestamp: Long = System.currentTimeMillis(),
    val encryptionKeyUsed: String // Record of key to show on screen
)
