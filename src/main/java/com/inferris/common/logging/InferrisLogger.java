package com.inferris.common.logging;

public interface InferrisLogger {
    InferrisLogger NOOP = new InferrisLogger() {
    };

    default void info(String message, Object... arguments) {
    }

    default void warn(String message, Object... arguments) {
    }

    default void warn(String message, Throwable throwable) {
    }

    default void debug(String message, Object... arguments) {
    }
}
