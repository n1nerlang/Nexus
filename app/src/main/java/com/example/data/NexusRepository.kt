package com.example.data

import com.example.crypto.CryptoEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NexusRepository(private val dao: NexusDao) {

    // Server-level Flows
    val allServers: Flow<List<Server>> = dao.getAllServers()

    // Channel-level Flows
    fun getChannelsForServer(serverId: Int): Flow<List<Channel>> {
        return dao.getChannelsForServer(serverId)
    }

    // Message-level Flows (Public server chats)
    fun getMessagesForChannel(channelId: Int): Flow<List<Message>> {
        return dao.getMessagesForChannel(channelId)
    }

    // Direct Messages (Encrypted private chats)
    fun getDirectMessages(chatId: String): Flow<List<DirectMessage>> {
        return dao.getDirectMessages(chatId)
    }

    // Database Actions
    suspend fun insertServer(server: Server): Long = withContext(Dispatchers.IO) {
        dao.insertServer(server)
    }

    suspend fun insertChannel(channel: Channel): Long = withContext(Dispatchers.IO) {
        dao.insertChannel(channel)
    }

    suspend fun addPublicMessage(channelId: Int, senderName: String, content: String, avatarHex: String = ""): Long = withContext(Dispatchers.IO) {
        val avatar = avatarHex.ifEmpty { 
            val initials = if (senderName.length >= 2) senderName.substring(0, 2).uppercase() else senderName.uppercase()
            initials
        }
        val msg = Message(
            channelId = channelId,
            senderName = senderName,
            senderAvatar = avatar,
            content = content
        )
        dao.insertMessage(msg)
    }

    suspend fun addEncryptedDM(
        chatId: String,
        senderName: String,
        recipientId: String,
        plainText: String,
        encryptionKey: String
    ): Long = withContext(Dispatchers.IO) {
        val (cipher, iv) = CryptoEngine.encrypt(plainText, encryptionKey)
        val dm = DirectMessage(
            chatId = chatId,
            senderName = senderName,
            recipientId = recipientId,
            encryptedContent = cipher,
            iv = iv,
            encryptionKeyUsed = encryptionKey
        )
        dao.insertDirectMessage(dm)
    }

    suspend fun deleteServer(serverId: Int) = withContext(Dispatchers.IO) {
        dao.deleteServerById(serverId)
    }

    /**
     * Checks if room has server instances; if empty, pre-populate default gamer server ecosystems
     */
    suspend fun ensureDefaultDataPopulated() = withContext(Dispatchers.IO) {
        val existing = dao.getAllServers().first()
        if (existing.isEmpty()) {
            // 1. Insert Default Gaming Servers
            val serverAId = dao.insertServer(
                Server(
                    name = "Apex Legends Hub",
                    icon = "AP",
                    category = "FPS Shooter",
                    inviteCode = "apex-squad-303",
                    bannerColor = 0xFFF23F43.toInt() // Red banner
                )
            ).toInt()

            val serverBId = dao.insertServer(
                Server(
                    name = "Cyberpunk Lounge",
                    icon = "CP",
                    category = "Cyberpunk RPG",
                    inviteCode = "cyber-neon-2077",
                    bannerColor = 0xFFF0B232.toInt() // Neon yellow
                )
            ).toInt()

            val serverCId = dao.insertServer(
                Server(
                    name = "Minecraft Realm",
                    icon = "MC",
                    category = "Sandbox Survival",
                    inviteCode = "block-builder-999",
                    bannerColor = 0xFF23A55A.toInt() // Builder Green
                )
            ).toInt()

            val serverDId = dao.insertServer(
                Server(
                    name = "MMO Raid Guild",
                    icon = "MM",
                    category = "Raid MMO RPG",
                    inviteCode = "guild-raid-alliance",
                    bannerColor = 0xFF5865F2.toInt() // Blurple
                )
            ).toInt()

            // 2. Populate Channels for Server A (Apex Legends)
            val c1Id = dao.insertChannel(Channel(serverId = serverAId, name = "landing-rules", description = "Server rules and conduct")).toInt()
            val c2Id = dao.insertChannel(Channel(serverId = serverAId, name = "apex-ranked-lfg", description = "Find diamond/master squad members")).toInt()
            val c3Id = dao.insertChannel(Channel(serverId = serverAId, name = "patch-leaks", description = "Apex Legends season updates and datamining notes")).toInt()
            val c4Id = dao.insertChannel(Channel(serverId = serverAId, name = "🔊 Squad Comms 1", isVoice = true, description = "Voice comms for Squad 1")).toInt()
            val c5Id = dao.insertChannel(Channel(serverId = serverAId, name = "🔊 Squad Comms 2", isVoice = true, description = "Voice comms for Squad 2")).toInt()
            val c6Id = dao.insertChannel(Channel(serverId = serverAId, name = "🔊 Pro Grind Lounge", isVoice = true, description = "Tournament practice only")).toInt()

            // 3. Populate Channels for Server B (Cyberpunk)
            val c7Id = dao.insertChannel(Channel(serverId = serverBId, name = "neon-streets", description = "General cyberpunk aesthetic chatter")).toInt()
            val c8Id = dao.insertChannel(Channel(serverId = serverBId, name = "cracked-builds", description = "Perfect netrunner and katana build codes")).toInt()
            val c9Id = dao.insertChannel(Channel(serverId = serverBId, name = "🔊 Afterlife Club", isVoice = true, description = "Grab your Johnny Silverhand drink here")).toInt()

            // 4. Populate Channels for Server C (Minecraft)
            val c10Id = dao.insertChannel(Channel(serverId = serverCId, name = "crafting-chat", description = "Main realm chat")).toInt()
            val c11Id = dao.insertChannel(Channel(serverId = serverCId, name = "coordinates", description = "Coordinate logs for nether portals & temples")).toInt()
            val c12Id = dao.insertChannel(Channel(serverId = serverCId, name = "🔊 Redstone Cave", isVoice = true, description = "Designing complex mechanics together")).toInt()

            // 5. Populate Channels for Server D (MMO Raid Guild)
            val c13Id = dao.insertChannel(Channel(serverId = serverDId, name = "announcements", description = "Official raid event sign-ups")).toInt()
            val c14Id = dao.insertChannel(Channel(serverId = serverDId, name = "item-trading", description = "Sell loot cards and high tier armor items")).toInt()
            val c15Id = dao.insertChannel(Channel(serverId = serverDId, name = "🔊 Main Raid Comms", isVoice = true, description = "Tactics comms for weekly boss fights")).toInt()
            val c16Id = dao.insertChannel(Channel(serverId = serverDId, name = "🔊 Tavern Fireplace", isVoice = true, description = "Chillin and tellin stories")).toInt()

            // 6. Populate default Apex messages for a full experience
            dao.insertMessage(Message(channelId = c2Id, senderName = "GamerPro", senderAvatar = "GP", content = "Need one more for Diamond rank push! Playing Gibraltar/Caustic main."))
            dao.insertMessage(Message(channelId = c2Id, senderName = "SniperQueen", senderAvatar = "SQ", content = "I can join, I have a mean Vantage sniper run on Storm Point! Add me up."))
            dao.insertMessage(Message(channelId = c2Id, senderName = "PixelArtisan", senderAvatar = "PA", content = "Good luck guys! I am stuck in Platinum forever 😂"))

            dao.insertMessage(Message(channelId = c3Id, senderName = "InformationBot", senderAvatar = "IB", content = "🚨 Patch 21.4 balance adjustment leaked! Havoc rifle horizontal recoil increased by 12%."))
            dao.insertMessage(Message(channelId = c3Id, senderName = "GamerPro", senderAvatar = "GP", content = "No way! They keep nerfing our favorite energy weapons."))

            // 7. Populate default Cyberpunk messages
            dao.insertMessage(Message(channelId = c8Id, senderName = "PixelArtisan", senderAvatar = "PA", content = "Try Sandevistan + Apogee + Falcon cyberdeck. You literally move in frozen time, totally broken!"))

            // 8. Populate a few encrypted Direct Messages explaining how the encryption works
            // Default Friends conversations:
            // GamerPro (use key: "GamerSecure123")
            val p1 = CryptoEngine.encrypt("Welcome to Nexus Direct Message! Use our default shared key 'GamerSecure123' to encrypt and decrypt our conversation.", "GamerSecure123")
            dao.insertDirectMessage(DirectMessage(chatId = "GamerPro", senderName = "GamerPro", recipientId = "Me", encryptedContent = p1.first, iv = p1.second, encryptionKeyUsed = "GamerSecure123"))

            val p2 = CryptoEngine.encrypt("Did you catch the strategy document? Make sure our encrypt password is correct or the text will remain scrambled!", "GamerSecure123")
            dao.insertDirectMessage(DirectMessage(chatId = "GamerPro", senderName = "GamerPro", recipientId = "Me", encryptedContent = p2.first, iv = p2.second, encryptionKeyUsed = "GamerSecure123"))

            // SniperQueen (use key: "SniperSecure456")
            val p3 = CryptoEngine.encrypt("Hey, got our custom tournament server password ready under code 'SniperSecure456'. Let's communicate safely.", "SniperSecure456")
            dao.insertDirectMessage(DirectMessage(chatId = "SniperQueen", senderName = "SniperQueen", recipientId = "Me", encryptedContent = p3.first, iv = p3.second, encryptionKeyUsed = "SniperSecure456"))

            // LFG_Bot (default shared key: "GamingAI")
            val p4 = CryptoEngine.encrypt("Greeting, Fellow Gamer! Let's chat securely. I am powered by Gemini. Ask me any gamedev, walkthrough, or layout advice!", "GamingAI")
            dao.insertDirectMessage(DirectMessage(chatId = "LFG_Bot", senderName = "LFG_Bot", recipientId = "Me", encryptedContent = p4.first, iv = p4.second, encryptionKeyUsed = "GamingAI"))
        }
    }
}
