package com.viscera.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("System Exception Hierarchy Tests (ANS-03)")
class VisceraExceptionTest {

    @Test
    @DisplayName("Root VisceraException constructors and hierarchy")
    void testRootVisceraException() {
        VisceraException ex1 = new VisceraException("error message");
        assertEquals("error message", ex1.getMessage());

        Throwable cause = new RuntimeException("root cause");
        VisceraException ex2 = new VisceraException("error message", cause);
        assertEquals("error message", ex2.getMessage());
        assertSame(cause, ex2.getCause());

        VisceraException ex3 = new VisceraException(cause);
        assertSame(cause, ex3.getCause());
    }

    @Test
    @DisplayName("GameEngineException and all 8 domain subclasses")
    void testGameEngineExceptions() {
        Throwable cause = new IllegalArgumentException("engine cause");

        GameEngineException ge = new GameEngineException("engine error", cause);
        assertEquals("engine error", ge.getMessage());
        assertSame(cause, ge.getCause());

        InvalidMoveException ime = new InvalidMoveException("hit wall", cause);
        assertTrue(ime instanceof GameEngineException);
        assertEquals("hit wall", ime.getMessage());

        HostExhaustedException hee = new HostExhaustedException("host died", cause);
        assertTrue(hee instanceof GameEngineException);
        assertEquals("host died", hee.getMessage());

        HostlessTimeoutException hte = new HostlessTimeoutException("grace expired", cause);
        assertTrue(hte instanceof GameEngineException);
        assertEquals("grace expired", hte.getMessage());

        AbilityCooldownException ace = new AbilityCooldownException("cooldown active", cause);
        assertTrue(ace instanceof GameEngineException);
        assertEquals("cooldown active", ace.getMessage());

        LieThresholdNotMetException lte = new LieThresholdNotMetException("need 2 lies", cause);
        assertTrue(lte instanceof GameEngineException);
        assertEquals("need 2 lies", lte.getMessage());

        InvalidSeedException ise = new InvalidSeedException("bad seed", cause);
        assertTrue(ise instanceof GameEngineException);
        assertEquals("bad seed", ise.getMessage());

        FloorBudgetExceededException fbe = new FloorBudgetExceededException("over budget", cause);
        assertTrue(fbe instanceof GameEngineException);
        assertEquals("over budget", fbe.getMessage());

        InvalidCommandException ice = new InvalidCommandException("illegal command", cause);
        assertTrue(ice instanceof GameEngineException);
        assertEquals("illegal command", ice.getMessage());
    }

    @Test
    @DisplayName("ResourceNotFoundException and entity subclasses")
    void testResourceNotFoundExceptions() {
        Throwable cause = new RuntimeException("lookup fail");

        ResourceNotFoundException rne = new ResourceNotFoundException("resource missing", cause);
        assertTrue(rne instanceof VisceraException);
        assertEquals("resource missing", rne.getMessage());

        ProfileNotFoundException pne = new ProfileNotFoundException("profile missing", cause);
        assertTrue(pne instanceof ResourceNotFoundException);
        assertEquals("profile missing", pne.getMessage());

        RunNotFoundException rnf = new RunNotFoundException("run session missing", cause);
        assertTrue(rnf instanceof ResourceNotFoundException);
        assertEquals("run session missing", rnf.getMessage());
    }

    @Test
    @DisplayName("Auth and Unauthorized exceptions")
    void testSecurityExceptions() {
        Throwable cause = new RuntimeException("auth fail");

        AuthenticationException ae = new AuthenticationException("wrong password", cause);
        assertTrue(ae instanceof VisceraException);
        assertEquals("wrong password", ae.getMessage());

        UnauthorizedException ue = new UnauthorizedException("forbidden access", cause);
        assertTrue(ue instanceof VisceraException);
        assertEquals("forbidden access", ue.getMessage());
    }

    @Test
    @DisplayName("Database and DAO exceptions")
    void testDatabaseExceptions() {
        Throwable cause = new RuntimeException("sqlite lock");

        DatabaseException de = new DatabaseException("db error", cause);
        assertTrue(de instanceof VisceraException);
        assertEquals("db error", de.getMessage());

        DaoException daoe = new DaoException("sql syntax error", cause);
        assertTrue(daoe instanceof DatabaseException);
        assertEquals("sql syntax error", daoe.getMessage());
    }

    @Test
    @DisplayName("Snapshot and deserialization security exceptions")
    void testSnapshotExceptions() {
        Throwable cause = new RuntimeException("tampered bytes");

        SnapshotException se = new SnapshotException("snapshot error", cause);
        assertTrue(se instanceof VisceraException);
        assertEquals("snapshot error", se.getMessage());

        SnapshotCorruptedException sce = new SnapshotCorruptedException("corrupt payload", cause);
        assertTrue(sce instanceof SnapshotException);
        assertEquals("corrupt payload", sce.getMessage());

        VersionMismatchException vme = new VersionMismatchException("generator version 2 expected", cause);
        assertTrue(vme instanceof SnapshotException);
        assertEquals("generator version 2 expected", vme.getMessage());
    }

    @Test
    @DisplayName("Validation exception")
    void testValidationException() {
        Throwable cause = new RuntimeException("constraint violated");

        ValidationException ve = new ValidationException("invalid profile name", cause);
        assertTrue(ve instanceof VisceraException);
        assertEquals("invalid profile name", ve.getMessage());
    }
}
