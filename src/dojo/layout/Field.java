/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

/** One member of a struct: a plain value, an array, a bitfield or a nested struct. */
public class Field {
    public final String name;
    /** The type, or null for a nested struct. */
    public final FieldType type;
    /** The nested struct, or null. */
    public final StructDef struct;
    /** Number of array elements; 0 = not an array. */
    public final int count;
    /** Width of a bitfield; 0 = not a bitfield. */
    public final int bits;

    private Field(String name, FieldType type, StructDef struct, int count, int bits) {
        this.name = name;
        this.type = type;
        this.struct = struct;
        this.count = count;
        this.bits = bits;
    }

    public Field(String name, FieldType type) { this(name, type, null, 0, 0); }

    public static Field array(String name, FieldType type, int count) { return new Field(name, type, null, count, 0); }
    public static Field bits(String name, FieldType type, int bits) { return new Field(name, type, null, 0, bits); }
    public static Field nested(String name, StructDef def, int count) { return new Field(name, null, def, count, 0); }

    /** Size of one element in bytes. */
    public int elementSize(Platform p) { return struct != null ? new StructLayout(struct.fields, p).size() : type.size(p); }

    public int align(Platform p) {
        return struct != null ? new StructLayout(struct.fields, p).alignment() : Math.min(type.size(p), p.maxAlign);
    }

    public String typeName() { return struct != null ? "struct " + struct.name : type.cName; }

    /** The name as declared in C: "buf[8]", "mode : 3". */
    public String declarator() { return name + (count > 0 ? "[" + count + "]" : bits > 0 ? " : " + bits : ""); }
}
