package com.gmail.nossr50.datatypes.chat;

import com.gmail.nossr50.locale.LocaleLoader;

public enum ChatMode {
    ADMIN("Commands.AdminChat.On", "Commands.AdminChat.Off"),
    PARTY("Commands.Party.Chat.On", "Commands.Party.Chat.Off");

    private final String enabledMessage;
    private final String disabledMessage;

    private ChatMode(String enabledMessage, String disabledMessage) {
        this.enabledMessage  = enabledMessage;
        this.disabledMessage = disabledMessage;
    }

    public String getEnabledMessage() {
        return LocaleLoader.getString(enabledMessage);
    }

    public String getDisabledMessage() {
        return LocaleLoader.getString(disabledMessage);
    }
}
