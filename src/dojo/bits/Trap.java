/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.function.LongToDoubleFunction;

/** One C trap: code that looks right, a question about it, the explanation, and a repair job. */
public class Trap {
    public final String id, title, story, code, question;
    /** The answers on the two kinds of board, as shown to the player. */
    public final String nano, esp;
    public String why, lesson = "c-traps";
    /** Answer buttons; null = the player types a number. */
    public String[] choices;

    /** Repair by editing code (fixStart) ... */
    public String fixTask, fixStart, fixSolution, fixPrelude = "", var;
    public long[] inputs = { 0 };
    /** "int", "uint8_t" ... : type of the variable {@link #var}. */
    public String varType = "int";
    public LongToDoubleFunction expected;
    /** The result is a condition: any non-zero value counts as true. */
    public boolean condition;
    /** ... or by choosing the right line (fixOptions); the first one is right, the app shuffles them. */
    public String[] fixOptions;
    public String fixWhy;

    /** Code for the step-by-step view, run with the first input. */
    public String trace;
    /** Statements that show the trap on a real board. */
    public String sketch, sketchTop;

    Trap(String id, String title, String story, String code, String question, String nano, String esp) {
        this.id = id;
        this.title = title;
        this.story = story;
        this.code = code;
        this.question = question;
        this.nano = nano;
        this.esp = esp;
    }

    public String answer(Board b) { return b == Board.NANO ? nano : esp; }

    /** True if the typed or chosen answer is right for that board. */
    public boolean matches(String given, Board b) {
        String want = answer(b), g = given.trim();
        if (choices != null) return g.equals(want);
        try {
            return Math.abs(Double.parseDouble(g.replace(",", "")) - Double.parseDouble(want)) < 0.005;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private CProgram program(String source, Board b) throws CProgram.CException {
        return new CProgram(fixPrelude + source, var, var == null ? null : CType.named(varType, b), b, true);
    }

    /** The steps of the original code on a board. */
    public java.util.List<CProgram.Step> steps(String source, Board b) {
        try {
            return program(source, b).trace(inputs[0]);
        } catch (CProgram.CException e) {
            return java.util.Collections.emptyList();
        }
    }

    /** Checks a repair on both boards with all inputs. @return null if it is right, else what is wrong */
    public String checkFix(String source) {
        for (Board b : Board.values()) {
            CProgram p;
            try {
                p = program(source, b);
            } catch (CProgram.CException e) {
                return e.getMessage();
            }
            for (long in : inputs) {
                String where = (b == Board.NANO ? "On the Nano" : "On the ESP32") + (var == null ? "" : ", with " + var + " = " + in);
                try {
                    double got = p.run(in).number, want = expected.applyAsDouble(in);
                    if (condition ? (got != 0) != (want != 0) : Math.abs(got - want) > 0.005) {
                        return where + ": needed " + show(want) + ", got " + show(got) + ".";
                    }
                } catch (CProgram.CException e) {
                    return where + ": " + e.getMessage();
                }
            }
        }
        return null;
    }

    private String show(double v) {
        if (condition) return v != 0 ? "true" : "false";
        return v == Math.rint(v) ? String.format("%.0f", v) : String.valueOf((float) v);
    }
}
