/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.fixed;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * A Qm.n fixed-point format stored in 1..32 bits. For signed formats the m integer bits include the sign bit,
 * so Q8.8 signed is an int16_t holding value * 256.
 */
public class FixedPointFormat {
    /** Raw stored integer plus whether the operation overflowed the format. */
    public static class Result {
        public final long raw;
        public final boolean overflow;

        Result(long raw, boolean overflow) {
            this.raw = raw;
            this.overflow = overflow;
        }
    }

    public final int intBits, fracBits;
    public final boolean signed;

    public FixedPointFormat(int intBits, int fracBits, boolean signed) {
        if (intBits < 0 || fracBits < 0 || intBits + fracBits < 1 || intBits + fracBits > 32) {
            throw new IllegalArgumentException("Total bits must be between 1 and 32");
        }
        this.intBits = intBits;
        this.fracBits = fracBits;
        this.signed = signed;
    }

    public int totalBits() { return intBits + fracBits; }
    public long minRaw() { return signed ? -(1L << (totalBits() - 1)) : 0; }
    public long maxRaw() { return signed ? (1L << (totalBits() - 1)) - 1 : (1L << totalBits()) - 1; }
    public double scale() { return (double) (1L << fracBits); }
    public double resolution() { return 1.0 / scale(); }
    public double minValue() { return minRaw() / scale(); }
    public double maxValue() { return maxRaw() / scale(); }
    public double toDouble(long raw) { return raw / scale(); }

    public String name() { return (signed ? "Q" : "UQ") + intBits + "." + fracBits; }

    public String ctype() {
        int t = totalBits();
        String base = t <= 8 ? "8" : t <= 16 ? "16" : "32";
        return (signed ? "int" : "uint") + base + "_t";
    }

    /** Wraps any integer into this format's bit width (two's complement for signed formats). */
    public long wrap(long raw) {
        int t = totalBits();
        long v = raw & ((1L << t) - 1);
        if (signed && (v & (1L << (t - 1))) != 0) v -= (1L << t);
        return v;
    }

    private Result fit(BigInteger v, boolean saturate) {
        BigInteger lo = BigInteger.valueOf(minRaw()), hi = BigInteger.valueOf(maxRaw());
        if (v.compareTo(lo) >= 0 && v.compareTo(hi) <= 0) return new Result(v.longValue(), false);
        if (saturate) return new Result(v.compareTo(lo) < 0 ? minRaw() : maxRaw(), true);
        return new Result(wrap(v.longValue()), true);
    }

    public Result fromDouble(double x, boolean round, boolean saturate) {
        if (Double.isNaN(x)) return new Result(0, true);
        if (Double.isInfinite(x)) return new Result(x > 0 ? maxRaw() : minRaw(), true);
        BigDecimal scaled = new BigDecimal(x).multiply(new BigDecimal(1L << fracBits));
        BigInteger v = scaled.setScale(0, round ? RoundingMode.HALF_UP : RoundingMode.DOWN).toBigInteger();
        return fit(v, saturate);
    }

    public Result add(long a, long b, boolean saturate) {
        return fit(BigInteger.valueOf(a).add(BigInteger.valueOf(b)), saturate);
    }

    public Result sub(long a, long b, boolean saturate) {
        return fit(BigInteger.valueOf(a).subtract(BigInteger.valueOf(b)), saturate);
    }

    /** (a * b) >> fracBits, computed with a double-width intermediate like good C code does. */
    public Result mul(long a, long b, boolean round, boolean saturate) {
        BigInteger p = BigInteger.valueOf(a).multiply(BigInteger.valueOf(b));
        if (round && fracBits > 0) p = p.add(BigInteger.ONE.shiftLeft(fracBits - 1));
        return fit(p.shiftRight(fracBits), saturate);
    }

    /** (a << fracBits) / b with a double-width numerator. */
    public Result div(long a, long b, boolean round, boolean saturate) {
        if (b == 0) throw new ArithmeticException("Division by zero");
        BigInteger n = BigInteger.valueOf(a).shiftLeft(fracBits), d = BigInteger.valueOf(b);
        BigInteger[] qr = n.divideAndRemainder(d);
        BigInteger q = qr[0];
        if (round && qr[1].signum() != 0 && qr[1].abs().shiftLeft(1).compareTo(d.abs()) >= 0) {
            q = q.add(BigInteger.valueOf(n.signum() * d.signum()));
        }
        return fit(q, saturate);
    }

    public String toBinary(long raw) {
        int t = totalBits();
        long v = raw & ((1L << t) - 1);
        StringBuilder sb = new StringBuilder();
        for (int i = t - 1; i >= 0; i--) {
            sb.append(((v >> i) & 1) != 0 ? '1' : '0');
            if (i == fracBits && fracBits > 0 && intBits > 0) sb.append('.');
            else if (i > 0 && i % 4 == 0) sb.append(' ');
        }
        return sb.toString();
    }

    public String toHex(long raw) {
        long v = raw & ((1L << totalBits()) - 1);
        return String.format("0x%0" + ((totalBits() + 3) / 4) + "X", v);
    }
}
