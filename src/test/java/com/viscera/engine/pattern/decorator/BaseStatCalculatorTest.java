package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BaseStatCalculatorTest {

    private BaseStatCalculator calculator;
    private Host host;

    @BeforeEach
    void setUp() {
        calculator = new BaseStatCalculator();
        host = new GuardHost(new Position(1, 1));
    }

    @Test
    @DisplayName("Should return unmodified base stats directly from Host entity")
    void testCalculateBaselineHostStats() {
        assertEquals(host.getBasicAttackDamage(), calculator.calculateAttackDamage(host));
        assertEquals(10, calculator.calculateIncomingDamage(host, 10));
        assertEquals(host.getBeliefAccuracy(), calculator.calculateBeliefAccuracy(host));
        assertEquals(host.getLifeDrainPerTurn(), calculator.calculateLifeDrain(host));
        assertEquals(host.getBasicAttackRange(), calculator.calculateAttackRange(host));
    }

    @Test
    @DisplayName("Should safely handle null host with sensible fallback defaults")
    void testNullHostHandling() {
        assertEquals(0, calculator.calculateAttackDamage(null));
        assertEquals(5, calculator.calculateIncomingDamage(null, 5));
        assertEquals(0.50f, calculator.calculateBeliefAccuracy(null));
        assertEquals(1, calculator.calculateLifeDrain(null));
        assertEquals(1, calculator.calculateAttackRange(null));
    }

    @Test
    @DisplayName("Should verify equals and hashCode contracts")
    void testEqualsAndHashCode() {
        BaseStatCalculator c1 = new BaseStatCalculator();
        BaseStatCalculator c2 = new BaseStatCalculator();

        assertEquals(c1, c2);
        assertEquals(c1.hashCode(), c2.hashCode());
        assertTrue(c1.toString().contains("BaseStatCalculator"));
    }
}
