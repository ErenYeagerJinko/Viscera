package com.viscera.engine.pattern.decorator;

import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoreCalculatorDecoratorTest {

    // Concrete test subclass to verify abstract ScoreCalculatorDecorator forwarding contract
    private static class ConcreteScoreDecorator extends ScoreCalculatorDecorator {
        private static final long serialVersionUID = 1L;

        ConcreteScoreDecorator(ScoreCalculator wrapped) {
            super(wrapped);
        }
    }

    @Test
    @DisplayName("Should forward baseline score calculation directly to wrapped calculator")
    void testForwardBaselineScore() {
        ScoreCalculator base = new BaseScoreCalculator();
        ScoreCalculatorDecorator decorator = new ConcreteScoreDecorator(base);

        int expectedScore = base.calculateFloorScore(20, 15, 25, 1);
        int decoratedScore = decorator.calculateFloorScore(20, 15, 25, 1);

        assertEquals(expectedScore, decoratedScore);
        assertSame(base, decorator.getWrapped());
    }

    @Test
    @DisplayName("Should throw NullPointerException when wrapped calculator is null")
    void testNullWrappedThrowsException() {
        assertThrows(NullPointerException.class, () -> new ConcreteScoreDecorator(null));
    }
}
