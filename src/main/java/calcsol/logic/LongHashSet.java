package calcsol.logic;

/**
 * A small set of long values (open addressing, linear probing).
 * Used by the solver to remember visited positions without creating
 * millions of Long objects. The value 0 is reserved as "empty slot".
 */
class LongHashSet {

    private long[] table;
    private int size;

    LongHashSet(int initialCapacityPowerOfTwo) {
        table = new long[1 << initialCapacityPowerOfTwo];
    }

    /** Adds the key; returns false if it was already present. */
    boolean add(long key) {
        if (key == 0) {
            key = 1; // 0 marks empty slots
        }
        if (size * 2 >= table.length) {
            grow();
        }
        int mask = table.length - 1;
        int i = (int) (mix(key) & mask);
        while (table[i] != 0) {
            if (table[i] == key) {
                return false;
            }
            i = (i + 1) & mask;
        }
        table[i] = key;
        size++;
        return true;
    }

    int size() {
        return size;
    }

    private void grow() {
        long[] old = table;
        table = new long[old.length * 2];
        size = 0;
        for (long k : old) {
            if (k != 0) {
                add(k);
            }
        }
    }

    private static long mix(long x) {
        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        return x;
    }
}
