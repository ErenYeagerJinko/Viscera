package com.viscera.api.server;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.viscera.api.dto.ErrorResponse;
import com.viscera.exception.AbilityCooldownException;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.InvalidCommandException;
import com.viscera.exception.InvalidMoveException;
import com.viscera.exception.InvalidSeedException;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.UnauthorizedException;
import com.viscera.exception.ValidationException;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.VersionMismatchException;
import io.javalin.http.HttpResponseException;
import io.javalin.http.HttpStatus;

import java.util.List;

/**
 * Turns exceptions into HTTP statuses and {@link ErrorResponse} bodies.
 *
 * <p>For client errors (4xx) the exception's own message is used when it has
 * one, otherwise a default message for that type. Server errors (5xx) always
 * get a generic message so internal details never reach the client.</p>
 */
public final class ErrorMapper {

    /** Message used for every unexpected error. */
    public static final String GENERIC_MESSAGE = "Something went wrong on the server.";

    private record Rule(Class<? extends Throwable> type, HttpStatus status, String defaultMessage) {
    }

    // Checked in order, so subclasses must come before their parents.
    private static final List<Rule> RULES = List.of(
            new Rule(InvalidMoveException.class, HttpStatus.BAD_REQUEST, "You can't move there."),
            new Rule(InvalidCommandException.class, HttpStatus.BAD_REQUEST, "That command isn't valid right now."),
            new Rule(InvalidSeedException.class, HttpStatus.BAD_REQUEST, "That seed isn't valid."),
            new Rule(ValidationException.class, HttpStatus.BAD_REQUEST, "The request isn't valid."),
            new Rule(JsonProcessingException.class, HttpStatus.BAD_REQUEST, "The request body isn't valid JSON."),
            new Rule(AuthenticationException.class, HttpStatus.UNAUTHORIZED, "Wrong username or password."),
            new Rule(UnauthorizedException.class, HttpStatus.FORBIDDEN, "You don't have permission to do that."),
            new Rule(RunNotFoundException.class, HttpStatus.NOT_FOUND, "That run doesn't exist."),
            new Rule(ProfileNotFoundException.class, HttpStatus.NOT_FOUND, "That profile doesn't exist."),
            new Rule(ResourceNotFoundException.class, HttpStatus.NOT_FOUND, "Not found."),
            new Rule(SnapshotCorruptedException.class, HttpStatus.CONFLICT,
                    "This saved run is damaged and can't be loaded."),
            new Rule(VersionMismatchException.class, HttpStatus.CONFLICT,
                    "This save was made by a different version of the game."),
            new Rule(AbilityCooldownException.class, HttpStatus.CONFLICT, "That ability is still on cooldown."),
            new Rule(LieThresholdNotMetException.class, HttpStatus.CONFLICT,
                    "You can't eject yet. Catch more lies first."));

    private ErrorMapper() {
    }

    /**
     * Works out the HTTP status for an exception.
     *
     * @param error the exception
     * @return the status code, 500 when the exception isn't a known type
     */
    public static int statusFor(Throwable error) {
        if (error instanceof HttpResponseException httpError) {
            return httpError.getStatus();
        }
        Rule rule = ruleFor(error);
        return rule == null ? HttpStatus.INTERNAL_SERVER_ERROR.getCode() : rule.status().getCode();
    }

    /**
     * Builds the error body for an exception.
     *
     * @param error the exception
     * @return the response body, never containing a stack trace
     */
    public static ErrorResponse toResponse(Throwable error) {
        int status = statusFor(error);
        if (status >= HttpStatus.INTERNAL_SERVER_ERROR.getCode()) {
            return ErrorResponse.of(status, GENERIC_MESSAGE);
        }
        if (error instanceof HttpResponseException) {
            return ErrorResponse.of(status, messageOr(error, HttpStatus.forStatus(status).getMessage()));
        }
        Rule rule = ruleFor(error);
        // Jackson messages describe our classes, so use the default text for those
        String message = error instanceof JsonProcessingException
                ? rule.defaultMessage()
                : messageOr(error, rule.defaultMessage());
        return ErrorResponse.of(status, message);
    }

    private static Rule ruleFor(Throwable error) {
        for (Rule rule : RULES) {
            if (rule.type().isInstance(error)) {
                return rule;
            }
        }
        return null;
    }

    private static String messageOr(Throwable error, String fallback) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? fallback : message;
    }
}
