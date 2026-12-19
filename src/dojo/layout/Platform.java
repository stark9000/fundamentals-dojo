/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.layout;

/** Layout rules. All of these CPUs are little-endian; they differ in padding and in the size of double. */
public enum Platform {
    AVR("AVR 8-bit (Arduino Uno/Nano)", 1, 4, false),
    MCU32("32-bit MCU (ESP32, ESP8266, ARM Cortex-M)", 8, 8, false),
    PACKED("32-bit MCU with __attribute__((packed))", 1, 8, true);

    public final String label;
    /** Largest alignment the compiler will ever insert padding for. */
    public final int maxAlign;
    public final int doubleSize;
    public final boolean packed;

    Platform(String label, int maxAlign, int doubleSize, boolean packed) {
        this.label = label;
        this.maxAlign = maxAlign;
        this.doubleSize = doubleSize;
        this.packed = packed;
    }

    @Override public String toString() { return label; }
}
