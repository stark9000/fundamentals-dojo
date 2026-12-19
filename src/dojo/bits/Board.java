/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

/** The two worlds of C on Arduino boards: they differ in the size of int and of double. */
public enum Board {
    NANO("Arduino Nano / Uno (AVR)", 16), ESP32("ESP32 / ESP8266", 32);

    public final String label;
    public final int intBits;

    Board(String label, int intBits) {
        this.label = label;
        this.intBits = intBits;
    }

    public CType intType() { return intBits == 16 ? CType.INT16 : CType.INT32; }
    public CType unsignedType() { return intBits == 16 ? CType.UINT16 : CType.UINT32; }
    /** On an AVR, double is only another name for float. */
    public CType doubleType() { return intBits == 16 ? CType.FLOAT : CType.DOUBLE; }
}
