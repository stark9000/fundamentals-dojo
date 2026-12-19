/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

/** Turns an answer into a complete Arduino sketch, so that it can be tried on a real board. */
public final class SketchWriter {
    private SketchWriter() {}

    /**
     * A sketch that runs the player's code for every register value, compares it with the reference solution and
     * counts clock cycles. It works on a copy: the real register is never written, because changing the clock,
     * serial port or sleep registers would stop the sketch itself.
     *
     * The functions live in structs so that the Arduino IDE does not generate prototypes for them.
     */
    public static String forPuzzle(Puzzle p, int level, String code) throws CProgram.CException {
        String type = "uint" + p.width + "_t";
        boolean register = p.goal != Puzzle.Goal.VALUE;
        StringBuilder s = new StringBuilder();
        s.append("// Fundamentals Dojo, level ").append(level).append(": ").append(p.title).append('\n');
        s.append("// ").append(p.story).append('\n');
        s.append("//\n// For an Arduino Nano or Uno. Upload it, then open the Serial Monitor at 9600 baud.\n");
        if (register) {
            s.append("// The code works on a copy, so the real ").append(p.varName).append(" is not changed.\n");
            s.append("// On the real register, changing a single bit can be even faster than shown here.\n");
        }
        s.append("\n// counts CPU clock cycles with Timer1\nstruct Cycles {\n");
        s.append("  static void start() { TCCR1A = 0; TCCR1B = 1; }\n");
        s.append("  static uint16_t now() { return TCNT1; }\n};\n\n");
        if (p.width == 8) {
            s.append("// prints a byte with all its zeros\nstruct Show {\n  static void bits(uint8_t x) {\n");
            s.append("    for (int8_t i = 7; i >= 0; i--) Serial.print(bitRead(x, i));\n    Serial.println();\n  }\n};\n\n");
        }
        if (register) s.append("#undef ").append(p.varName).append("   // from here on it is an ordinary variable\n\n");
        s.append("#ifndef bitToggle\n#define bitToggle(value, bit) ((value) ^= (1UL << (bit)))\n#endif\n\n");
        function(s, "YourCode", type, p, code);
        function(s, "Reference", type, p, p.solution);
        s.append("// does nothing: shows how many cycles the call itself takes\nstruct Empty {\n  __attribute__((noinline)) static ")
                .append(type).append(" run(").append(type).append(" x) {\n    asm volatile(\"\");\n    return x;\n  }\n};\n\n");
        s.append("void setup() {\n  Serial.begin(9600);\n\n");
        s.append("  volatile ").append(type).append(" in = ").append(p.width == 8 ? Puzzle.bin(p.start, 8) : Puzzle.hex(p.start, 16)).append(", out;\n");
        s.append("  Cycles::start();\n  noInterrupts();\n  uint16_t a = Cycles::now();\n  out = Empty::run(in);\n");
        s.append("  uint16_t b = Cycles::now();\n  out = YourCode::run(in);\n  uint16_t c = Cycles::now();\n  interrupts();\n\n");
        s.append("  Serial.print(F(\"").append(p.varName).append(" = \"));\n  ").append(show("in", p)).append(";\n");
        s.append("  Serial.print(F(\"result = \"));\n  ").append(show("out", p)).append(";\n");
        s.append("  Serial.print(F(\"clock cycles: \"));\n  Serial.println((uint16_t)((c - b) - (b - a)));\n\n");
        s.append("  // try every possible value\n  uint32_t wrong = 0;\n");
        s.append("  for (uint32_t v = 0; v <= ").append(p.width == 8 ? "0xFF" : "0xFFFF").append("; v++) {\n");
        s.append("    if (YourCode::run(v) != Reference::run(v)) {\n      if (wrong == 0) {\n");
        s.append("        Serial.print(F(\"first wrong value: \"));\n        ").append(show("v", p)).append(";\n      }\n");
        s.append("      wrong++;\n    }\n  }\n");
        s.append("  Serial.print(F(\"wrong answers: \"));\n  Serial.println(wrong);\n}\n\nvoid loop() {\n}\n");
        return s.toString();
    }

    private static String show(String x, Puzzle p) { return p.width == 8 ? "Show::bits(" + x + ")" : "Serial.println(" + x + ", HEX)"; }

    private static void function(StringBuilder s, String name, String type, Puzzle p, String code) throws CProgram.CException {
        s.append("struct ").append(name).append(" {\n  __attribute__((noinline)) static ").append(type).append(" run(")
                .append(type).append(' ').append(p.varName).append(") {\n    asm volatile(\"\");   // keeps the compiler from skipping the call\n");
        for (String l : new CProgram(code, p.varName, p.width).functionBody(p.goal == Puzzle.Goal.WRITE, type)) {
            s.append("    ").append(l).append('\n');
        }
        s.append("  }\n};\n\n");
    }

    /** A sketch that prints what the trap's code really gives; works on any Arduino board. */
    public static String forTrap(Trap t) {
        StringBuilder s = new StringBuilder("// Fundamentals Dojo, C trap: " + t.title + "\n");
        s.append("// Try it on a Nano and on an ESP32 and compare. Serial Monitor: 9600 baud.\n//\n");
        s.append("// Arduino Nano / Uno:  ").append(t.nano).append('\n');
        s.append("// ESP32 / ESP8266:     ").append(t.esp).append("\n\n");
        if (t.sketchTop != null) s.append(t.sketchTop).append("\n\n");
        s.append("void setup() {\n  Serial.begin(9600);\n  delay(500);\n\n");
        for (String l : t.sketch.split("\n")) s.append("  ").append(l).append('\n');
        return s.append("}\n\nvoid loop() {\n}\n").toString();
    }
}
