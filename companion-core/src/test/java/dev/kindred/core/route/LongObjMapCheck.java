package dev.kindred.core.route;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Objects;
import java.util.Random;

/**
 * Randomized differential and edge-case tests for {@link LongObjMap} against {@link HashMap}
 * (zero/negative keys, forced hash collisions, backward-shift deletion, resizing, clearing,
 * removal during iteration, and verifying {@link Side#ARRAY} integrity).
 */
public final class LongObjMapCheck {
    private static int checks = 0;

    public static void main(String[] args) {
        zeroAndNegativeKeys();
        forcedCollisionsAndBackwardShift();
        resizeClearAndRemoveIf();
        randomizedDifferential();
        sideArrayIntegrity();
        System.out.println("LongObjMapCheck: " + checks + " checks passed (50,000 differential ops)");
    }

    private static void zeroAndNegativeKeys() {
        var m = new LongObjMap<String>(16);
        long[] keys = {0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, Cell.asLong(-1000, -64, -1000)};
        for (int i = 0; i < keys.length; i++) {
            eq(m.put(keys[i], "v" + i), null, "insert edge key");
            check(m.containsKey(keys[i]), "contains edge key");
            eq(m.get(keys[i]), "v" + i, "get edge key");
        }
        eq(m.size(), keys.length, "edge size");
        eq(m.putIfAbsent(0L, "other"), "v0", "putIfAbsent keeps existing 0L");
        eq(m.remove(-1L), "v1", "remove -1L");
        check(!m.containsKey(-1L), "-1L removed");
        eq(m.remove(-1L), null, "double remove -1L");
        eq(m.get(Long.MIN_VALUE), "v2", "MIN_VALUE intact");
    }

    private static void forcedCollisionsAndBackwardShift() {
        // Choose keys sharing the same low 4 bits after Fibonacci multiply-shift.
        var m = new LongObjMap<Integer>(16);
        var ref = new HashMap<Long, Integer>();
        int mask = 15;
        long targetBucket = 7;
        long k = 1;
        long[] colliding = new long[6];
        int found = 0;
        while (found < colliding.length) {
            long h = k * 0x9E3779B97F4A7C15L;
            if (((int) (h ^ (h >>> 32)) & mask) == targetBucket) {
                colliding[found++] = k;
            }
            k++;
        }
        for (int i = 0; i < colliding.length; i++) {
            m.put(colliding[i], i);
            ref.put(colliding[i], i);
        }
        // Remove head, middle, and tail of collision chain to exercise backward-shift.
        for (int idx : new int[] {0, 3, 5, 1, 4, 2}) {
            eq(m.remove(colliding[idx]), ref.remove(colliding[idx]), "collision chain remove " + idx);
            for (var e : ref.entrySet()) {
                eq(m.get(e.getKey()), e.getValue(), "survivor lookup after removing " + idx);
            }
        }
        eq(m.size(), 0, "empty after full collision chain removal");
    }

    private static void resizeClearAndRemoveIf() {
        var m = new LongObjMap<Integer>(16);
        var ref = new HashMap<Long, Integer>();
        for (int i = 0; i < 4000; i++) {
            long key = Cell.asLong(i % 64 - 32, (i / 64) % 32 - 16, i / 2048);
            m.put(key, i);
            ref.put(key, i);
        }
        eq(m.size(), ref.size(), "size after resize");
        m.removeIfValue(v -> v % 3 == 0);
        ref.values().removeIf(v -> v % 3 == 0);
        eq(m.size(), ref.size(), "size after removeIfValue");
        for (var e : ref.entrySet()) eq(m.get(e.getKey()), e.getValue(), "lookup after removeIfValue");
        m.clear();
        ref.clear();
        check(m.isEmpty(), "isEmpty after clear");
        int usedCount = 0;
        for (boolean u : m.used()) if (u) usedCount++;
        eq(usedCount, 0, "clear leaves zero slots used");
    }

    private static void randomizedDifferential() {
        var r = new Random(0xC0FFEE42L);
        var fast = new LongObjMap<String>(16);
        var ref = new HashMap<Long, String>();
        for (int step = 0; step < 50_000; step++) {
            long k = switch (step % 250) {
                case 0 -> 0L;
                case 1 -> -1L;
                case 2 -> Long.MIN_VALUE;
                default -> Cell.asLong(r.nextInt(24) - 12, r.nextInt(16) - 8, r.nextInt(24) - 12);
            };
            int op = r.nextInt(10);
            if (op < 4) {
                String v = "v" + step;
                eq(fast.put(k, v), ref.put(k, v), "put@" + step);
            } else if (op < 6) {
                String v = "a" + step;
                eq(fast.putIfAbsent(k, v), ref.putIfAbsent(k, v), "putIfAbsent@" + step);
            } else if (op < 8) {
                eq(fast.get(k), ref.get(k), "get@" + step);
                eq(fast.containsKey(k), ref.containsKey(k), "containsKey@" + step);
            } else if (op == 8) {
                eq(fast.remove(k), ref.remove(k), "remove@" + step);
            } else if (step % 500 == 0) {
                int mod = 2 + r.nextInt(5);
                fast.removeIfValue(v -> (v.hashCode() & 0x7fffffff) % mod == 0);
                ref.values().removeIf(v -> (v.hashCode() & 0x7fffffff) % mod == 0);
            }
            if (fast.size() != ref.size()) {
                throw new AssertionError("size mismatch at step " + step + ": " + fast.size() + " vs " + ref.size());
            }
            if (step % 2500 == 0) {
                var a = new HashSet<>(fast.copyValues());
                var b = new HashSet<>(ref.values());
                check(a.equals(b), "copyValues mismatch at " + step);
            }
        }
        for (var e : ref.entrySet()) eq(fast.get(e.getKey()), e.getValue(), "final lookup");
    }

    private static void sideArrayIntegrity() {
        Side[] expected = Side.values();
        eq(Side.ARRAY.length, expected.length, "Side.ARRAY length");
        for (int i = 0; i < expected.length; i++) {
            eq(Side.ARRAY[i], expected[i], "Side.ARRAY[" + i + "] unchanged");
        }
    }

    private static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    private static void eq(Object a, Object b, String msg) {
        checks++;
        if (!Objects.equals(a, b)) throw new AssertionError("FAILED: " + msg + " (" + a + " != " + b + ")");
    }
}
