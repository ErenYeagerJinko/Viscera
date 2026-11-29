package com.viscera.engine.generation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BudgetManagerTest {

    @Test
    @DisplayName("Should scale threat and hazard budgets proportionally to floor depth")
    void testFloorScaling() {
        BudgetManager b1 = new BudgetManager(1);
        assertEquals(100, b1.getRemainingThreatBudget());
        assertEquals(100, b1.getRemainingHazardBudget());

        BudgetManager b3 = new BudgetManager(3);
        assertEquals(300, b3.getRemainingThreatBudget());
        assertEquals(300, b3.getRemainingHazardBudget());
    }

    @Test
    @DisplayName("Should deduct spent threat and hazard points correctly")
    void testSpendBudget() {
        BudgetManager budget = new BudgetManager(2); // 200 threat, 200 hazard

        assertTrue(budget.canAffordEnemy(50));
        budget.spendEnemyBudget(50);
        assertEquals(150, budget.getRemainingThreatBudget());

        assertTrue(budget.canAffordHazard(40));
        budget.spendHazardBudget(40);
        assertEquals(160, budget.getRemainingHazardBudget());
    }

    @Test
    @DisplayName("Should reject and throw exception when overspending")
    void testOverspendException() {
        BudgetManager budget = new BudgetManager(1); // 100 threat

        assertFalse(budget.canAffordEnemy(101));
        assertThrows(IllegalStateException.class, () -> budget.spendEnemyBudget(150));
    }

    @Test
    @DisplayName("Should restore full allocations on reset")
    void testReset() {
        BudgetManager budget = new BudgetManager(1);
        budget.spendEnemyBudget(50);
        budget.spendHazardBudget(20);

        assertEquals(50, budget.getRemainingThreatBudget());
        assertEquals(80, budget.getRemainingHazardBudget());

        budget.reset();
        assertEquals(100, budget.getRemainingThreatBudget());
        assertEquals(100, budget.getRemainingHazardBudget());
    }
}
