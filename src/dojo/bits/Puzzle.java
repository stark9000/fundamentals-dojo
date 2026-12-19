/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.function.IntUnaryOperator;

/** One bit-twiddling challenge: a register, a story and a reference function that defines the right answer. */
public class Puzzle {
    /** What the code is supposed to do with the variable. */
    public enum Goal {
        /** Change a hardware register: the code must assign to it. */
        WRITE,
        /** Work something out from a hardware register without writing to it. */
        READ,
        /** Work something out from an ordinary variable; storing it back is fine. */
        VALUE
    }

    public final Goal goal;
    public final String title, story, varName, solution, hint;
    public final int width, start, points;
    private final IntUnaryOperator reference;

    public Puzzle(Goal goal, String title, String story, String varName, int width, int start,
                  IntUnaryOperator reference, String solution, String hint, int points) {
        this.goal = goal;
        this.title = title;
        this.story = story;
        this.varName = varName;
        this.width = width;
        this.reference = reference;
        this.solution = solution;
        this.hint = hint;
        this.points = points;
        this.start = start & maskOf(width);
    }

    private static int maskOf(int width) { return width >= 32 ? -1 : (1 << width) - 1; }

    public int mask(int v) { return v & maskOf(width); }

    public int maxValue() { return maskOf(width); }

    /** The right answer when the variable starts as {@code input}. */
    public int target(int input) { return mask(reference.applyAsInt(mask(input))); }

    /** One line telling the player what kind of code is expected. */
    public String howTo() {
        switch (goal) {
            case WRITE: return varName + " is " + (width == 8 ? "an " : "a ") + width + "-bit register. Write a statement that changes it, e.g. " + varName + " = ...;";
            case READ:  return varName + " is " + (width == 8 ? "an " : "a ") + width + "-bit register. Only read it: write  result = ...;  or just the expression.";
            default:    return varName + " is a uint" + width + "_t variable. Write  result = ...;  or just the expression.";
        }
    }

    public static String bin(int v, int width) {
        StringBuilder sb = new StringBuilder("0b");
        for (int i = width - 1; i >= 0; i--) sb.append(((v >> i) & 1) != 0 ? '1' : '0');
        return sb.toString();
    }

    public static String hex(int v, int width) {
        return String.format("0x%0" + ((width + 3) / 4) + "X", v & maskOf(width));
    }

    /** Short form for messages: binary for bytes, hex for anything wider. */
    public String show(int v) { return width <= 8 ? bin(v, width) : hex(v, width); }
}
