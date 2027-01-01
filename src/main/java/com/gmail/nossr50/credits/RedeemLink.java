package com.gmail.nossr50.credits;

import java.util.ArrayList;
import java.util.List;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

/** Apply a click action only to the label in the already formatted redemption prompt. */
final class RedeemLink {
    private static final String LABEL = "[Click to cancel]";

    private RedeemLink() {}

    static void send(Player player, String text, String token) {
        if (text.isEmpty()) return;
        if (!text.contains(LABEL)) {
            player.sendMessage(text);
            return;
        }
        player.spigot().sendMessage(components(text, token));
    }

    static BaseComponent[] components(String text, String token) {
        List<BaseComponent> parts = new ArrayList<>();
        for (BaseComponent part : TextComponent.fromLegacyText(text)) {
            if (!(part instanceof TextComponent)) {
                parts.add(part);
                continue;
            }
            TextComponent run = (TextComponent) part;
            String value = run.getText();
            int start = value.indexOf(LABEL);
            if (start < 0) {
                parts.add(run);
                continue;
            }
            // Copy the original formatting even if the label and adjacent text share a color.
            if (start > 0) parts.add(segment(run, value.substring(0, start)));
            TextComponent link = segment(run, LABEL);
            link.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mcmmo cancel " + token));
            parts.add(link);
            int end = start + LABEL.length();
            if (end < value.length()) parts.add(segment(run, value.substring(end)));
        }
        return parts.toArray(new BaseComponent[parts.size()]);
    }

    private static TextComponent segment(TextComponent source, String value) {
        TextComponent copy = new TextComponent(source);
        copy.setText(value);
        return copy;
    }
}
