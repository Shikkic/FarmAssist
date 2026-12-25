package farmassist;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;
import static farmassist.Planner.Recipe.*;
import farmassist.Planner.Stock;

public class PlannerTest {
    private Planner goal(String xp, int potions, int fungi) {
        return new Planner(70, new BigDecimal(xp), Map.of(SUPER_ENERGY, new Stock(potions, fungi)));
    }

    @Test public void acceptanceA1() {
        Planner p = goal("737450", 5, 1);
        assertEquals("177.0", p.gap.toString());
        assertEquals("117.5", p.ready.toString());
        assertEquals("59.5", p.shortfall.toString());
        assertEquals(Map.of(SUPER_ENERGY, 1), p.missing);
        assertEquals(0, p.uncovered.signum());
    }

    @Test public void complete() {
        assertTrue(goal("737627", 5, 0).missing.isEmpty());
        assertEquals(0, goal("737628", 5, 0).gap.signum());
    }

    @Test public void fractionalBoundary() {
        assertEquals(1, goal("737509.4", 5, 1).missing.size());
        assertTrue(goal("737509.5", 5, 1).missing.isEmpty());
    }

    @Test public void outOfStock() {
        assertEquals("59.5", goal("737450", 1, 1).uncovered.toString());
    }

    @Test public void lockedRecipe() {
        assertEquals(0, goal("0", 5, 5).ready.signum());
    }

    @Test public void mixed() {
        Planner p = new Planner(70, new BigDecimal("737450"), Map.of(
            SUPER_ATTACK, new Stock(1, 1), SUPER_ENERGY, new Stock(5, 0),
            SUPER_STRENGTH, new Stock(2, 0)));
        assertEquals(Map.of(SUPER_STRENGTH, 1), p.missing);
    }

    @Test(expected=IllegalArgumentException.class) public void invalidLevel() {
        Planner.xpForLevel(100);
    }

    @Test(expected=IllegalArgumentException.class) public void invalidInventory() {
        new Stock(-1, 0);
    }
}
