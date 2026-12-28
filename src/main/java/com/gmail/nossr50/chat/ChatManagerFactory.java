package com.gmail.nossr50.chat;

import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.plugin.Plugin;

import com.gmail.nossr50.datatypes.chat.ChatMode;

public class ChatManagerFactory {
    private static final ConcurrentHashMap<Plugin, AdminChatManager> adminChatManagers = new ConcurrentHashMap<>();

    public static ChatManager getChatManager(Plugin plugin, ChatMode mode) {
        return mode == ChatMode.ADMIN ? adminChatManagers.computeIfAbsent(plugin, AdminChatManager::new) : null;
    }
}
