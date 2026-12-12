package com.jackkai.battleadvisor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.logging.Level;

/**
 * Centralized logging for Battle Advisor.
 * Replaces silent catch blocks with proper logging.
 */
public final class ModLogger {
    private static final Logger LOGGER = LoggerFactory.getLogger(BattleAdvisorClient.MOD_ID);

    private ModLogger() {}

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void info(String format, Object... args) {
        LOGGER.info(format, args);
    }

    public static void warn(String message) {
        LOGGER.warn(message);
    }

    public static void warn(String format, Object... args) {
        LOGGER.warn(format, args);
    }

    public static void error(String message) {
        LOGGER.error(message);
    }

    public static void error(String format, Object... args) {
        LOGGER.error(format, args);
    }

    public static void error(String message, Throwable throwable) {
        LOGGER.error(message, throwable);
    }

    public static void debug(String message) {
        LOGGER.debug(message);
    }

    public static void debug(String format, Object... args) {
        LOGGER.debug(format, args);
    }

    /**
     * Log a caught exception with context (replaces silent catch).
     */
    public static void caught(String context, Exception e) {
        LOGGER.warn("{}: {} ({})", context, e.getMessage(), e.getClass().getSimpleName());
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Full stack trace:", e);
        }
    }

    /**
     * Log a caught exception with context and return default value.
     */
    public static <T> T caughtDefault(String context, Exception e, T defaultValue) {
        caught(context, e);
        return defaultValue;
    }

    /**
     * Log network-related errors (sprites, API calls).
     */
    public static void network(String operation, String target, Exception e) {
        LOGGER.warn("Network error during {} for {}: {}", operation, target, e.getMessage());
    }

    /**
     * Log data loading errors.
     */
    public static void dataLoad(String dataType, String source, Exception e) {
        LOGGER.warn("Failed to load {} from {}: {}", dataType, source, e.getMessage());
    }

    /**
     * Log render errors (should not crash game).
     */
    public static void render(String component, Exception e) {
        LOGGER.error("Render error in {}: {}", component, e.getMessage());
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Render stack trace:", e);
        }
    }

    /**
     * Log battle tracking events.
     */
    public static void battle(String event, String details) {
        LOGGER.debug("Battle event: {} - {}", event, details);
    }

    /**
     * Log performance metrics.
     */
    public static void perf(String operation, long millis) {
        if (millis > 100) {
            LOGGER.warn("Slow operation: {} took {}ms", operation, millis);
        } else {
            LOGGER.debug("Operation: {} took {}ms", operation, millis);
        }
    }
}
