package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Formats display text from Credits.yml on the game thread. Never evaluates config keys or item types. */
final class CreditText {
    private static final Pattern TOKEN = Pattern.compile(
            "%(player|amount|credits|skill|price|status|(?:level|cap)(?:_[a-z]+)?)%", Pattern.CASE_INSENSITIVE);
    private static final Pattern OLD_CAP = Pattern.compile("(%level%\\s*/\\s*)cap%", Pattern.CASE_INSENSITIVE);
    private static final String UNAVAILABLE = "—";

    private final McMMOPlayer profile;
    private final String player;
    private final long credits, amount;
    private final SkillType skill;
    private final int level, cap;
    private final String price;

    CreditText(McMMOPlayer profile, String player, long credits, long amount,
               SkillType skill, int level, int cap, long price) {
        this.profile = profile;
        this.player = player;
        this.credits = credits;
        this.amount = amount;
        this.skill = skill;
        this.level = level;
        this.cap = cap;
        this.price = SkillPurchases.format(price);
    }

    // Normalize once before computing which inputs should trigger a menu refresh.
    static String normalize(String text) {
        if (text.indexOf('%') < 0) return text;
        Matcher tokens = TOKEN.matcher(OLD_CAP.matcher(text).replaceAll("$1%cap%"));
        StringBuffer result = new StringBuffer();
        while (tokens.find()) tokens.appendReplacement(result, tokens.group().toLowerCase(Locale.ROOT));
        return tokens.appendTail(result).toString();
    }

    String render(String template) {
        if (template.indexOf('%') < 0) return template;
        Matcher tokens = TOKEN.matcher(template);
        StringBuffer result = new StringBuffer();
        while (tokens.find()) {
            String value = value(tokens.group(1));
            if (value != null) tokens.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        return tokens.appendTail(result).toString();
    }

    private String value(String key) {
        switch (key) {
            case "player": return player;
            case "credits": return Long.toString(credits);
            case "amount": return Long.toString(amount);
            case "skill": return skill == null ? UNAVAILABLE : skill.getName();
            case "price": return price;
            case "level": return level < 0 ? UNAVAILABLE : Integer.toString(level);
            case "cap": return cap < 0 ? commonCap() : Integer.toString(cap);
            case "status": return UNAVAILABLE; // Toggle templates insert the configured action first.
            default:
                int split = key.indexOf('_');
                if (split < 0) return null;
                String name = key.substring(split + 1);
                for (SkillType named : SkillType.NON_CHILD_SKILLS) {
                    if (!named.name().equalsIgnoreCase(name)) continue;
                    if (key.startsWith("cap_")) return Integer.toString(named.getMaxLevel());
                    return profile == null ? UNAVAILABLE : Integer.toString(profile.getSkillLevel(named));
                }
                return null;
        }
    }

    // A bare cap outside a skill is meaningful only when all redeemable skills share it.
    private static String commonCap() {
        int shared = -1;
        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            int limit = skill.getMaxLevel();
            if (shared >= 0 && limit != shared) return UNAVAILABLE;
            shared = limit;
        }
        return Integer.toString(shared);
    }
}
