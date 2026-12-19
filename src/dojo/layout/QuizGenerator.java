/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Produces random "sizeof / offsetof / which byte is where" questions. */
public class QuizGenerator {
    public static class Question {
        public final String prompt, code, explanation;
        public final long answer;
        public final int radix, points;
        public final StructLayout layout;
        public final byte[] bytes;
        public final String[] captions;

        Question(String prompt, String code, long answer, int radix, int points, String explanation,
                 StructLayout layout, byte[] bytes, String[] captions) {
            this.prompt = prompt;
            this.code = code;
            this.answer = answer;
            this.radix = radix;
            this.points = points;
            this.explanation = explanation;
            this.layout = layout;
            this.bytes = bytes;
            this.captions = captions;
        }
    }

    private static final String[] NAMES = { "id", "flags", "count", "temp", "crc", "mode", "level", "speed", "value", "status" };
    private final Random rnd = new Random();

    public Question next() {
        switch (rnd.nextInt(3)) {
            case 0: return sizeQuestion();
            case 1: return offsetQuestion();
            default: return byteQuestion();
        }
    }

    private static final FieldType[] COMMON = { FieldType.UINT8, FieldType.INT8, FieldType.UINT16, FieldType.INT16,
        FieldType.UINT32, FieldType.INT32, FieldType.FLOAT };
    private static final FieldType[] WIDE = { FieldType.UINT64, FieldType.INT64, FieldType.DOUBLE };

    private FieldType common() { return COMMON[rnd.nextInt(COMMON.length)]; }

    /** Plain fields; about half of the structs also get one array, 64-bit value, nested struct or pair of bitfields. */
    private List<Field> randomFields() {
        int n = 3 + rnd.nextInt(3);
        List<String> names = new ArrayList<String>(Arrays.asList(NAMES));
        Collections.shuffle(names, rnd);
        List<Field> f = new ArrayList<Field>();
        for (int i = 0; i < n; i++) f.add(new Field(names.get(i), common()));
        int at = rnd.nextInt(n);
        String name = names.get(at);
        switch (rnd.nextInt(8)) {
            case 0: f.set(at, Field.array(name, common(), 2 + rnd.nextInt(4))); break;
            case 1: f.set(at, new Field(name, WIDE[rnd.nextInt(WIDE.length)])); break;
            case 2:
                f.set(at, Field.nested(name, new StructDef("Inner", Arrays.asList(new Field("a", common()), new Field("b", common()))), 0));
                break;
            case 3:
                FieldType t = rnd.nextBoolean() ? FieldType.UINT8 : FieldType.UINT16;
                f.set(at, Field.bits(name, t, 1 + rnd.nextInt(6)));
                f.add(at + 1, Field.bits(names.get(n), t, 1 + rnd.nextInt(6)));
                break;
            default: break;
        }
        return f;
    }

    private Platform randomPlatform() {
        Platform[] ps = { Platform.AVR, Platform.MCU32, Platform.MCU32 };
        return ps[rnd.nextInt(ps.length)];
    }

    private static String rules(Platform p, List<Field> fields) {
        String s = p == Platform.AVR
                ? "AVR never pads between whole bytes: every field simply follows the previous one."
                : "Each field starts at a multiple of its own size (max 8), and the struct size is rounded up to its largest alignment.";
        for (Field f : fields) {
            if (f.count > 0) s += "\nAn array is aligned like one of its elements.";
            if (f.struct != null) s += "\nA nested struct is aligned like its widest member, and keeps its own padding.";
            if (f.type == FieldType.DOUBLE) s += p == Platform.AVR ? "\nOn an AVR a double has only 4 bytes." : "\nA double has 8 bytes.";
            if (f.bits > 0) return s + (p == Platform.AVR ? "\nNeighbouring bitfields follow each other without a gap. The last byte is filled up."
                    : "\nNeighbouring bitfields share bytes, as long as they fit into one " + f.type.cName + ".");
        }
        return s;
    }

    private Question sizeQuestion() {
        List<Field> f = randomFields();
        Platform p = randomPlatform();
        StructLayout lay = new StructLayout(f, p);
        return new Question("What is sizeof(struct S) on " + p.label + "?", lay.toC("S", false), lay.size(), 10, 10,
                rules(p, f) + "\n\n" + lay.describe(), lay, null, null);
    }

    private Question offsetQuestion() {
        List<Field> f = randomFields();
        Platform p = randomPlatform();
        StructLayout lay = new StructLayout(f, p);
        int idx;
        do {
            idx = 1 + rnd.nextInt(f.size() - 1);
        } while (f.get(idx).bits > 0);      // C has no offsetof for bitfields
        return new Question("What is offsetof(struct S, " + f.get(idx).name + ") on " + p.label + "?",
                lay.toC("S", false), lay.offsetOf(idx), 10, 15, rules(p, f) + "\n\n" + lay.describe(), lay, null, null);
    }

    private Question byteQuestion() {
        FieldType t = rnd.nextBoolean() ? FieldType.UINT16 : FieldType.UINT32;
        long raw = rnd.nextLong() & t.mask();
        boolean little = rnd.nextBoolean();
        int k = rnd.nextInt(t.size);
        byte[] bytes = ByteOrderUtil.toBytes(raw, t.size, little);
        String hex = String.format("0x%0" + (t.size * 2) + "X", raw);
        String cpu = little ? "little-endian CPU (AVR, ESP32, ARM Cortex-M, x86)" : "big-endian device (network order, many sensor chips)";
        String code = t.cName + " value = " + hex + ";\n// stored in memory by a " + cpu;
        String[] caps = new String[t.size];
        for (int i = 0; i < t.size; i++) {
            boolean lsb = little ? i == 0 : i == t.size - 1;
            boolean msb = little ? i == t.size - 1 : i == 0;
            caps[i] = lsb ? "LSB" : msb ? "MSB" : "";
        }
        List<Field> one = new ArrayList<Field>();
        one.add(new Field("value", t));
        return new Question("Which byte (in hex) is stored at address base+" + k + "?", code, bytes[k] & 0xFF, 16, 10,
                (little ? "Little-endian keeps the least significant byte at the LOWEST address."
                        : "Big-endian keeps the most significant byte at the LOWEST address.")
                        + "\nBytes from base+0 upward: " + ByteOrderUtil.hexBytes(bytes),
                new StructLayout(one, Platform.PACKED), bytes, caps);
    }
}
