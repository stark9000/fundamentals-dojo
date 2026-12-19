/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

/** Helpers to turn integers into byte arrays and back in either byte order. */
public final class ByteOrderUtil {
    private ByteOrderUtil() {}

    public static byte[] toBytes(long v, int size, boolean littleEndian) {
        byte[] b = new byte[size];
        for (int i = 0; i < size; i++) {
            int shift = 8 * (littleEndian ? i : size - 1 - i);
            b[i] = (byte) (v >> shift);
        }
        return b;
    }

    public static long fromBytes(byte[] b, boolean littleEndian) {
        long v = 0;
        int n = b.length;
        for (int i = 0; i < n; i++) {
            int shift = 8 * (littleEndian ? i : n - 1 - i);
            v |= (long) (b[i] & 0xFF) << shift;
        }
        return v;
    }

    public static String hexByte(byte b) { return String.format("%02X", b & 0xFF); }

    public static String hexBytes(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < b.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(hexByte(b[i]));
        }
        return sb.toString();
    }
}
