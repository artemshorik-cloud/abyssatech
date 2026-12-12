package com.abyssaltech.worldgen;

/**
 * Computes where the Primordial Dragon lair of each ring is, purely from the world seed.
 * No Minecraft classes here on purpose: easy to test and the result never changes after a restart.
 *
 * Rule (agreed in the design doc):
 *  - take the digits of the seed (sign dropped)
 *  - ring k starts reading at digit k (ring 1 = 1st digit, ring 2 = 2nd digit, ...), wrapping around
 *  - how many digits to read (1..3) is derived from the seed itself: 1 + (digit after the 3-digit window) % 3
 *  - ring 1:  distance = baseDistance + number
 *  - ring k>1: distance = (baseDistance + number) * growth^(k-1)     (placeholder growth rule, see config)
 *  - every ring is at least minGap beyond the previous one
 *  - direction (angle) comes from a hash of seed and ring
 */
public final class LairRingCalculator {

    public record LairPos(int ring, int x, int z, double distance, double angleRad, int digitsUsed, long number) {
    }

    private LairRingCalculator() {
    }

    public static LairPos compute(long seed, int ring, int baseDistance, double growth, int minGap) {
        if (ring < 1) throw new IllegalArgumentException("ring must be >= 1");
        String digits = Long.toString(seed).replace("-", "");
        int len = digits.length();

        double previous = 0.0;
        LairPos result = null;
        for (int k = 1; k <= ring; k++) {
            int start = (k - 1) % len;
            int windowEnd = (start + 3) % len;
            int count = 1 + Character.digit(digits.charAt(windowEnd), 10) % 3;

            long number = 0;
            for (int i = 0; i < count; i++) {
                number = number * 10 + Character.digit(digits.charAt((start + i) % len), 10);
            }

            double distance = (baseDistance + number) * Math.pow(growth, k - 1);
            if (k > 1 && distance < previous + minGap) {
                distance = previous + minGap;
            }
            previous = distance;

            double angle = hashToUnit(seed, k) * Math.PI * 2.0;
            int x = (int) Math.round(Math.cos(angle) * distance);
            int z = (int) Math.round(Math.sin(angle) * distance);
            result = new LairPos(k, x, z, distance, angle, count, number);
        }
        return result;
    }

    /** splitmix64 -> [0, 1) */
    private static double hashToUnit(long seed, int ring) {
        long z = seed + ring * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }
}
