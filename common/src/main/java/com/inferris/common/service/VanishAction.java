package com.inferris.common.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum VanishAction {
    ON, OFF, STATUS;

    public static final String USAGE = "Usage: /vanish <on|off|status>";

    public static Optional<VanishAction> parse(String[] args) {
        if (args.length != 1) return Optional.empty();
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "on" -> Optional.of(ON);
            case "off" -> Optional.of(OFF);
            case "status" -> Optional.of(STATUS);
            default -> Optional.empty();
        };
    }

    public static List<String> suggestions(String[] args) {
        if (args.length > 1) return List.of();
        String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        return List.of("on", "off", "status").stream().filter(action -> action.startsWith(prefix)).toList();
    }

    public static String stateMessage(boolean vanished) {
        return vanished ? "You are now vanished." : "You are now visible.";
    }
}
