package com.inferris.paper.logging;

import com.inferris.common.logging.InferrisLogger;
import org.slf4j.Logger;

import java.util.Objects;

public class PaperInferrisLogger implements InferrisLogger {
    private final Logger logger;

    public PaperInferrisLogger(Logger logger) {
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
