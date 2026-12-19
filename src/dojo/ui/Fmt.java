/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import java.math.BigDecimal;
import java.math.MathContext;

/** Number formatting without scientific notation. */
public final class Fmt {
    private Fmt() {}

    public static String num(double x) { return num(x, 12); }

    public static String num(double x, int digits) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return String.valueOf(x);
        BigDecimal b = new BigDecimal(x);
        if (b.signum() == 0) return "0";
        return b.round(new MathContext(digits)).stripTrailingZeros().toPlainString();
    }
}
