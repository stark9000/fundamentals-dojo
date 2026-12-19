/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.fixed;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Clock cycles of fixed-point and float maths on an ATmega328P. The numbers are measurements, not estimates:
 * see resources/avr-cycles.txt for how they were taken.
 */
public final class AvrCostModel {
    public enum Op { ADD, SUB, MUL, DIV }

    /** Clock of an Arduino Nano or Uno. */
    public static final double MHZ = 16;

    private static final Map<String, int[]> TABLE = load();

    private AvrCostModel() {}

    private static Map<String, int[]> load() {
        Map<String, int[]> m = new HashMap<String, int[]>();
        try (InputStream in = AvrCostModel.class.getResourceAsStream("/dojo/resources/avr-cycles.txt")) {
            if (in == null) return m;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) {
                int eq = l.indexOf('=');
                if (eq < 0 || l.startsWith("#")) continue;
                String[] n = l.substring(eq + 1).trim().split("\\s+");
                int[] v = new int[n.length];
                for (int i = 0; i < v.length; i++) v[i] = Integer.parseInt(n[i]);
                m.put(l.substring(0, eq).trim(), v);
            }
        } catch (IOException | NumberFormatException e) {
            m.clear();
        }
        return m;
    }

    /** Average cycles for one operation in this format; -1 if there is no measurement. */
    public static int fixed(Op op, FixedPointFormat f, boolean round, boolean saturate) {
        int storage = f.totalBits() <= 8 ? 8 : f.totalBits() <= 16 ? 16 : 32;
        boolean scaled = op == Op.MUL || op == Op.DIV;
        int[] v = TABLE.get(op.name().toLowerCase(java.util.Locale.ROOT) + " " + storage + (f.signed ? " signed" : " unsigned")
                + (round && scaled ? " round" : " cut") + (saturate ? " saturate" : " wrap"));
        int i = scaled ? f.fracBits : 0;
        return v == null || i >= v.length ? -1 : v[i];
    }

    /** {average, fastest, slowest} for a float operation, or null. */
    public static int[] floating(Op op) {
        int[] v = TABLE.get("float");
        int i = op.ordinal() * 3;
        return v == null || v.length < 12 ? null : new int[] { v[i], v[i + 1], v[i + 2] };
    }
}
