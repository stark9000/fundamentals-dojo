/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.Collections;
import java.util.List;

/** Runs a player's C code and tests it against every possible register value. */
public class PuzzleChecker {
    public enum Status {
        /** The code runs (evaluate) or is right for every value (check). */
        OK,
        /** The code does not compile or is the wrong kind of statement: a typo, not a wrong answer. */
        NOT_VALID,
        /** The code runs but gives a wrong result. */
        WRONG
    }

    public static class Result {
        public final Status status;
        public final int value;
        /** The register value that was used; for WRONG, the one that exposes the mistake. */
        public final int input;
        public final String message;

        Result(Status status, int value, int input, String message) {
            this.status = status;
            this.value = value;
            this.input = input;
            this.message = message;
        }
    }

    private static CProgram compile(Puzzle p, String code) throws CProgram.CException {
        return new CProgram(code, p.varName, p.width);
    }

    /** Runs the code for one specific register value (used for the live preview). */
    public Result evaluate(Puzzle p, String code, int input) {
        try {
            return run(p, compile(p, code), input);
        } catch (CProgram.CException e) {
            return new Result(Status.NOT_VALID, 0, input, e.getMessage());
        }
    }

    private static Result run(Puzzle p, CProgram prog, int input) throws CProgram.CException {
        CProgram.Outcome o = prog.run(input & 0xFFFFFFFFL);
        int value = p.mask((int) (p.goal == Puzzle.Goal.WRITE ? o.variable : o.value));
        if (p.goal == Puzzle.Goal.WRITE && !o.stored) {
            return new Result(Status.NOT_VALID, p.mask((int) o.value), input,
                    "This calculates a value but never stores it, so " + p.varName + " would not change. Use " + p.varName + " = ... or an operator like |=");
        }
        if (p.goal == Puzzle.Goal.READ && o.stored) {
            return new Result(Status.NOT_VALID, value, input, p.varName.startsWith("PIN")
                    ? "Don't write to " + p.varName + ": on this chip, writing 1s to a PIN register toggles the output pins! Use result = ..."
                    : "This overwrites " + p.varName + " and would change how the hardware works. Only read it: use result = ...");
        }
        return new Result(Status.OK, value, input, o.warnings.isEmpty() ? null : o.warnings.iterator().next());
    }

    /** Full test: the start value first, then 0, all ones and every other value the register can hold. */
    public Result check(Puzzle p, String code) {
        int in = p.start;
        try {
            CProgram prog = compile(p, code);
            Result first = run(p, prog, in);
            if (first.status != Status.OK) return first;
            int[] early = { p.start, 0, p.maxValue() };
            for (int i = -early.length; i <= p.maxValue(); i++) {
                in = i < 0 ? early[i + early.length] : i;
                Result r = run(p, prog, in);
                if (r.status != Status.OK) return r;
                int want = p.target(in);
                if (r.value != want) {
                    String tail = "needed " + p.show(want) + ", got " + p.show(r.value) + ".";
                    String msg = in == p.start
                            ? "Not yet. With " + p.varName + " = " + p.show(in) + ": " + tail
                            : "Right for the first value, but it breaks when " + p.varName + " = " + p.show(in) + ": " + tail
                                    + " The bits above now show this case. Real firmware must work for every value!";
                    if (r.message != null) msg += " Note: " + r.message;
                    return new Result(Status.WRONG, r.value, in, msg);
                }
            }
            return new Result(Status.OK, first.value, p.start, null);
        } catch (CProgram.CException e) {
            return in == p.start ? new Result(Status.NOT_VALID, 0, in, e.getMessage())
                    : new Result(Status.WRONG, 0, in, "It fails when " + p.varName + " = " + p.show(in) + ": " + e.getMessage());
        }
    }

    /** Every intermediate value for one register value; empty while the code does not compile. */
    public List<CProgram.Step> trace(Puzzle p, String code, int input) {
        try {
            return compile(p, code).trace(input & 0xFFFFFFFFL);
        } catch (CProgram.CException e) {
            return Collections.emptyList();
        }
    }

    /** "Code golf" length, see {@link CProgram#tokens()}. */
    public int tokens(Puzzle p, String code) {
        try {
            return compile(p, code).tokens();
        } catch (CProgram.CException e) {
            return 0;
        }
    }
}
