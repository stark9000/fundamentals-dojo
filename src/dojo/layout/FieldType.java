/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

import java.math.BigInteger;

/** C types the byte-layout labs understand. Only double has a different size on an AVR: 4 bytes instead of 8. */
public enum FieldType {
    UINT8("uint8_t", 1, false, false),
    INT8("int8_t", 1, true, false),
    UINT16("uint16_t", 2, false, false),
    INT16("int16_t", 2, true, false),
    UINT32("uint32_t", 4, false, false),
    INT32("int32_t", 4, true, false),
    UINT64("uint64_t", 8, false, false),
    INT64("int64_t", 8, true, false),
    FLOAT("float", 4, true, true),
    DOUBLE("double", 8, true, true);

    public final String cName;
    public final int size;
    public final boolean signed, isFloat;

    FieldType(String cName, int size, boolean signed, boolean isFloat) {
        this.cName = cName;
        this.size = size;
        this.signed = signed;
        this.isFloat = isFloat;
    }

    public int size(Platform p) { return this == DOUBLE ? p.doubleSize : size; }

    public long mask() { return size == 8 ? -1L : (1L << (size * 8)) - 1; }

    public long minValue() { return signed ? -(1L << (size * 8 - 1)) : 0; }
    public long maxValue() { return signed ? (1L << (size * 8 - 1)) - 1 : mask(); }

    /** The whole number written in "123", "-5", "0xFF" or "0b1010", before it is squeezed into the type. */
    private static BigInteger number(String text) {
        String t = text.trim();
        boolean neg = t.startsWith("-");
        if (neg || t.startsWith("+")) t = t.substring(1);
        if (t.startsWith("-") || t.startsWith("+")) throw new NumberFormatException("two signs");
        int radix = 10;
        if (t.startsWith("0b") || t.startsWith("0B")) radix = 2;
        else if (t.startsWith("0x") || t.startsWith("0X")) radix = 16;
        BigInteger v = new BigInteger(radix == 10 ? t : t.substring(2), radix);
        return neg ? v.negate() : v;
    }

    /** Parses a number (or a decimal for float) into the raw bit pattern; extra high bits are lost, as in C. */
    public long parse(String text) {
        if (isFloat) return Float.floatToIntBits(Float.parseFloat(text.trim())) & 0xFFFFFFFFL;
        return number(text).and(BigInteger.valueOf(mask())).longValue();
    }

    /** False when storing this number in the type loses information. Hex and binary may use the full bit width. */
    public boolean fits(String text) {
        if (isFloat) return !Float.isInfinite(Float.parseFloat(text.trim()));
        BigInteger v = number(text);
        String t = text.trim().toLowerCase(java.util.Locale.ROOT);
        long max = t.startsWith("0x") || t.startsWith("0b") ? mask() : maxValue();
        return v.compareTo(BigInteger.valueOf(minValue())) >= 0 && v.compareTo(BigInteger.valueOf(max)) <= 0;
    }

    /** Shows a raw bit pattern the way this type would interpret it. */
    public String format(long raw) {
        long v = raw & mask();
        if (isFloat) return Float.toString(Float.intBitsToFloat((int) v));
        if (signed && (v & (1L << (size * 8 - 1))) != 0) v -= (1L << (size * 8));
        return Long.toString(v);
    }

    @Override public String toString() { return cName; }
}
