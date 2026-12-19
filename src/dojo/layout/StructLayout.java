/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Computes where each field of a C struct lands in memory, including compiler padding, arrays, bitfields and
 * nested structs. Follows the rules of gcc; checked against avr-gcc, arm-none-eabi-gcc and xtensa-lx106-elf-gcc.
 */
public class StructLayout {
    /** A run of bits that belongs to one value, or padding when {@code name} is null. Bit 0 is the lowest bit of byte 0. */
    public static class Slot {
        public final int bit, length;
        /** "x", "buf[2]", "pos.x" ... */
        public final String name;
        /** Index of the top-level field, -1 for padding. */
        public final int field;

        Slot(int bit, int length, String name, int field) {
            this.bit = bit;
            this.length = length;
            this.name = name;
            this.field = field;
        }

        public boolean isPadding() { return name == null; }
        public boolean wholeBytes() { return bit % 8 == 0 && length % 8 == 0; }
    }

    private final List<Field> fields;
    private final List<Slot> slots = new ArrayList<Slot>();
    private final int[] starts;         // first bit of each field
    private final int size, alignment;
    private final Platform platform;

    public StructLayout(List<Field> fields, Platform p) {
        this.fields = new ArrayList<Field>(fields);
        this.platform = p;
        starts = new int[fields.size()];
        int pos = 0, maxA = 1;
        for (int i = 0; i < starts.length; i++) {
            Field f = fields.get(i);
            int a = f.align(p), start;
            maxA = Math.max(maxA, a);
            if (f.bits > 0) {
                // On 32-bit chips a bitfield moves to a new unit when it would stick out of the current one.
                // avr-gcc, and packed structs, simply put it after the bits before it.
                int unit = a * 8;
                boolean fits = p.maxAlign == 1 || (pos % unit + f.bits + unit - 1) / unit <= f.type.size(p) * 8 / unit;
                start = fits ? pos : up(pos, unit);
                pad(pos, start);
                slots.add(new Slot(start, f.bits, f.name, i));
                pos = start + f.bits;
            } else {
                start = up(pos, a * 8);
                pad(pos, start);
                int element = f.elementSize(p) * 8;
                for (int k = 0; k < Math.max(1, f.count); k++) {
                    String name = f.count > 0 ? f.name + "[" + k + "]" : f.name;
                    if (f.struct == null) {
                        slots.add(new Slot(start + k * element, element, name, i));
                    } else {
                        for (Slot s : new StructLayout(f.struct.fields, p).slots) {
                            slots.add(new Slot(start + k * element + s.bit, s.length, s.isPadding() ? null : name + "." + s.name, s.isPadding() ? -1 : i));
                        }
                    }
                }
                pos = start + element * Math.max(1, f.count);
            }
            starts[i] = start;
        }
        int end = up(pos, maxA * 8);
        pad(pos, end);
        size = end / 8;
        alignment = maxA;
    }

    private static int up(int v, int unit) { return (v + unit - 1) / unit * unit; }

    /** Adds padding, split at the first byte boundary so that odd bits and whole bytes are separate. */
    private void pad(int from, int to) {
        int edge = Math.min(to, up(from, 8));
        if (edge > from) slots.add(new Slot(from, edge - from, null, -1));
        if (to > edge) slots.add(new Slot(edge, to - edge, null, -1));
    }

    public List<Slot> slots() { return Collections.unmodifiableList(slots); }
    public int size() { return size; }
    public int alignment() { return alignment; }

    public int paddingBits() {
        int n = 0;
        for (Slot s : slots) if (s.isPadding()) n += s.length;
        return n;
    }

    /** "7 bytes", "1 byte and 3 bits", "0 bytes". */
    public String paddingText() { return amount(paddingBits()); }

    private static String amount(int bits) {
        int by = bits / 8, b = bits % 8;
        String s = by + (by == 1 ? " byte" : " bytes"), t = b + (b == 1 ? " bit" : " bits");
        return b == 0 ? s : by == 0 ? t : s + " and " + t;
    }

    /** Byte offset of a field (0-based), or -1. */
    public int offsetOf(int field) { return field < 0 || field >= starts.length ? -1 : starts[field] / 8; }

    /** First bit of a field, counted from the start of the struct. */
    public int bitOf(int field) { return starts[field]; }

    private int length(Field f) { return f.bits > 0 ? f.bits : f.elementSize(platform) * 8 * Math.max(1, f.count); }

    /** Bits of padding directly before a field; with index = number of fields, the padding at the end. */
    private int gapBefore(int i) {
        int from = i == 0 ? 0 : starts[i - 1] + length(fields.get(i - 1));
        return (i == starts.length ? size * 8 : starts[i]) - from;
    }

    private String place(int bit, boolean withBit) { return bit / 8 + (withBit ? " bit " + bit % 8 : ""); }

    public String describe() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= starts.length; i++) {
            int gap = gapBefore(i);
            if (gap > 0) {
                int from = (i == starts.length ? size * 8 : starts[i]) - gap;
                sb.append("+").append(place(from, from % 8 != 0)).append(": ").append(amount(gap)).append(" of padding\n");
            }
            if (i == starts.length) break;
            Field f = fields.get(i);
            sb.append("+").append(place(starts[i], f.bits > 0)).append(": ").append(f.declarator()).append(" (").append(f.typeName()).append(", ");
            if (f.count > 0) sb.append(f.count).append(" x ").append(f.elementSize(platform)).append(" = ");
            sb.append(amount(length(f))).append(")\n");
        }
        return sb.append("sizeof = ").append(size).toString();
    }

    /** The C declaration, with the declarations of nested structs first. */
    public String toC(String name, boolean annotate) {
        StringBuilder sb = new StringBuilder();
        Set<StructDef> inner = new LinkedHashSet<StructDef>();
        for (Field f : fields) if (f.struct != null) inner.add(f.struct);
        for (StructDef d : inner) sb.append(new StructLayout(d.fields, platform).toC(d.name, annotate)).append("\n\n");
        int w = 9;
        for (Field f : fields) w = Math.max(w, f.typeName().length());
        sb.append("struct ").append(name).append(" {\n");
        for (int i = 0; i <= starts.length; i++) {
            if (annotate && gapBefore(i) > 0) sb.append("    /* ").append(amount(gapBefore(i))).append(" padding */\n");
            if (i == starts.length) break;
            Field f = fields.get(i);
            sb.append("    ").append(String.format("%-" + w + "s", f.typeName())).append(' ').append(f.declarator()).append(';');
            if (annotate) sb.append("   // offset ").append(f.bits > 0 ? place(starts[i], true) : String.valueOf(starts[i] / 8));
            sb.append('\n');
        }
        sb.append('}');
        if (platform.packed) sb.append(" __attribute__((packed))");
        sb.append(';');
        if (annotate) sb.append("   // sizeof = ").append(size);
        return sb.toString();
    }

    /** Same fields, strictest alignment first and bitfields together at the end: the classic way to shrink padding. */
    public static List<Field> optimized(List<Field> in) {
        final Platform p = Platform.MCU32;
        List<Field> out = new ArrayList<Field>(in);
        Collections.sort(out, new Comparator<Field>() {
            @Override public int compare(Field a, Field b) {
                if ((a.bits > 0) != (b.bits > 0)) return a.bits > 0 ? 1 : -1;
                return b.align(p) - a.align(p);
            }
        });
        return new StructLayout(out, p).size() <= new StructLayout(in, p).size() ? out : new ArrayList<Field>(in);
    }
}
