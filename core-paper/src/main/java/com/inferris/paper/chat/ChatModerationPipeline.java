package com.inferris.paper.chat;

import com.google.inject.Inject;
import com.inferris.paper.config.InferrisPaperConfig;
import org.bukkit.entity.Player;

import java.net.IDN;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class ChatModerationPipeline {
    private static final Pattern DOMAIN = Pattern.compile("\\b([a-z0-9-]+\\.)+[a-z]{2,}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern IPV4 = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b");

    private final InferrisPaperConfig config;
    private final Map<UUID, Deque<Long>> recentMessages = new ConcurrentHashMap<>();

    @Inject
    public ChatModerationPipeline(InferrisPaperConfig config) {
        this.config = config;
    }

    public ChatModerationResult evaluate(Player player, String message) {
        String normalized = normalize(message);

        if (!player.hasPermission("chat.moderation.bypass.spam") && isSpam(player.getUniqueId())) {
            return ChatModerationResult.deny("spam", true);
        }

        for (String blocked : config.chatBlacklist()) {
            if (!blocked.isBlank() && normalized.contains(normalize(blocked))) {
                return ChatModerationResult.deny("blacklist", true);
            }
        }

        if (containsAdvertisement(normalized)) {
            return ChatModerationResult.deny("advertisement", true);
        }

        if (looksLikeGibberish(normalized)) {
            return ChatModerationResult.warn("possible_gibberish", true);
        }

        return ChatModerationResult.allow();
    }

    private boolean isSpam(UUID playerId) {
        long now = Instant.now().toEpochMilli();
        long cutoff = now - (config.chatSpamWindowSeconds() * 1000L);
        Deque<Long> timestamps = recentMessages.computeIfAbsent(playerId, _id -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.removeFirst();
            }
            timestamps.addLast(now);
            return timestamps.size() > config.chatSpamMaxMessages();
        }
    }

    private boolean containsAdvertisement(String normalized) {
        var domainMatcher = DOMAIN.matcher(normalized);
        while (domainMatcher.find()) {
            String host = domainMatcher.group().toLowerCase(Locale.ROOT);
            if (!isWhitelisted(host)) {
                return true;
            }
        }

        var ipMatcher = IPV4.matcher(normalized);
        while (ipMatcher.find()) {
            if (!isPrivateIpv4(ipMatcher.group())) {
                return true;
            }
        }

        return false;
    }

    private boolean isWhitelisted(String host) {
        String asciiHost = IDN.toASCII(host).toLowerCase(Locale.ROOT);
        for (String allowed : config.chatAdvertisementWhitelist()) {
            String normalizedAllowed = IDN.toASCII(allowed.trim()).toLowerCase(Locale.ROOT);
            if (!normalizedAllowed.isBlank()
                    && (asciiHost.equals(normalizedAllowed) || asciiHost.endsWith("." + normalizedAllowed))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPrivateIpv4(String value) {
        String[] parts = value.split("\\.");
        if (parts.length != 4) {
            return true;
        }

        int first = parseByte(parts[0]);
        int second = parseByte(parts[1]);
        if (first < 0 || second < 0 || parseByte(parts[2]) < 0 || parseByte(parts[3]) < 0) {
            return true;
        }

        return first == 10
                || first == 127
                || (first == 172 && second >= 16 && second <= 31)
                || (first == 192 && second == 168)
                || (first == 169 && second == 254)
                || first == 0;
    }

    private static int parseByte(String value) {
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 && parsed <= 255 ? parsed : -1;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private static boolean looksLikeGibberish(String normalized) {
        String compact = normalized.replaceAll("\\s+", "");
        if (compact.length() < 18) {
            return false;
        }

        long vowels = compact.chars().filter(ch -> "aeiou".indexOf(ch) >= 0).count();
        long letters = compact.chars().filter(Character::isLetter).count();
        long unique = compact.chars().distinct().count();
        boolean lowVowels = letters > 12 && vowels * 10 < letters;
        boolean lowVariety = unique <= 4;
        boolean longRun = compact.matches(".*(.)\\1{6,}.*");

        return (lowVowels && lowVariety) || (lowVowels && longRun) || (lowVariety && longRun);
    }

    private static String normalize(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}.:\\s-]", "");
    }

    public record ChatModerationResult(
            String verdict,
            String reason,
            boolean flagged
    ) {
        public static ChatModerationResult allow() {
            return new ChatModerationResult("allow", null, false);
        }

        public static ChatModerationResult warn(String reason, boolean flagged) {
            return new ChatModerationResult("warn", reason, flagged);
        }

        public static ChatModerationResult deny(String reason, boolean flagged) {
            return new ChatModerationResult("deny", reason, flagged);
        }

        public boolean denied() {
            return "deny".equals(verdict);
        }
    }
}
