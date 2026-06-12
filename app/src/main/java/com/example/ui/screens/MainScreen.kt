package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.crypto.CryptoEngine
import com.example.data.Channel
import com.example.data.DirectMessage
import com.example.data.Message
import com.example.data.Server
import com.example.ui.NexusViewModel
import com.example.ui.Screen
import com.example.ui.VoiceMember
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun MainScreen(viewModel: NexusViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val activeVoiceChannel by viewModel.activeVoiceChannel.collectAsStateWithLifecycle()
    val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()

    // Responsive adaptation: Check screen width
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 680

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Desktop / Wide Layout: Server Bar + Navigation Drawer are permanently visible
        if (isWideScreen) {
            ServerSidebar(viewModel = viewModel)
            VerticalDivider(color = ImmersiveBorder, thickness = 1.dp)
            NavigationDrawer(viewModel = viewModel, modifier = Modifier.width(240.dp))
            VerticalDivider(color = ImmersiveBorder, thickness = 1.dp)
            Box(modifier = Modifier.weight(1f)) {
                MainContentArea(viewModel = viewModel, currentScreen = currentScreen)
            }
        } else {
            // Mobile Layout: Side drawer opens dynamically with horizontal drawer slide-ins!
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Main Chat/DM display takes up the screen
                    Box(modifier = Modifier.weight(1f)) {
                        MainContentArea(viewModel = viewModel, currentScreen = currentScreen)
                    }
                }

                // Temporary Drawer Overlay
                if (isDrawerOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                            .clickable { viewModel.setDrawerOpen(false) }
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(310.dp)
                                .clickable(enabled = false) {},
                            color = ChannelBarBg,
                            tonalElevation = 8.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                ServerSidebar(viewModel = viewModel)
                                NavigationDrawer(viewModel = viewModel, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServerSidebar(viewModel: NexusViewModel) {
    val servers by viewModel.allServers.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(72.dp)
            .background(ServerBarBg)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Direct Messages icon button
        val isDMSelected = currentScreen == Screen.DirectMessages
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            // Left active pill for DM Core
            if (isDMSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(4.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(Color.White)
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(if (isDMSelected) RoundedCornerShape(14.dp) else CircleShape)
                    .background(if (isDMSelected) DiscordBlurple else BubbleSelf)
                    .clickable {
                        viewModel.selectDMRecipient("GamerPro")
                    }
                    .testTag("dm_tab_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Direct Messages Logo",
                    tint = if (isDMSelected) Color(0xFF003355) else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .width(32.dp)
                .height(2.dp)
                .background(BubbleSelf.copy(alpha = 0.5f))
        )

        // List Gaming Servers
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(servers) { server ->
                val isSelected = selectedServer?.id == server.id && currentScreen != Screen.DirectMessages
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Left Active Indicator Pill sitting exactly on the border
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(4.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(Color.White)
                        )
                    }

                    // Server Logo Badge
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(if (isSelected) RoundedCornerShape(14.dp) else CircleShape)
                            .background(Color(server.bannerColor))
                            .clickable {
                                viewModel.selectServer(server)
                            }
                            .testTag("server_item_${server.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = server.icon,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Add Custom Server button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(BubbleSelf)
                .clickable {
                    viewModel.navigateTo(Screen.ServerCustomCreate)
                }
                .testTag("add_server_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Create Server Icon",
                tint = DiscordGreen,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun NavigationDrawer(viewModel: NexusViewModel, modifier: Modifier = Modifier) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val channels by viewModel.serverChannels.collectAsStateWithLifecycle()
    val selectedChannel by viewModel.selectedChannel.collectAsStateWithLifecycle()
    val selectedDMRecipient by viewModel.selectedDMRecipient.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(ChannelBarBg)
    ) {
        if (currentScreen == Screen.DirectMessages) {
            // Direct Messages List Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Nexus DM Core",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Text(
                    text = "🔒 Encrypted Private Chats",
                    fontSize = 11.sp,
                    color = DiscordGreen,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text(
                        text = "DIRECT MESSAGES",
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                val dms = listOf(
                    Triple("GamerPro", "GP", 0xFF5865F2),
                    Triple("SniperQueen", "SQ", 0xFFEB459E),
                    Triple("LFG_Bot", "🤖", 0xFF23A55A)
                )

                items(dms) { dm ->
                    val isSelected = selectedDMRecipient == dm.first
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) BubbleSelf else Color.Transparent)
                            .clickable {
                                viewModel.selectDMRecipient(dm.first)
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Gamer circle avatar with online indicator dot
                        Box(modifier = Modifier.size(34.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(dm.third)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dm.second,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            // Online Indicator dot
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(DiscordGreen)
                                    .border(1.5.dp, ChannelBarBg, CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = dm.first,
                                color = if (isSelected) Color.White else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                            if (dm.first == "LFG_Bot") {
                                Text(
                                    text = "Certified AI Companion",
                                    fontSize = 9.sp,
                                    color = DiscordYellow
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Selected Server Channel Drawer
            selectedServer?.let { server ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = server.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "🎮 ${server.category}",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

                val textChannels = channels.filter { !it.isVoice }
                val voiceChannels = channels.filter { it.isVoice }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    // Text Channels List
                    if (textChannels.isNotEmpty()) {
                        item {
                            Text(
                                text = "TEXT CHANNELS",
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        items(textChannels) { channel ->
                            val isSelected = selectedChannel?.id == channel.id && currentScreen == Screen.ChannelChat
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) BubbleSelf else Color.Transparent)
                                    .clickable {
                                        viewModel.selectChannel(channel)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#",
                                    color = if (isSelected) Color.White else TextSecondary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Light
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = channel.name,
                                    color = if (isSelected) Color.White else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }

                    // Voice Channels List
                    if (voiceChannels.isNotEmpty()) {
                        item {
                            Text(
                                text = "VOICE CHANNELS",
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        items(voiceChannels) { channel ->
                            val isActive = viewModel.activeVoiceChannel.collectAsStateWithLifecycle().value?.id == channel.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) BubbleSelf else Color.Transparent)
                                    .then(
                                        if (isActive) Modifier.border(
                                            1.dp,
                                            AccentBorder.copy(alpha = 0.6f),
                                            RoundedCornerShape(12.dp)
                                        ) else Modifier
                                    )
                                    .clickable {
                                        viewModel.selectChannel(channel)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🔊",
                                    color = if (isActive) DiscordBlurple else TextSecondary,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = channel.name.replace("🔊 ", ""),
                                    color = if (isActive) DiscordBlurple else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isActive) {
                                    // E2EE Lock Badge matching design spec
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DiscordBlurple.copy(alpha = 0.1f))
                                            .border(1.dp, DiscordBlurple.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Secure Lock",
                                            tint = DiscordBlurple,
                                            modifier = Modifier.size(8.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "E2EE",
                                            color = DiscordBlurple,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Persistent User Control Panel / Status at bottom of Drawer
        UserStatusFooter(viewModel = viewModel)
    }
}

@Composable
fun UserStatusFooter(viewModel: NexusViewModel) {
    val activeVoiceChannel by viewModel.activeVoiceChannel.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isDeafened by viewModel.isDeafened.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChannelBarBg)
    ) {
        HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
        // Persistent Miniature Active Voice connection status if connected
        activeVoiceChannel?.let { voice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DiscordGreen.copy(alpha = 0.12f))
                    .clickable { viewModel.navigateTo(Screen.VoiceActive) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(DiscordGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Connected",
                        color = DiscordGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = voice.name.replace("🔊 ", ""),
                        color = TextPrimary.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Call Disconnect short button
                IconButton(
                    onClick = { viewModel.leaveVoiceChannel() },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Disconnect Code",
                        tint = DiscordRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
        }

        // User profile and microphone controller
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Circle Profile Image
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DiscordBlurple),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ME",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Me (Gamer)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Online",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }

            // Quick Mute / Deafen controls
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text(
                        text = if (isMuted) "🎤❌" else "🎤",
                        fontSize = 13.sp
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleDeafen() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text(
                        text = if (isDeafened) "🎧❌" else "🎧",
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MainContentArea(viewModel: NexusViewModel, currentScreen: Screen) {
    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            fadeIn(animationSpec = tvEase()) togetherWith fadeOut(animationSpec = tvEase())
        },
        label = "core_workspace_transitions"
    ) { screen ->
        when (screen) {
            Screen.ChannelChat -> ChannelChatScreen(viewModel = viewModel)
            Screen.DirectMessages -> DirectMessageScreen(viewModel = viewModel)
            Screen.VoiceActive -> VoiceActiveRoom(viewModel = viewModel)
            Screen.ServerCustomCreate -> ServerCreationCard(viewModel = viewModel)
        }
    }
}

private fun <T> tvEase(): TweenSpec<T> = tween(durationMillis = 200, easing = LinearOutSlowInEasing)

@Composable
fun ChannelChatScreen(viewModel: NexusViewModel) {
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val selectedChannel by viewModel.selectedChannel.collectAsStateWithLifecycle()
    val messages by viewModel.channelMessages.collectAsStateWithLifecycle()
    var rawText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBg)
    ) {
        // Chat Channel Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(ChatBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hamburger icon for mobile viewports
            IconButton(
                onClick = { viewModel.setDrawerOpen(true) },
                modifier = Modifier
                    .padding(end = 8.dp)
                    .testTag("drawer_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Drawer menu",
                    tint = TextSecondary
                )
            }

            Text(
                text = "#",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraLight,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = selectedChannel?.name ?: "lobby",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                if (!selectedChannel?.description.isNullOrEmpty()) {
                    Text(
                        text = selectedChannel?.description ?: "",
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

        // Message Feed
        if (selectedChannel == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Welcome to Nexus! Join or select a gaming server on the left sidebar to start chatting.",
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                // Channel Welcome Message
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(BubbleSelf),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#",
                                fontSize = 32.sp,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Welcome to #${selectedChannel?.name}!",
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                        Text(
                            text = "This is the start of the #${selectedChannel?.name} channel.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        HorizontalDivider(
                            color = BubbleSelf.copy(alpha = 0.4f),
                            thickness = 1.dp,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }

                items(messages) { message ->
                    ChatMessageRow(message = message)
                }
            }
        }

        // Chat Input footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                placeholder = {
                    Text(
                        text = "Message #${selectedChannel?.name ?: "select-channel"}",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BubbleSelf,
                    unfocusedContainerColor = BubbleSelf,
                    focusedBorderColor = DiscordBlurple,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                maxLines = 3,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (rawText.isNotBlank()) {
                                viewModel.sendPublicMessage(rawText)
                                rawText = ""
                            }
                        },
                        modifier = Modifier.testTag("submit_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send message icon",
                            tint = if (rawText.isNotBlank()) DiscordBlurple else TextSecondary
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun ChatMessageRow(message: Message) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Message initials circular badge
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    // Generate stable colors based on user initials
                    Color(
                        when (message.senderAvatar) {
                            "GP" -> 0xFF5865F2
                            "SQ" -> 0xFFEB459E
                            "PA" -> 0xFFF0B232
                            "ME" -> 0xFF99AAB5
                            else -> 0xFF23A55A
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message.senderAvatar,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Today at 08:31 AM",
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }
            Text(
                text = message.content,
                color = TextPrimary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 3.dp),
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun DirectMessageScreen(viewModel: NexusViewModel) {
    val recipient by viewModel.selectedDMRecipient.collectAsStateWithLifecycle()
    val messages by viewModel.directMessages.collectAsStateWithLifecycle()
    val keysMap by viewModel.dmPassphrases.collectAsStateWithLifecycle()
    val isGeminiLoading by viewModel.isGeminiLoading.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    val passphrase = keysMap[recipient] ?: ""

    val listState = rememberLazyListState()

    // Automatically keep list scrolled to end
    LaunchedEffect(messages.size, isGeminiLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBg)
    ) {
        // DM header with secure details
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(ChatBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setDrawerOpen(true) },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Drawer menu",
                    tint = TextSecondary
                )
            }

            Text(
                text = "💬",
                fontSize = 16.sp,
                modifier = Modifier.padding(end = 4.dp)
            )

            Text(
                text = recipient,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )

            // Encrypted badging
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(DiscordGreen.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Encrypted badge icon",
                    tint = DiscordGreen,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "E2E AES-256 ENCRYPTED",
                    color = DiscordGreen,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                )
            }
        }
        HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

        // Encryption Keys Controller Card (Demonstrating cryptosystems)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChannelBarBg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🔒 Decryption Password / Shared Secret Key:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }

                Text(
                    text = "Thread ID: $recipient/me",
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { viewModel.setDMPassphrase(recipient, it) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dm_key_input_field"),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color.White
                    ),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CodeBg,
                        unfocusedContainerColor = CodeBg,
                        focusedBorderColor = DiscordYellow,
                        unfocusedBorderColor = BubbleSelf
                    )
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(DiscordYellow.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "ACTIVE DECRYPTOR",
                        fontSize = 9.sp,
                        color = DiscordYellow,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Notice: Messages in this channel are encrypted in SQLite using AES-256. If you change this passphrase above to an incorrect key, you'll immediately see verification fails and raw ciphertexts!",
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
                lineHeight = 14.sp
            )
        }
        HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

        // Direct Messages scrollable board
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
            ) {
                items(messages) { dm ->
                    EncryptedDMItem(dm = dm, passphrase = passphrase)
                }

                // Generative AI streaming / loaders
                if (isGeminiLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(DiscordYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🤖",
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "LFG_Bot is writing an encrypted response...",
                                    color = DiscordYellow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    modifier = Modifier.width(160.dp),
                                    color = DiscordYellow,
                                    trackColor = BubbleSelf
                                )
                            }
                        }
                    }
                }
            }
        }

        // Send encrypted DM typing footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = {
                    Text(
                        text = "Send encrypted message to $recipient",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dm_input_field"),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BubbleSelf,
                    unfocusedContainerColor = BubbleSelf,
                    focusedBorderColor = DiscordBlurple,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                maxLines = 3,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendDirectMessage(recipient, textInput)
                                textInput = ""
                            }
                        },
                        modifier = Modifier.testTag("submit_dm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send secure message",
                            tint = if (textInput.isNotBlank()) DiscordBlurple else TextSecondary
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun EncryptedDMItem(dm: DirectMessage, passphrase: String) {
    val isSelf = dm.senderName == "Me"
    
    // Decrypt content using the AES logic in real-time
    val decryptedText = CryptoEngine.decrypt(
        cipherText = dm.encryptedContent,
        secretKey = passphrase,
        ivBase64 = dm.iv
    )

    var showCryptoSpecs by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = dm.senderName,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (isSelf) DiscordBlurple else TextPrimary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "E2E Message",
                fontSize = 9.sp,
                color = DiscordGreen
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Message Bubble
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isSelf) BubbleSelf else BubbleOther,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Decrypted Message
                Text(
                    text = decryptedText,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Small expander button to look inside decryption stats
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CodeBg)
                        .clickable { showCryptoSpecs = !showCryptoSpecs }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (showCryptoSpecs) "Hide Decryption Specs 🔼" else "View Cipher Payload 📊",
                            color = DiscordYellow,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (showCryptoSpecs) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.4f))
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "ALGORITHM: AES-256-CBC-PKCS5",
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "CIPHERTEXT:\n${dm.encryptedContent.take(40)}...",
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = "IV: ${dm.iv.take(15)}...",
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = "ENC KEY USED: ${dm.encryptionKeyUsed}",
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceActiveRoom(viewModel: NexusViewModel) {
    val activeChannel by viewModel.activeVoiceChannel.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isDeafened by viewModel.isDeafened.collectAsStateWithLifecycle()
    val isNoiseSuppressed by viewModel.isNoiseSuppressed.collectAsStateWithLifecycle()
    val isScreenSharing by viewModel.isScreenSharing.collectAsStateWithLifecycle()
    val voiceMembers by viewModel.voiceMembers.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBg)
    ) {
        // Voice Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(ChatBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setDrawerOpen(true) },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Drawer menu",
                    tint = TextSecondary
                )
            }

            Text(
                text = "🔊",
                fontSize = 18.sp,
                modifier = Modifier.padding(end = 6.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeChannel?.name ?: "Voice Lobby",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                Text(
                    text = "Latency: 24ms | Real-Time Voice Connection Active",
                    fontSize = 10.sp,
                    color = DiscordGreen
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(DiscordGreen.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "LIVE SQUAD",
                    fontSize = 10.sp,
                    color = DiscordGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)

        // Active Speaking grid dashboard
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "ACTIVE SPEAKERS",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                // Render dynamic speak list with Glowing Green border indicating Voice Speaking Activity!
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. Current user (ME)
                    VoiceSpeakerBadge(
                        name = "Me",
                        initial = "ME",
                        isSpeaking = !isMuted && !isDeafened, // Speaks when not muted/deafened
                        avatarColor = 0xFF5865F2.toInt()
                    )

                    // 2. Gaming Buddies with random speaker fluctuation
                    voiceMembers.forEach { buddy ->
                        VoiceSpeakerBadge(
                            name = buddy.name,
                            initial = buddy.initial,
                            isSpeaking = buddy.isSpeaking && !isDeafened,
                            avatarColor = buddy.avatarColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Streaming / Screen share visual container if sharing
                if (isScreenSharing) {
                    Surface(
                        modifier = Modifier
                            .width(280.dp)
                            .height(140.dp)
                            .border(1.5.dp, DiscordBlurple, RoundedCornerShape(8.dp)),
                        color = ServerBarBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "SCREEN SHARING",
                                color = DiscordBlurple,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Lobby screenshare stream broadcast online. Other players can adjust resolution manually.",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Voice Controls dashboard
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChannelBarBg)
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Mute Button
                VoiceActionButton(
                    label = if (isMuted) "Unmute" else "Mute",
                    emoj = if (isMuted) "🎤❌" else "🎤",
                    active = isMuted,
                    onClick = { viewModel.toggleMute() }
                )

                // Deafen Button
                VoiceActionButton(
                    label = if (isDeafened) "Undeafen" else "Deafen",
                    emoj = if (isDeafened) "🎧❌" else "🎧",
                    active = isDeafened,
                    onClick = { viewModel.toggleDeafen() }
                )

                // Noise suppression
                VoiceActionButton(
                    label = if (isNoiseSuppressed) "Crisp" else "Raw",
                    emoj = if (isNoiseSuppressed) "⚡" else "❌",
                    active = isNoiseSuppressed,
                    onClick = { viewModel.toggleNoiseSuppression() }
                )

                // Screen Share status
                VoiceActionButton(
                    label = if (isScreenSharing) "Stop Share" else "Share Screen",
                    emoj = "🖥️",
                    active = isScreenSharing,
                    onClick = { viewModel.toggleScreenSharing() }
                )

                // RED disconnect
                IconButton(
                    onClick = { viewModel.leaveVoiceChannel(); viewModel.navigateTo(Screen.ChannelChat) },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(DiscordRed)
                        .testTag("voice_disconnect_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Disconnect from voice",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

// Wrapper supporting multi row grid layouts
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RowScope.wrapRowHorizontalAlignment(alignment: Alignment.Horizontal): Modifier {
    return Modifier // stub placeholder helper
}

@Composable
fun VoiceSpeakerBadge(name: String, initial: String, isSpeaking: Boolean, avatarColor: Int) {
    // Infinite speaking expansion pulse animations!
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_spring")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = if (isSpeaking) 1.0f else 1.0f,
        targetValue = if (isSpeaking) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaking_pulse"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(80.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            // Glowing Speaking ring overlay!
            if (isSpeaking) {
                Box(
                    modifier = Modifier
                        .size((64 * pulseScale).dp)
                        .clip(CircleShape)
                        .border(3.dp, DiscordGreen, CircleShape)
                )
            }

            // Central Speaker circle badge
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(avatarColor)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Green speaking capsule tag
            if (isSpeaking) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DiscordGreen)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SPEAKING",
                        fontSize = 7.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = name,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VoiceActionButton(label: String, emoj: String, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) DiscordBlurple else BubbleSelf)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoj, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ServerCreationCard(viewModel: NexusViewModel) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("FPS Shooter") }
    var inviteCode by remember { mutableStateOf("") }

    val categories = listOf("FPS Shooter", "Cyberpunk RPG", "Sandbox Survival", "Raid MMO RPG", "Indie Lounge")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatBg)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            color = ChannelBarBg,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Create Gaming Guild Server",
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Set up your guild. Instant text and voice channel structures are generated automatically.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )

                // Server Name input
                Text(
                    text = "SERVER NAME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Apex Pro Squads", color = TextSecondary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_server_name_field"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BubbleSelf,
                        unfocusedContainerColor = BubbleSelf,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = DiscordBlurple,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Server Category selector
                Text(
                    text = "GAMING CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BubbleSelf)
                        .padding(12.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.height(120.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = category == cat
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) DiscordBlurple else Color.Transparent)
                                    .clickable { category = cat }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active selection indicator",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom invite code input
                Text(
                    text = "CUSTOM INVITE CODE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it },
                    placeholder = { Text("apex-pro-squads-991", color = TextSecondary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_invite_code_field"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BubbleSelf,
                        unfocusedContainerColor = BubbleSelf,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = DiscordBlurple,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.navigateTo(Screen.ChannelChat) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = TextPrimary
                        ),
                        border = borderStrokeHelper()
                    ) {
                        Text("Cancel", fontSize = 14.sp)
                    }

                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                viewModel.createServer(name, category, inviteCode)
                                viewModel.navigateTo(Screen.ChannelChat)
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("submit_create_server_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DiscordBlurple,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Create Server", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun borderStrokeHelper() = androidx.compose.foundation.BorderStroke(1.dp, BubbleSelf)
