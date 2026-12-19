/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** C number types. The size of int, unsigned and double depends on the {@link Board}. */
public enum CType {
    BOOL(8, true), INT8(8, false), UINT8(8, true), INT16(16, false), UINT16(16, true), INT32(32, false), UINT32(32, true),
    FLOAT(32, false), DOUBLE(64, false);

    public final int bits;
    public final boolean unsigned;

    CType(int bits, boolean unsigned) {
        this.bits = bits;
        this.unsigned = unsigned;
    }

    public boolean real() { return this == FLOAT || this == DOUBLE; }

    /** The value as it looks after being stored in this (whole-number) type. */
    public long wrap(long v) {
        if (this == BOOL) return v != 0 ? 1 : 0;
        long m = v & ((1L << bits) - 1);
        return !unsigned && (m >> (bits - 1)) != 0 ? m - (1L << bits) : m;
    }

    /** Integer promotion: anything smaller than int becomes int before it is used. */
    public CType promoted(Board b) { return bits < b.intBits ? b.intType() : this; }

    /** "Usual arithmetic conversions" for two operands. */
    public static CType common(CType a, CType b, Board board) {
        if (a.real() || b.real()) return a == DOUBLE || b == DOUBLE ? DOUBLE : FLOAT;
        CType x = a.promoted(board), y = b.promoted(board);
        if (x.bits != y.bits) return x.bits > y.bits ? x : y;
        return x.unsigned ? x : y;
    }

    private static final Set<String> WORDS = new HashSet<String>(Arrays.asList("const", "volatile",
            "uint8_t", "uint16_t", "uint32_t", "int8_t", "int16_t", "int32_t", "unsigned", "signed", "int", "long", "short",
            "char", "byte", "bool", "boolean", "word", "float", "double"));

    public static boolean isTypeWord(String s) { return WORDS.contains(s); }

    /** Looks up a type written as one or more words, e.g. "unsigned long"; null if it is not a type. */
    public static CType named(String words, Board b) {
        StringBuilder sb = new StringBuilder();
        for (String w : words.trim().split("\\s+")) {
            if (!w.equals("const") && !w.equals("volatile")) sb.append(sb.length() > 0 ? " " : "").append(w);
        }
        switch (sb.toString()) {
            case "bool": case "boolean": return BOOL;
            case "int8_t": case "char": case "signed char": return INT8;
            case "uint8_t": case "byte": case "unsigned char": return UINT8;
            case "int": case "signed": case "signed int": return b.intType();
            case "int16_t": case "short": case "short int": return INT16;
            case "unsigned": case "unsigned int": return b.unsignedType();
            case "uint16_t": case "word": case "unsigned short": return UINT16;
            case "int32_t": case "long": case "long int": case "signed long": return INT32;
            case "uint32_t": case "unsigned long": case "unsigned long int": return UINT32;
            case "float": return FLOAT;
            case "double": return b.doubleType();
            default: return null;
        }
    }
}
