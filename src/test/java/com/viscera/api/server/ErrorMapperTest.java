package com.viscera.api.server;

import com.fasterxml.jackson.core.JsonParseException;
import com.viscera.api.dto.ErrorResponse;
import com.viscera.exception.AbilityCooldownException;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.InvalidCommandException;
import com.viscera.exception.InvalidMoveException;
import com.viscera.exception.InvalidSeedException;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.UnauthorizedException;
import com.viscera.exception.ValidationException;
import com.viscera.exception.VersionMismatchException;
import io.javalin.http.BadRequestResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ErrorMapperTest {

    static Stream<Arguments> knownExceptions() {
        return Stream.of(
                Arguments.of(new InvalidMoveException(""), 400),
                Arguments.of(new InvalidCommandException(""), 400),
                Arguments.of(new InvalidSeedException(""), 400),
                Arguments.of(new ValidationException(""), 400),
                Arguments.of(new JsonParseException(null, "bad"), 400),
                Arguments.of(new AuthenticationException(""), 401),
                Arguments.of(new UnauthorizedException(""), 403),
                Arguments.of(new ResourceNotFoundException(""), 404),
                Arguments.of(new RunNotFoundException(""), 404),
                Arguments.of(new ProfileNotFoundException(""), 404),
                Arguments.of(new VersionMismatchException(""), 409),
                Arguments.of(new AbilityCooldownException(""), 409),
                Arguments.of(new LieThresholdNotMetException(""), 409),
                Arguments.of(new BadRequestResponse("nope"), 400),
                Arguments.of(new DatabaseException(""), 500),
                Arguments.of(new IllegalStateException("boom"), 500));
    }

    @ParameterizedTest
    @MethodSource("knownExceptions")
    void mapsExceptionToStatus(Throwable error, int expectedStatus) {
        assertEquals(expectedStatus, ErrorMapper.statusFor(error));
        assertEquals(expectedStatus, ErrorMapper.toResponse(error).getStatusCode());
    }

    @Test
    void serverErrorsUseGenericMessage() {
        ErrorResponse body = ErrorMapper.toResponse(new IllegalStateException("db password is secret"));

        assertEquals(ErrorMapper.GENERIC_MESSAGE, body.getMessage());
    }

    @Test
    void clientErrorsWithoutMessageGetDefaultText() {
        assertEquals("That run doesn't exist.", ErrorMapper.toResponse(new RunNotFoundException("")).getMessage());
    }

    @Test
    void jsonErrorsDoNotLeakParserDetails() {
        ErrorResponse body = ErrorMapper.toResponse(new JsonParseException(null, "Unexpected char at com.viscera..."));

        assertFalse(body.getMessage().contains("com.viscera"));
    }
}
