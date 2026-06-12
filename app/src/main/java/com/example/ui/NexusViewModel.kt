package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.crypto.CryptoEngine
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

// Representation of simulated voice channel active members
data class VoiceMember(
    val name: String,
    val initial: String,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val avatarColor: Int
)

class NexusViewModel(
    application: Application,
    private val repository: NexusRepository
) : AndroidViewModel(application) {

    // Central UI Navigation list/detail model
    private val _currentScreen = MutableStateFlow<Screen>(Screen.ChannelChat)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Server Selection State
    val allServers: StateFlow<List<Server>> = repository.allServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedServer = MutableStateFlow<Server?>(null)
    val selectedServer: StateFlow<Server?> = _selectedServer.asStateFlow()

    // Channels State
    val serverChannels: StateFlow<List<Channel>> = _selectedServer
        .flatMapLatest { server ->
            if (server != null) repository.getChannelsForServer(server.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedChannel = MutableStateFlow<Channel?>(null)
    val selectedChannel: StateFlow<Channel?> = _selectedChannel.asStateFlow()

    // Public Chat Messages State
    val channelMessages: StateFlow<List<Message>> = _selectedChannel
        .flatMapLatest { channel ->
            if (channel != null && !channel.isVoice) repository.getMessagesForChannel(channel.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Direct Messages (DMs) Selection State
    private val _selectedDMRecipient = MutableStateFlow<String>("GamerPro") // GamerPro, SniperQueen, LFG_Bot
    val selectedDMRecipient: StateFlow<String> = _selectedDMRecipient.asStateFlow()

    val directMessages: StateFlow<List<DirectMessage>> = _selectedDMRecipient
        .flatMapLatest { recipient ->
            repository.getDirectMessages(recipient)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Direct Message Decryption Passwords / Secret Key Inputs
    private val _dmPassphrases = MutableStateFlow<Map<String, String>>(
        mapOf(
            "GamerPro" to "GamerSecure123",
            "SniperQueen" to "SniperSecure456",
            "LFG_Bot" to "GamingAI"
        )
    )
    val dmPassphrases: StateFlow<Map<String, String>> = _dmPassphrases.asStateFlow()

    // Active connection state for simulated Real-time Voice Session
    private val _activeVoiceChannel = MutableStateFlow<Channel?>(null)
    val activeVoiceChannel: StateFlow<Channel?> = _activeVoiceChannel.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isDeafened = MutableStateFlow(false)
    val isDeafened: StateFlow<Boolean> = _isDeafened.asStateFlow()

    private val _isNoiseSuppressed = MutableStateFlow(true)
    val isNoiseSuppressed: StateFlow<Boolean> = _isNoiseSuppressed.asStateFlow()

    private val _isScreenSharing = MutableStateFlow(false)
    val isScreenSharing: StateFlow<Boolean> = _isScreenSharing.asStateFlow()

    private val _voiceMembers = MutableStateFlow<List<VoiceMember>>(emptyList())
    val voiceMembers: StateFlow<List<VoiceMember>> = _voiceMembers.asStateFlow()

    // AI Bot Gemini loading state
    private val _isGeminiLoading = MutableStateFlow(false)
    val isGeminiLoading: StateFlow<Boolean> = _isGeminiLoading.asStateFlow()

    // Drawer state (useful for single-screen drawer animations on mobile)
    private val _isDrawerOpen = MutableStateFlow(true)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    // Voice channel speaking loops job
    private var voiceFluctuationJob: Job? = null

    // OkHttp Client configured for Gemini API
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    init {
        // Pre-populate DB if empty
        viewModelScope.launch {
            repository.ensureDefaultDataPopulated()
            // Set first server and channel as default selections
            allServers.firstOrNull()?.firstOrNull()?.let { server ->
                selectServer(server)
            }
        }
    }

    fun selectServer(server: Server) {
        _selectedServer.value = server
        viewModelScope.launch {
            // Select first text-channel of this server as default
            val channels = repository.getChannelsForServer(server.id).first()
            val textChannel = channels.firstOrNull { !it.isVoice }
            if (textChannel != null) {
                _selectedChannel.value = textChannel
            } else {
                _selectedChannel.value = channels.firstOrNull()
            }
        }
    }

    fun selectChannel(channel: Channel) {
        if (channel.isVoice) {
            joinVoiceChannel(channel)
        } else {
            _selectedChannel.value = channel
            _currentScreen.value = Screen.ChannelChat
            _isDrawerOpen.value = false
        }
    }

    fun selectDMRecipient(recipient: String) {
        _selectedDMRecipient.value = recipient
        _currentScreen.value = Screen.DirectMessages
        _isDrawerOpen.value = false
    }

    fun setDMPassphrase(recipient: String, key: String) {
        val updated = _dmPassphrases.value.toMutableMap()
        updated[recipient] = key
        _dmPassphrases.value = updated
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
        _isDrawerOpen.value = false
    }

    fun setDrawerOpen(isOpen: Boolean) {
        _isDrawerOpen.value = isOpen
    }

    // Public Message Action
    fun sendPublicMessage(content: String) {
        if (content.isBlank()) return
        val channel = _selectedChannel.value ?: return
        viewModelScope.launch {
            repository.addPublicMessage(channel.id, "Me", content, "ME")
        }
    }

    // Direct Message (Encrypted) Action
    fun sendDirectMessage(recipient: String, content: String) {
        if (content.isBlank()) return
        val password = _dmPassphrases.value[recipient] ?: "GamerSecure"
        val chatId = recipient // simple symmetric thread ID match

        viewModelScope.launch {
            // 1. Insert user encrypted message
            repository.addEncryptedDM(
                chatId = chatId,
                senderName = "Me",
                recipientId = recipient,
                plainText = content,
                encryptionKey = password
            )

            // 2. If LFG_Bot, trigger Gemini AI gaming agent response
            if (recipient == "LFG_Bot") {
                triggerGeminiAIResponse(content, password)
            } else {
                // Mock responses for standard players to simulate a live community
                triggerFriendMockResponse(recipient, content, password)
            }
        }
    }

    // Create custom servers
    fun createServer(name: String, category: String, inviteCode: String) {
        viewModelScope.launch {
            val shortIcon = if (name.length >= 2) name.substring(0, 2).uppercase() else name.uppercase()
            val serverId = repository.insertServer(
                Server(
                    name = name,
                    icon = shortIcon,
                    category = category,
                    inviteCode = inviteCode.ifEmpty { "invite-${(100..999).random()}" },
                    bannerColor = listOf(0xFF5865F2, 0xFF23A55A, 0xFFF0B232, 0xFFEB459E)[(0..3).random()].toInt()
                )
            ).toInt()

            // Automatically add landing text and voice channels
            val tcId = repository.insertChannel(Channel(serverId = serverId, name = "general-chat", description = "Gaming chat for custom server"))
            val vcId = repository.insertChannel(Channel(serverId = serverId, name = "🔊 Custom Room", isVoice = true, description = "Voice chats"))

            // Instantly select the server
            val all = repository.allServers.first()
            all.find { it.id == serverId }?.let {
                selectServer(it)
            }
        }
    }

    // Real-Time Voice Channel Actions
    fun joinVoiceChannel(channel: Channel) {
        if (!channel.isVoice) return
        _activeVoiceChannel.value = channel
        _currentScreen.value = Screen.VoiceActive

        // Spawn mock gaming buddies in voice
        val colors = listOf(0xFF5865F2, 0xFF23A55A, 0xFFF0B232, 0xFFEB459E, 0xFF99AAB5, 0xFFFF73FA)
        val buddies = when {
            channel.name.contains("Squad") -> listOf(
                VoiceMember("GamerPro", "GP", avatarColor = colors[0].toInt()),
                VoiceMember("SniperQueen", "SQ", avatarColor = colors[3].toInt()),
                VoiceMember("PixelArtisan", "PA", avatarColor = colors[2].toInt())
            )
            channel.name.contains("Afterlife") -> listOf(
                VoiceMember("CyberNetrunner", "CN", avatarColor = colors[1].toInt()),
                VoiceMember("PhantomV", "PV", avatarColor = colors[4].toInt())
            )
            channel.name.contains("Redstone") -> listOf(
                VoiceMember("MineCrafty", "MC", avatarColor = colors[2].toInt()),
                VoiceMember("Steve99", "S9", avatarColor = colors[5].toInt())
            )
            else -> listOf(
                VoiceMember("GuildMaster", "GM", avatarColor = colors[0].toInt()),
                VoiceMember("HealerGamer", "HG", avatarColor = colors[3].toInt()),
                VoiceMember("TankGamer", "TG", avatarColor = colors[1].toInt())
            )
        }
        _voiceMembers.value = buddies

        // Cancel existing voice loops and start the dynamic speaking fluctuation loops!
        voiceFluctuationJob?.cancel()
        voiceFluctuationJob = viewModelScope.launch {
            while (true) {
                delay((1500..4000).random().toLong()) // wait randomized interval
                if (!_isDeafened.value) {
                    val currentList = _voiceMembers.value.toMutableList()
                    if (currentList.isNotEmpty()) {
                        // Switch speaker states randomly to create lively glowing speaker ring UI!
                        val randomIdx = (0 until currentList.size).random()
                        val member = currentList[randomIdx]
                        currentList[randomIdx] = member.copy(isSpeaking = !member.isSpeaking)
                        _voiceMembers.value = currentList
                    }
                }
            }
        }
    }

    fun leaveVoiceChannel() {
        _activeVoiceChannel.value = null
        _voiceMembers.value = emptyList()
        voiceFluctuationJob?.cancel()
        voiceFluctuationJob = null
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun toggleDeafen() {
        val newDeafen = !_isDeafened.value
        _isDeafened.value = newDeafen
        if (newDeafen) {
            // Silence all other speaking buddies temporarily
            val silent = _voiceMembers.value.map { it.copy(isSpeaking = false) }
            _voiceMembers.value = silent
        }
    }

    fun toggleNoiseSuppression() {
        _isNoiseSuppressed.value = !_isNoiseSuppressed.value
    }

    fun toggleScreenSharing() {
        _isScreenSharing.value = !_isScreenSharing.value
    }

    // Call external Gemini API directly
    private suspend fun triggerGeminiAIResponse(prompt: String, secretKey: String) {
        _isGeminiLoading.value = true
        
        // Retrieve key safely from BuildConfig (managed via Secrets panel)
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        // Detect if key is placeholder or empty
        val isKeyInvalid = apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY"

        if (isKeyInvalid) {
            // Graceful response guiding user step by step on how to setup Gemini API securely!
            delay(1500) // Simulating network lag
            val offlineTip = getGamingTipOfflineFallback(prompt)
            val warningResponse = """
                🤖 **Beep Boop! I am LFG_Bot - Gaming AI Companion!**
                
                I see you sent me a message, but the **GEMINI_API_KEY** is currently not configured or is using the local placeholder.
                
                🔐 **How to configure your API Key Securely:**
                1. Look at the **Secrets panel** in the Google AI Studio UI sidebar.
                2. Enter your custom Google Gemini API Key in the `GEMINI_API_KEY` slot.
                3. Your key will be securely fetched by `BuildConfig` at runtime.
                4. Send a new message, and I will reply using real-time generative intelligence!
                
                🎮 **In the meantime, here is my offline advisor response to your prompt:**
                $offlineTip
            """.trimIndent()

            repository.addEncryptedDM(
                chatId = "LFG_Bot",
                senderName = "LFG_Bot",
                recipientId = "Me",
                plainText = warningResponse,
                encryptionKey = secretKey
            )
            _isGeminiLoading.value = false
            return
        }

        // Call real Gemini API if key is populated!
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val systemInstruction = "You are LFG_Bot, an elite gaming expert in the Nexus chat app. Respond in a friendly, enthusiastic, professional gamer tone. Use emojis, tactical abbreviations, bullet lists, and keep responses highly engaging and helpful to a gamer."
                
                val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
                
                val requestJson = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", prompt)
                                })
                            })
                        })
                    })
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", systemInstruction)
                            })
                        })
                    })
                }

                val body = requestJson.toString().toRequestBody("application/json".toMediaType())
                
                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string() ?: ""
                        val replyText = parseGeminiResponse(responseBody)
                        
                        // Add response to SQLite DM (Encrypted)
                        repository.addEncryptedDM(
                            chatId = "LFG_Bot",
                            senderName = "LFG_Bot",
                            recipientId = "Me",
                            plainText = replyText,
                            encryptionKey = secretKey
                        )
                    } else {
                        throw IOException("Gemini API returned error code ${response.code}: ${response.message}")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Graceful fallback on network glitch or parsing failures
                val errorFallback = "🎮 **LFG_Bot API Comms Error:** Unable to reach Gemini core servers. Make sure your internet connectivity is stable and your API key is correctly authorized.\n\n*Recoil/Map Tip:* Focus on centering crosshairs before ADSing!"
                repository.addEncryptedDM(
                    chatId = "LFG_Bot",
                    senderName = "LFG_Bot",
                    recipientId = "Me",
                    plainText = errorFallback,
                    encryptionKey = secretKey
                )
            } finally {
                _isGeminiLoading.value = false
            }
        }
    }

    private fun parseGeminiResponse(jsonString: String): String {
        return try {
            val root = JSONObject(jsonString)
            val candidates = root.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            parts.getJSONObject(0).getString("text")
        } catch (e: Exception) {
            "Gamer AI received your message, but had difficulty decoding the network stream contents. Try again!"
        }
    }

    // Sells gamer details offline when key is empty
    private fun getGamingTipOfflineFallback(prompt: String): String {
        val query = prompt.lowercase()
        return when {
            query.contains("apex") || query.contains("legends") -> """
                ⚔️ **Apex Legends Tactics:**
                • **Shield Swapping:** Prioritize swapping shields from deathboxes mid-fight instead of healing. This matches 125HP instantly under pressure!
                • **Mantle Jumping:** Work on slide-jumping off ledges or zipline bouncing to surprise vertical-holding opponents.
                • **Team Composition:** Pair a controller legends (Catalyst/Watts) with a skirmisher (Pathfinder/Valkyrie) to scout rings and claim early power-spots.
            """.trimIndent()
            query.contains("cyberpunk") || query.contains("2077") -> """
                🌆 **Cyberpunk Netrunner Advice:**
                • **System Collapse combo:** Use memory wipe (tier 4) followed by system collapse (tier 5) to quietly eliminate cyber-psychos without triggering any tracers.
                • **Melee Dash:** Speccing into Reflexes 15+ allows you to use Air Dash with the katana to close gaps instantly!
            """.trimIndent()
            query.contains("minecraft") -> """
                🧱 **Minecraft Building Tips:**
                • **Redstone Optimization:** Keep redstone dust wires separated to avoid tick-lag, and employ observers for compact multi-item sorting engines.
                • **Texture Blending:** Blend cobblestone, mossy stones, and stone bricks together in castle defenses to break up flat, monotone grey walls.
            """.trimIndent()
            else -> """
                🎮 **General Gaming Recommendation:**
                • Keep your gaming DPI around 400-800 with an in-game sens multiplier of 1.2 to 2.5. Lower sensitivities increase muscle-memory precision and crosshair tracking significantly!
                • Always take a 5-minute movement break every 2 hours of gameplay to retain optimal reaction speeds.
            """.trimIndent()
        }
    }

    private suspend fun triggerFriendMockResponse(friend: String, userMsg: String, secretKey: String) {
        delay(1800) // Simulating real typing lag
        val responseText = when (friend) {
            "GamerPro" -> {
                val replies = listOf(
                    "Nice one! Let's get on the voice channel and run some games.",
                    "Damn, that sounds perfect. Did you save that strategy layout?",
                    "Agreed, we should double check if SniperQueen is ready too.",
                    "Wait, I just ran tests on our tournament loadouts and everything is set! Let's conquer the ranks."
                )
                replies[(0 until replies.size).random()]
            }
            "SniperQueen" -> {
                val replies = listOf(
                    "Locked and loaded. Got my scope clear on the arena lines.",
                    "I see you! Let me check standard squad voice channel. I am hopping in.",
                    "That encryption protocol is super dope, keep the security key tight!",
                    "Awesome. Let me know when we queue up."
                )
                replies[(0 until replies.size).random()]
            }
            else -> "Hey there! I got your message. Talk more on voice chat!"
        }

        repository.addEncryptedDM(
            chatId = friend,
            senderName = friend,
            recipientId = "Me",
            plainText = responseText,
            encryptionKey = secretKey
        )
    }
}

// Navigation Screens
sealed class Screen {
    object ChannelChat : Screen()
    object DirectMessages : Screen()
    object VoiceActive : Screen()
    object ServerCustomCreate : Screen()
}

// ViewModel Factory
class NexusViewModelFactory(
    private val application: Application,
    private val repository: NexusRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NexusViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NexusViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
