package com.gmail.nossr50.skills.heads;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Bukkit 1.8 has no PersistentDataContainer. Store a signed voucher using
 * non-printing legacy formatting codes at the end of the item's last lore line.
 * The redemption plugin records spent IDs in the same transaction as the payout.
 */
final class HeadToken {
    private static final String MARKER = "\u00a7r\u00a70\u00a7a\u00a7c\u00a73\u00a78\u00a77\u00a70\u00a71";
    private static final int PAYLOAD = 16 + 16 + 4;
    private static final int SIZE = PAYLOAD + 32;
    private final Mac mac;

    HeadToken(Path folder) throws GeneralSecurityException, IOException {
        Files.createDirectories(folder);
        Path key = folder.resolve("head.key");
        if (Files.notExists(key)) {
            byte[] secret = new byte[32];
            new SecureRandom().nextBytes(secret);
            Files.write(key, secret, StandardOpenOption.CREATE_NEW);
        }
        byte[] secret = Files.readAllBytes(key);
        if (secret.length != 32) {
            throw new IOException("Invalid head.key length. Restore the original MCMMO head key from backup.");
        }
        mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
    }

    static final class Voucher {
        final UUID id;
        final UUID victim;
        final int credits;

        Voucher(UUID id, UUID victim, int credits) {
            this.id = id;
            this.victim = victim;
            this.credits = credits;
        }
    }

    private byte[] sign(byte[] bytes) {
        mac.update(bytes, 0, PAYLOAD);
        return mac.doFinal();
    }

    String issue(UUID victim, int credits) {
        UUID id = UUID.randomUUID();
        ByteBuffer raw = ByteBuffer.allocate(SIZE);
        raw.putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits());
        raw.putLong(victim.getMostSignificantBits()).putLong(victim.getLeastSignificantBits());
        raw.putInt(credits);
        raw.put(sign(raw.array()));
        StringBuilder encoded = new StringBuilder(MARKER);
        for (byte b : raw.array()) {
            encoded.append('\u00a7').append(Character.forDigit((b >>> 4) & 15, 16));
            encoded.append('\u00a7').append(Character.forDigit(b & 15, 16));
        }
        return encoded.toString();
    }

    static boolean marked(String line) {
        return line != null && line.contains(MARKER);
    }

    Voucher verify(String line) {
        if (!marked(line)) {
            return null;
        }
        int offset = line.lastIndexOf(MARKER) + MARKER.length();
        if (line.length() - offset != SIZE * 4) {
            return null;
        }
        ByteBuffer raw = ByteBuffer.allocate(SIZE);
        for (int i = offset; i < line.length(); i += 4) {
            int high = Character.digit(line.charAt(i + 1), 16);
            int low = Character.digit(line.charAt(i + 3), 16);
            if (line.charAt(i) != '\u00a7' || line.charAt(i + 2) != '\u00a7' || high < 0 || low < 0) {
                return null;
            }
            raw.put((byte) ((high << 4) | low));
        }
        raw.flip();
        UUID id = new UUID(raw.getLong(), raw.getLong());
        UUID victim = new UUID(raw.getLong(), raw.getLong());
        int credits = raw.getInt();
        byte[] signature = new byte[32];
        raw.get(signature);
        if (credits <= 0 || !MessageDigest.isEqual(signature, sign(raw.array()))) {
            return null;
        }
        return new Voucher(id, victim, credits);
    }
}
