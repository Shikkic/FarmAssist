package farmassist;

import java.math.BigDecimal;
import java.util.*;

public final class Planner {
    // v0.2 fixtures. Each pair consumes one unfinished potion and one secondary.
    public enum Recipe {
        SUPER_ENERGY(52, 1175, "Mort Myre fungus"),
        SUPER_STRENGTH(55, 1250, "limpwurt root"),
        SUPER_ATTACK(45, 1000, "eye of newt");

        final int level, tenths;
        public final String secondary;

        Recipe(int level, int tenths, String secondary) {
            this.level = level;
            this.tenths = tenths;
            this.secondary = secondary;
        }
    }

    public static final class Stock {
        final int unfinished, secondary;
        public Stock(int unfinished, int secondary) {
            if (unfinished < 0 || secondary < 0) throw new IllegalArgumentException("Negative stock");
            this.unfinished = unfinished;
            this.secondary = secondary;
        }
    }

    public final BigDecimal gap, ready, shortfall, uncovered;
    public final Map<Recipe, Integer> missing;

    public static int xpForLevel(int level) {
        if (level < 1 || level > 99) throw new IllegalArgumentException("Level must be 1 to 99");
        int points = 0;
        for (int n = 1; n < level; n++)
            points += (int) (n + 300 * StrictMath.pow(2, n / 7.0));
        return points / 4;
    }

    // Complete snapshot only. Absent recipes have zero known stock.
    public Planner(int target, BigDecimal current, Map<Recipe, Stock> inventory) {
        if (current.signum() < 0) throw new IllegalArgumentException("Negative XP");
        long xp = current.movePointRight(1).longValueExact();
        long need = Math.max(0, xpForLevel(target) * 10L - xp);
        long available = 0;
        List<Recipe> unlocked = new ArrayList<>();
        for (Recipe r : Recipe.values()) {
            if (xp < xpForLevel(r.level) * 10L || !inventory.containsKey(r)) continue;
            Stock s = inventory.get(r);
            unlocked.add(r);
            available += (long) Math.min(s.unfinished, s.secondary) * r.tenths;
        }
        gap = BigDecimal.valueOf(need, 1);
        ready = BigDecimal.valueOf(available, 1);
        long remaining = Math.max(0, need - available);
        shortfall = BigDecimal.valueOf(remaining, 1);
        // Prefer more XP per extra ingredient, after using all ready stock.
        unlocked.sort(Comparator.comparingInt((Recipe r) -> r.tenths).reversed());
        Map<Recipe, Integer> items = new LinkedHashMap<>();
        for (Recipe r : unlocked) {
            if (remaining == 0) break;
            Stock s = inventory.get(r);
            int count = Math.min(s.unfinished - s.secondary,
                    (int) ((remaining + r.tenths - 1) / r.tenths));
            if (count <= 0) continue;
            items.put(r, count);
            remaining = Math.max(0, remaining - (long) count * r.tenths);
        }
        missing = Collections.unmodifiableMap(items);
        uncovered = BigDecimal.valueOf(remaining, 1);
    }

    public static void main(String[] args) {
        if (args.length != 4) {
            System.out.println("Usage: java -jar planner.jar currentXP targetLevel unfinishedAvantoe fungus");
            return;
        }
        Planner p = new Planner(Integer.parseInt(args[1]), new BigDecimal(args[0]),
                Map.of(Recipe.SUPER_ENERGY, new Stock(Integer.parseInt(args[2]), Integer.parseInt(args[3]))));
        System.out.printf("Gap %s XP | Ready %s XP | Short %s XP%n", p.gap, p.ready, p.shortfall);
        p.missing.forEach((r, n) -> System.out.println("Gather " + n + " x " + r.secondary));
        System.out.println("XP still uncovered after gathering: " + p.uncovered);
    }
}
