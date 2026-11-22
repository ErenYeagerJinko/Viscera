package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RelicStatDecoratorTest {

    private StatCalculator baseCalculator;
    private Host host;

    @BeforeEach
    void setUp() {
        baseCalculator = new BaseStatCalculator();
        host = new GuardHost(new Position(2, 2));
    }

    @Test
    @DisplayName("Should mitigate incoming damage with Iron Plating relic")
    void testIronPlatingDamageReduction() {
        Relic ironPlating = new Relic(RelicType.IRON_PLATING);
        RelicStatDecorator decorated = new RelicStatDecorator(baseCalculator, ironPlating);

        // Base damage is 10; 1 Iron Plating mitigates 1 damage -> 9
        assertEquals(9, decorated.calculateIncomingDamage(host, 10));

        // Stacking 2 Iron Plating relics
        RelicStatDecorator doublePlating = new RelicStatDecorator(
                baseCalculator,
                List.of(new Relic(RelicType.IRON_PLATING), new Relic(RelicType.IRON_PLATING))
        );
        assertEquals(8, doublePlating.calculateIncomingDamage(host, 10));

        // Damage cannot drop below 0
        assertEquals(0, decorated.calculateIncomingDamage(host, 0));
    }

    @Test
    @DisplayName("Should reduce metabolic life drain with Viral Symbiosis relic")
    void testViralSymbiosisLifeDrainReduction() {
        Relic symbiosis = new Relic(RelicType.VIRAL_SYMBIOSIS);
        RelicStatDecorator decorated = new RelicStatDecorator(baseCalculator, symbiosis);

        int baseDrain = host.getLifeDrainPerTurn();
        int expectedDrain = Math.max(0, baseDrain - 1);
        assertEquals(expectedDrain, decorated.calculateLifeDrain(host));
    }

    @Test
    @DisplayName("Should increase belief accuracy with Lie Detector Optic relic")
    void testLieDetectorOpticAccuracyBonus() {
        Relic optic = new Relic(RelicType.LIE_DETECTOR_OPTIC);
        RelicStatDecorator decorated = new RelicStatDecorator(baseCalculator, optic);

        float expectedAccuracy = Math.min(1.0f, host.getBeliefAccuracy() + 0.10f);
        assertEquals(expectedAccuracy, decorated.calculateBeliefAccuracy(host), 0.001f);
    }

    @Test
    @DisplayName("Should forward unaugmented stats to wrapped calculator")
    void testForwardUnaugmentedStats() {
        Relic optic = new Relic(RelicType.LIE_DETECTOR_OPTIC);
        RelicStatDecorator decorated = new RelicStatDecorator(baseCalculator, optic);

        assertEquals(host.getBasicAttackDamage(), decorated.calculateAttackDamage(host));
        assertEquals(host.getBasicAttackRange(), decorated.calculateAttackRange(host));
    }

    @Test
    @DisplayName("Should throw NullPointerException when wrapped calculator is null")
    void testNullWrappedThrowsException() {
        assertThrows(NullPointerException.class, () -> new RelicStatDecorator(null));
    }
}
