package me.armorhud;

/** Строка, которую пересобирают только при смене чисел, из которых она сделана. */
final class Memo {
    private long a, b;
    String text;

    boolean stale(long first) {
        return stale(first, 0);
    }

    boolean stale(long first, long second) {
        if (text != null && a == first && b == second) {
            return false;
        }
        a = first;
        b = second;
        return true;
    }
}
