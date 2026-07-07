package com.inferris.velocity.logging;

import com.inferris.common.logging.InferrisLogger;
import org.slf4j.Logger;

import java.util.Objects;

public class VelocityInferrisLogger implements InferrisLogger {
    private final Logger logger;

    public VelocityInferrisLogger(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public void info(String message, Object... arguments) {
        logger.info(message, arguments);
    }

    @Override
    public void warn(String message, Object... arguments) {
        logger.warn(message, arguments);
    }

    @Override
    public void warn(String message, Throwable throwable) {
        logger.warn(message, throwable);
    }

    @Override
    public void debug(String message, Object... arguments) {
        logger.debug(message, arguments);
    }
}
