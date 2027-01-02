package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Open-addressed primitive {@code long -> V} map using Fibonacci multiply-shift hashing
 * and backward-shift deletion (no tombstones, no {@link Long} boxing, no red-black treeification).
 * Not thread-safe; matches {@link Sight}'s single-player ownership.
 */
final class LongObjMap<V> {
    private long[] keys;
    private Object[] values;
    private boolean[] used;
    private int size;

    LongObjMap() {
        this(32);
    }

    LongObjMap(int initialCapacity) {
        int cap = 16;
        while (cap < initialCapacity) cap <<= 1;
        this.keys = new long[cap];
        this.values = new Object[cap];
        this.used = new boolean[cap];
    }

    private static int hash(long key, int mask) {
        long h = key * 0x9E3779B97F4A7C15L;
        return (int) (h ^ (h >>> 32)) & mask;
    }

    private int find(long key) {
        int mask = keys.length - 1;
        int i = hash(key, mask);
        while (used[i]) {
            if (keys[i] == key) return i;
            i = (i + 1) & mask;
        }
        return -1;
    }

    int size() { return size; }

    boolean isEmpty() { return size == 0; }

    boolean containsKey(long key) { return find(key) >= 0; }

    @SuppressWarnings("unchecked")
    V get(long key) {
        int i = find(key);
        return i >= 0 ? (V) values[i] : null;
    }

    @SuppressWarnings("unchecked")
    V put(long key, V value) {
        if ((size + 1) * 2 > keys.length) grow();
        int mask = keys.length - 1;
        int i = hash(key, mask);
        while (used[i]) {
            if (keys[i] == key) {
                V prev = (V) values[i];
                values[i] = value;
                return prev;
            }
            i = (i + 1) & mask;
        }
        used[i] = true;
        keys[i] = key;
        values[i] = value;
        size++;
        return null;
    }

    @SuppressWarnings("unchecked")
    V putIfAbsent(long key, V value) {
        if ((size + 1) * 2 > keys.length) grow();
        int mask = keys.length - 1;
        int i = hash(key, mask);
        while (used[i]) {
            if (keys[i] == key) return (V) values[i];
            i = (i + 1) & mask;
        }
        used[i] = true;
        keys[i] = key;
        values[i] = value;
        size++;
        return null;
    }

    @SuppressWarnings("unchecked")
    V remove(long key) {
        int i = find(key);
        if (i < 0) return null;
        V prev = (V) values[i];
        removeAt(i);
        return prev;
    }

    private void removeAt(int hole) {
        int mask = keys.length - 1;
        int i = (hole + 1) & mask;
        while (used[i]) {
            int ideal = hash(keys[i], mask);
            if (((i - ideal) & mask) >= ((i - hole) & mask)) {
                keys[hole] = keys[i];
                values[hole] = values[i];
                hole = i;
            }
            i = (i + 1) & mask;
        }
        used[hole] = false;
        values[hole] = null;
        size--;
    }

    void removeIfValue(Predicate<V> filter) {
        if (size == 0) return;
        int mask = keys.length - 1;
        for (int i = 0; i <= mask; ) {
            @SuppressWarnings("unchecked")
            boolean drop = used[i] && filter.test((V) values[i]);
            if (drop) {
                // Backward-shift may pull an earlier-visited element forward or a later element into i; re-check i.
                removeAt(i);
            } else {
                i++;
            }
        }
    }

    void clear() {
        if (size == 0) return;
        Arrays.fill(used, false);
        Arrays.fill(values, null);
        size = 0;
    }

    @SuppressWarnings("unchecked")
    List<V> copyValues() {
        var out = new ArrayList<V>(size);
        for (int i = 0; i < used.length; i++) {
            if (used[i]) out.add((V) values[i]);
        }
        return List.copyOf(out);
    }

    /** Returns raw backing arrays for zero-allocation iteration inside {@link Sight}. */
    long[] keys() { return keys; }

    Object[] values() { return values; }

    boolean[] used() { return used; }

    private void grow() {
        long[] oldK = keys;
        Object[] oldV = values;
        boolean[] oldU = used;
        int newCap = oldK.length << 1;
        int mask = newCap - 1;
        keys = new long[newCap];
        values = new Object[newCap];
        used = new boolean[newCap];
        for (int i = 0; i < oldK.length; i++) {
            if (!oldU[i]) continue;
            int j = hash(oldK[i], mask);
            while (used[j]) j = (j + 1) & mask;
            used[j] = true;
            keys[j] = oldK[i];
            values[j] = oldV[i];
        }
    }
}
