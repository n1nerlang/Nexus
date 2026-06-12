package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NexusDao {
    // Servers
    @Query("SELECT * FROM servers")
    fun getAllServers(): Flow<List<Server>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: Server): Long

    @Query("DELETE FROM servers WHERE id = :serverId")
    suspend fun deleteServerById(serverId: Int)

    // Channels
    @Query("SELECT * FROM channels WHERE serverId = :serverId")
    fun getChannelsForServer(serverId: Int): Flow<List<Channel>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: Channel): Long

    // Messages (Public chats)
    @Query("SELECT * FROM messages WHERE channelId = :channelId ORDER BY timestamp ASC")
    fun getMessagesForChannel(channelId: Int): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message): Long

    // Direct Messages (Encrypted private chats)
    @Query("SELECT * FROM direct_messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun getDirectMessages(chatId: String): Flow<List<DirectMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDirectMessage(dm: DirectMessage): Long
}
