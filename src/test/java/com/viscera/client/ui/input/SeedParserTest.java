package com.viscera.client.ui.input;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeedParserTest {

    @Test
    void decimal() {
        assertEquals(12345L, SeedParser.parse("12345").seed());
        assertEquals(-7L, SeedParser.parse(" -7 ").seed());
        assertEquals(1_000_000L, SeedParser.parse("1_000_000").seed());
    }

    @Test
    void hex() {
        assertEquals(0x5EEDL, SeedParser.parse("0x5EED").seed());
        assertEquals(0x5EEDL, SeedParser.parse("0X5eed").seed());
        assertEquals(-1L, SeedParser.parse("0xFFFFFFFFFFFFFFFF").seed(), "16 hex digits use all 64 bits");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "12.5", "0x", "0xZZ", "0x1FFFFFFFFFFFFFFFF", "99999999999999999999"})
    void invalidInputGivesAMessage(String text) {
        SeedParser.Result result = SeedParser.parse(text);

        assertFalse(result.valid());
        assertFalse(result.error().isBlank());
    }

    @Test
    void nullIsInvalid() {
        assertFalse(SeedParser.parse(null).valid());
    }

    @Test
    void formatRoundTrips() {
        for (long seed : new long[]{0, 42, -1, Long.MIN_VALUE, Long.MAX_VALUE, 0x5EED}) {
            String text = SeedParser.format(seed);
            assertTrue(text.startsWith("0x"));
            assertEquals(seed, SeedParser.parse(text).seed(), text);
        }
    }

    @Test
    void randomSeedsDiffer() {
        assertTrue(SeedParser.random() != SeedParser.random());
    }
}
