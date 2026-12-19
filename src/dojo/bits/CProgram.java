/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs a short piece of C the way avr-gcc would: one or more statements such as
 * "PORTB |= (1 << PB3);" or "uint8_t result = (PIND >> 3) & 1;".
 *
 * Every value carries its C type, so int arithmetic, integer promotion, signed/unsigned conversion and
 * (if allowed) float behave as on the chosen {@link Board}. Based on the expression evaluator from BitBench.
 *
 * Supported: literals (decimal, octal, 0x, 0b, 'c', U/L suffixes), avr-libc bit names, casts,
 * all integer operators including ?: && || and comparisons, compound assignments, _BV(), and the
 * Arduino helpers bit(), bitRead(), bitSet(), bitClear(), bitToggle(), bitWrite(), lowByte(), highByte().
 */
public final class CProgram {

    public static final class CException extends Exception {
        private static final long serialVersionUID = 1L;
        public CException(String message) { super(message); }
    }

    /** What happened when the code ran with one particular input. */
    public static final class Outcome {
        /** Value of the last statement. */
        public long value;
        /** The same value, also right when it is a float or double. */
        public double number;
        /** Final contents of the puzzle variable, and whether the code wrote to it. */
        public long variable;
        public boolean stored;
        public final Set<String> warnings = new LinkedHashSet<String>();
    }

    /** One line of the step-by-step view: a value that C worked out on the way to the result. */
    public static final class Step {
        public final String code;
        public final long value;
        /** 8, 16 or 32: how many bits this value really has. */
        public final int bits;
        /** Bits that this operation changed (compared with its left side). */
        public final long changed;
        /** False for the plain inputs: variables and constants. */
        public final boolean operation;
        /** The type has a decimal point (float or double): {@link #number} counts, not the bits. */
        public final boolean real;
        public final double number;
        private String note;

        Step(String code, Val v, long changed, boolean operation, String note) {
            this(code, v.v, v.t.bits, v.t.real(), v.number(), changed, operation, note);
        }

        private Step(String code, long value, int bits, boolean real, double number, long changed, boolean operation, String note) {
            this.code = code;
            this.real = real;
            this.number = number;
            this.value = value;
            this.bits = bits;
            this.changed = changed;
            this.operation = operation;
            this.note = note;
        }

        public String note() { return note; }
    }

    private static final int MAX_STEPS = 60;

    private static final class Val {
        final long v;
        final CType t;
        double f;
        /** For tracing: how a variable or constant is written, and whether it already has a line. */
        String name;
        boolean constant, shown;

        Val(long v, CType t) {
            this.v = t.wrap(v);
            this.t = t;
        }

        /** A float or double. Here v only says whether the number is zero, which is all that conditions need. */
        Val(double f, CType t, boolean real) {
            this.f = t == CType.FLOAT ? (float) f : f;
            this.v = this.f != 0 ? 1 : 0;
            this.t = t;
        }

        double number() { return t.real() ? f : v; }
    }

    private static final Set<String> ASSIGN = new HashSet<String>(Arrays.asList(
            "=", "|=", "&=", "^=", "+=", "-=", "*=", "/=", "%=", "<<=", ">>="));
    private static final Set<String> FLOW = new HashSet<String>(Arrays.asList("if", "else", "for", "while", "do", "switch"));
    private static final Set<String> BIT_WRITERS = new HashSet<String>(Arrays.asList("bitSet", "bitClear", "bitToggle", "bitWrite"));

    private final String varName;
    private final CType varType;
    private final Board board;
    private final boolean decimals;
    private final List<List<String>> statements = new ArrayList<List<String>>();

    // state of one run
    private Map<String, Val> vars;
    private Outcome out;
    private List<String> toks;
    private int pos;
    private int dead;       // > 0 while parsing a branch that C would not execute
    private List<Step> steps;   // null unless tracing

    /** Bit code for an Arduino Nano: an unsigned input variable and no decimals. */
    public CProgram(String source, String varName, int varBits) throws CException {
        this(source, varName, varBits <= 8 ? CType.UINT8 : varBits <= 16 ? CType.UINT16 : CType.UINT32, Board.NANO, false);
    }

    /** @param varName the input variable, or null if the code needs none */
    public CProgram(String source, String varName, CType varType, Board board, boolean decimals) throws CException {
        this.varName = varName;
        this.varType = varType;
        this.board = board;
        this.decimals = decimals;
        List<String> current = new ArrayList<String>();
        for (String t : tokenize(source, decimals)) {
            if (t.equals(";")) {
                if (!current.isEmpty()) statements.add(current);
                current = new ArrayList<String>();
            } else {
                current.add(t);
            }
        }
        if (!current.isEmpty()) statements.add(current);
        if (statements.isEmpty()) throw new CException("Type some C code first.");
    }

    /** Runs the code and returns every intermediate value in the order C works them out. */
    public List<Step> trace(long input) throws CException {
        steps = new ArrayList<Step>();
        try {
            run(input);
            return steps;
        } finally {
            steps = null;
        }
    }

    public Outcome run(long input) throws CException {
        vars = new HashMap<String, Val>();
        if (varName != null) {
            Val start = new Val(input, varType);
            start.name = varName;
            vars.put(varName, start);
        }
        out = new Outcome();
        dead = 0;
        for (List<String> s : statements) {
            toks = s;
            pos = 0;
            Val v = statement();
            if (pos != toks.size()) throw unexpected();
            out.value = v.v;
            out.number = v.number();
        }
        if (varName != null) out.variable = vars.get(varName).v;
        return out;
    }

    // ---- statements ----

    private Val statement() throws CException {
        String first = peek();
        if (FLOW.contains(first)) throw new CException("'" + first + "' is not needed here: one or two plain statements are enough.");
        if (first.equals("return")) {
            pos++;
            return expression();
        }
        if (CType.isTypeWord(first)) {
            CType t = typeName();
            String name = peek();
            if (name == null || !isName(name)) throw new CException("Expected a variable name after the type.");
            pos++;
            if (vars.containsKey(name)) throw new CException("'" + name + "' already exists, so don't declare it again.");
            if (BitNames.get(name) != null) throw new CException("'" + name + "' is already a bit name.");
            if (!accept("=")) throw new CException("Give " + name + " a value, e.g. uint8_t " + name + " = ...;");
            return store(name, t, expression());
        }
        if (BIT_WRITERS.contains(first)) return bitWriter();
        if (isName(first) && toks.size() > 1 && ASSIGN.contains(toks.get(1))) {
            String op = toks.get(1);
            pos = 2;
            if (op.equals("=") && first.equals("result") && !vars.containsKey("result")) {
                return store("result", varType, expression());
            }
            Val old = lookup(first);
            if (!vars.containsKey(first)) throw new CException("'" + first + "' is a constant, you can't assign to it.");
            Val rhs = expression();
            if (!op.equals("=")) rhs = binary(op.substring(0, op.length() - 1), old, rhs, 0);
            return store(first, old.t, rhs);
        }
        return expression();
    }

    private Val store(String name, CType t, Val v) {
        Val stored = convert(v, t);
        traceStore(name, stored, v);
        vars.put(name, stored);
        if (name.equals(varName)) out.stored = true;
        return stored;
    }

    /** bitSet(PORTB, 3) and friends: Arduino macros that change their first argument. */
    private Val bitWriter() throws CException {
        String fn = toks.get(pos++);
        expect("(");
        String name = peek();
        if (name == null || !vars.containsKey(name)) throw new CException(fn + "() needs a register first, e.g. " + fn + "(" + varName + ", 3)");
        pos++;
        expect(",");
        int from = pos;
        Val bit = expression();
        Val mask = shift(new Val(1, CType.UINT32), bit, true, -1);
        if (steps != null) {
            mask.name = "1UL << " + text(from, pos);
            show(mask, "the mask with only that bit set");
        }
        boolean set = fn.equals("bitSet");
        if (fn.equals("bitWrite")) {
            expect(",");
            set = expression().v != 0;
        }
        expect(")");
        Val old = vars.get(name);
        long v = old.v;
        v = fn.equals("bitToggle") ? v ^ mask.v : set ? v | mask.v : v & ~mask.v;
        show(old, null);
        Val r = traced(new Val(v, old.t), 0, fn.equals("bitToggle") ? "flips the bit"
                : set ? "sets the bit" : "clears the bit", v ^ old.v);
        return store(name, old.t, r);
    }

    // ---- expressions, lowest precedence first (same order as C) ----

    private Val expression() throws CException {
        int from = pos;
        Val c = logicalOr();
        if (!accept("?")) return c;
        boolean yes = c.v != 0;
        Val a = branch(!yes);
        expect(":");
        Val b = branch(yes);
        return traced(convert(yes ? a : b, CType.common(a.t, b.t, board)), from,
                yes ? "the condition is true: takes the value before the :" : "the condition is false: takes the value after the :", 0);
    }

    private Val branch(boolean skipped) throws CException {
        if (skipped) dead++;
        try {
            return expression();
        } finally {
            if (skipped) dead--;
        }
    }

    private Val logicalOr() throws CException {
        int from = pos;
        Val v = logicalAnd();
        while (accept("||")) {
            boolean known = v.v != 0;
            if (known) dead++;
            Val r = logicalAnd();
            if (known) dead--;
            v = traced(bool(known || r.v != 0), from, "logical OR: 1 if either side is not zero", 0);
        }
        return v;
    }

    private Val logicalAnd() throws CException {
        int from = pos;
        Val v = bitOr();
        while (accept("&&")) {
            boolean known = v.v == 0;
            if (known) dead++;
            Val r = bitOr();
            if (known) dead--;
            v = traced(bool(!known && r.v != 0), from, "logical AND: 1 if both sides are not zero", 0);
        }
        return v;
    }

    private Val bitOr() throws CException {
        int from = pos;
        Val v = bitXor();
        while (accept("|")) v = binary("|", v, bitXor(), from);
        return v;
    }

    private Val bitXor() throws CException {
        int from = pos;
        Val v = bitAnd();
        while (accept("^")) v = binary("^", v, bitAnd(), from);
        return v;
    }

    private Val bitAnd() throws CException {
        int start = pos;
        Val v = equality();
        while (accept("&")) {
            int from = pos;
            Val r = equality();
            if (hasBareComparison(from, pos)) {
                out.warnings.add("C does == and != before &. Put the & part in parentheses: (reg & mask) != 0");
            }
            v = binary("&", v, r, start);
        }
        return v;
    }

    private boolean hasBareComparison(int from, int to) {
        int depth = 0;
        for (int i = from; i < to; i++) {
            String t = toks.get(i);
            if (t.equals("(")) depth++;
            else if (t.equals(")")) depth--;
            else if (depth == 0 && (t.equals("==") || t.equals("!="))) return true;
        }
        return false;
    }

    private Val equality() throws CException {
        int from = pos;
        Val v = relational();
        while (true) {
            if (accept("==")) v = binary("==", v, relational(), from);
            else if (accept("!=")) v = binary("!=", v, relational(), from);
            else return v;
        }
    }

    private Val relational() throws CException {
        int from = pos;
        Val v = shiftExpr();
        while (true) {
            String op = peek();
            if ("<".equals(op) || ">".equals(op) || "<=".equals(op) || ">=".equals(op)) {
                pos++;
                v = binary(op, v, shiftExpr(), from);
            } else {
                return v;
            }
        }
    }

    private Val shiftExpr() throws CException {
        int from = pos;
        Val v = additive();
        while (true) {
            if (accept("<<")) v = shift(v, additive(), true, from);
            else if (accept(">>")) v = shift(v, additive(), false, from);
            else return v;
        }
    }

    private Val additive() throws CException {
        int from = pos;
        Val v = multiplicative();
        while (true) {
            if (accept("+")) v = binary("+", v, multiplicative(), from);
            else if (accept("-")) v = binary("-", v, multiplicative(), from);
            else return v;
        }
    }

    private Val multiplicative() throws CException {
        int from = pos;
        Val v = unary();
        while (true) {
            if (accept("*")) v = binary("*", v, unary(), from);
            else if (accept("/")) v = binary("/", v, unary(), from);
            else if (accept("%")) v = binary("%", v, unary(), from);
            else return v;
        }
    }

    private Val unary() throws CException {
        int from = pos;
        if (accept("!")) {
            Val v = unary();
            show(v, null);
            return traced(bool(v.v == 0), from, "logical NOT: 0 becomes 1, everything else becomes 0", 0);
        }
        if (accept("~")) {
            Val v = unary();
            whole(v, "~");
            show(v, null);
            return traced(new Val(~v.v, v.t.promoted(board)), from, "NOT: flips every bit", 0);
        }
        if (accept("-")) {
            Val v = unary();
            Val r = v.t.real() ? new Val(-v.f, v.t, true) : new Val(-v.v, v.t.promoted(board));
            if (v.constant) {
                r.constant = true;
                if (steps != null) r.name = text(from, pos);
                return r;
            }
            show(v, null);
            return traced(r, from, v.t.real() ? "negative" : "negative: flip every bit, then add 1", 0);
        }
        if (accept("+")) { Val v = unary(); return v.t.real() ? v : new Val(v.v, v.t.promoted(board)); }
        if ("(".equals(peek()) && pos + 1 < toks.size() && CType.isTypeWord(toks.get(pos + 1))) {
            pos++;
            CType t = typeName();
            expect(")");
            Val v = unary();
            if (!v.constant) show(v, null);
            return traced(convert(v, t), from, castNote(v, t), 0);
        }
        return primary();
    }

    private Val primary() throws CException {
        String t = peek();
        if (t == null) throw new CException("The code ends too early: something is missing at the end.");
        if (accept("(")) {
            Val v = expression();
            expect(")");
            return v;
        }
        char c = t.charAt(0);
        if (Character.isDigit(c)) {
            pos++;
            return constant(number(t), t);
        }
        if (c == '\'') {
            pos++;
            return constant(new Val(charLiteral(t), CType.INT8), t);
        }
        int from = pos;
        if (CType.isTypeWord(t)) {          // uint8_t(x), allowed by the Arduino (C++) compiler
            CType type = typeName();
            expect("(");
            Val v = expression();
            expect(")");
            if (!v.constant) show(v, null);
            return traced(convert(v, type), from, castNote(v, type), 0);
        }
        if (isName(t)) {
            pos++;
            return "(".equals(peek()) ? call(t) : lookup(t);
        }
        throw unexpected();
    }

    private Val call(String fn) throws CException {
        int from = pos - 1;
        expect("(");
        if (fn.equals("_BV") || fn.equals("bit")) {
            Val n = expression();
            expect(")");
            return shift(new Val(1, fn.equals("bit") ? CType.UINT32 : board.intType()), n, true, from);
        }
        if (fn.equals("bitRead")) {
            Val v = expression();
            expect(",");
            Val n = expression();
            expect(")");
            show(v, null);
            return traced(bool((shift(v, n, false, -1).v & 1) != 0), from, "reads one bit: 0 or 1", 0);
        }
        if (fn.equals("lowByte") || fn.equals("highByte")) {
            Val v = expression();
            expect(")");
            whole(v, fn + "()");
            show(v, null);
            return traced(new Val(fn.equals("lowByte") ? v.v : v.v >> 8, CType.UINT8), from, "one byte of the value", 0);
        }
        if (fn.startsWith("digital")) throw new CException(fn + "() works on a real board, but here the goal is to use the register " + varName + " directly.");
        if (BIT_WRITERS.contains(fn)) throw new CException("Use " + fn + "(...) as a statement of its own.");
        throw new CException("The function " + fn + "() is not available here.");
    }

    private Val lookup(String name) throws CException {
        Val v = vars.get(name);
        if (v != null) return v;
        Integer bit = BitNames.get(name);
        if (bit != null) return constant(new Val(bit, board.intType()), name);
        if (name.equalsIgnoreCase(varName)) throw new CException("C is case-sensitive: write " + varName + ", not " + name + ".");
        if (BitNames.get(name.toUpperCase(java.util.Locale.ROOT)) != null) {
            throw new CException("C is case-sensitive: write " + name.toUpperCase(java.util.Locale.ROOT) + ", not " + name + ".");
        }
        throw new CException("Unknown name '" + name + "'." + (varName == null ? "" : " This level works with " + varName + "."));
    }

    // ---- operators ----

    private static String shiftNote(long v, long n, CType t) {
        long mask = (1L << t.bits) - 1, moved = (v & mask) << n;
        if (moved >> n != (v & mask) || (moved & ~mask) != 0) return "; bits that fall off are lost";
        return !t.unsigned && v >= 0 && t.wrap(moved) < 0 ? "; the top bit is the minus sign" : "";
    }

    /** @param from first token of the whole operation, for the trace; -1 = don't trace */
    private Val shift(Val a, Val n, boolean left, int from) throws CException {
        whole(a, left ? "<<" : ">>");
        whole(n, left ? "<<" : ">>");
        CType t = a.t.promoted(board);
        if (n.v < 0 || n.v >= t.bits) {
            if (dead > 0) return new Val(0, t);
            if (n.v < 0) throw new CException("You can't shift by a negative number (" + n.v + ").");
            throw new CException("Shifting by " + n.v + " is too far: " + (t.bits == 16
                    ? "an int has only 16 bits on this chip (0..15). For more, start with 1UL."
                    : "this value has only 32 bits (0..31)."));
        }
        Val r = new Val(left ? a.v << n.v : a.v >> n.v, t);
        if (steps == null || from < 0) return r;
        if (!a.constant && a.name != null) show(a, null);
        return traced(r, from, (n.v == 0 ? "shift by 0: nothing moves" : "moves every bit " + n.v + (n.v == 1 ? " place" : " places") + (left ? " left" : " right"))
                + (left ? shiftNote(a.v, n.v, t) : ""), 0);
    }

    private Val binary(String op, Val a, Val b, int from) throws CException {
        if (op.equals("<<")) return shift(a, b, true, from);
        if (op.equals(">>")) return shift(a, b, false, from);
        boolean bitwise = op.equals("|") || op.equals("&") || op.equals("^");
        if (steps != null) {
            if (bitwise || !a.constant) show(a, null);
            if (bitwise || !b.constant) show(b, null);
        }
        CType t = CType.common(a.t, b.t, board);
        if (t.real()) return realBinary(op, a, b, t, from);
        long x = t.wrap(a.v), y = t.wrap(b.v), r;
        String compares = x != a.v ? "compares as unsigned: " + a.v + " has become " + x : y != b.v ? "compares as unsigned: " + b.v + " has become " + y
                : "compares: 1 means true, 0 means false";
        switch (op) {
            case "|": r = x | y; break;
            case "&": r = x & y; break;
            case "^": r = x ^ y; break;
            case "+": r = x + y; break;
            case "-": r = x - y; break;
            case "*": r = x * y; break;
            case "/": case "%":
                if (y == 0) {
                    if (dead > 0) return new Val(0, t);
                    throw new CException("Division by zero.");
                }
                r = op.equals("/") ? x / y : x % y;
                break;
            case "==": return traced(bool(x == y), from, compares, 0);
            case "!=": return traced(bool(x != y), from, compares, 0);
            case "<": return traced(bool(x < y), from, compares, 0);
            case ">": return traced(bool(x > y), from, compares, 0);
            case "<=": return traced(bool(x <= y), from, compares, 0);
            case ">=": return traced(bool(x >= y), from, compares, 0);
            default: throw new CException("Operator " + op + " is not supported.");
        }
        if (!t.unsigned && dead == 0 && t.wrap(r) != r) {
            out.warnings.add(x + " " + op + " " + y + " overflows a " + t.bits + "-bit " + (t.bits == board.intBits ? "int" : "long") + " on this chip.");
        }
        Val result = new Val(r, t);
        if (steps == null) return result;
        return traced(result, from, op.equals("|") ? "OR: 1 if either side is 1"
                : op.equals("&") ? "AND: 1 only if both sides are 1"
                : op.equals("^") ? "XOR: a 1 on the right flips the bit"
                : op.equals("%") ? "remainder of the division"
                : t.wrap(r) != r ? "too big for " + t.bits + " bits: " + r + " wraps around"
                : op.equals("/") && x % y != 0 ? "both are whole numbers: the remainder is dropped" : "ordinary arithmetic", bitwise ? result.v ^ x : 0);
    }

    private Val realBinary(String op, Val a, Val b, CType t, int from) throws CException {
        whole(a, b, op);
        if (!a.constant) show(a, null);
        if (!b.constant) show(b, null);
        double x = convert(a, t).f, y = convert(b, t).f;
        String compares = "compares: 1 means true, 0 means false";
        switch (op) {
            case "+": return traced(new Val(x + y, t, true), from, "decimal arithmetic", 0);
            case "-": return traced(new Val(x - y, t, true), from, "decimal arithmetic", 0);
            case "*": return traced(new Val(x * y, t, true), from, "decimal arithmetic", 0);
            case "/": return traced(new Val(x / y, t, true), from, "decimal division", 0);
            case "==": return traced(bool(x == y), from, compares, 0);
            case "!=": return traced(bool(x != y), from, compares, 0);
            case "<": return traced(bool(x < y), from, compares, 0);
            case ">": return traced(bool(x > y), from, compares, 0);
            case "<=": return traced(bool(x <= y), from, compares, 0);
            case ">=": return traced(bool(x >= y), from, compares, 0);
            default: throw new CException("Operator " + op + " is not supported.");
        }
    }

    private void whole(Val a, Val b, String op) throws CException {
        if ("|&^%".contains(op)) whole(a.t.real() ? a : b, op);
    }

    private static void whole(Val v, String op) throws CException {
        if (v.t.real()) throw new CException(op + " only works on whole numbers, not on a float.");
    }

    private Val bool(boolean b) { return new Val(b ? 1 : 0, board.intType()); }

    /** The value after it is stored in, or cast to, another type. */
    private static Val convert(Val v, CType t) {
        if (t.real()) return new Val(v.number(), t, true);
        return new Val(t == CType.BOOL || !v.t.real() ? v.v : (long) v.f, t);      // float to int: the decimals are cut off
    }

    private static String castNote(Val v, CType t) {
        if (t.real()) return "now a number with decimals";
        return t == CType.BOOL ? "as a bool: 1 if it is not zero" : v.t.real() ? "cuts off the decimals" : "cast: keeps " + t.bits + " bits";
    }

    // ---- trace ----

    private static Val constant(Val v, String name) {
        v.constant = true;
        v.name = name;
        return v;
    }

    /** Adds a line for a variable or constant the first time it is used. */
    private void show(Val v, String note) {
        if (steps == null || dead > 0 || v.shown || v.name == null || steps.size() >= MAX_STEPS) return;
        v.shown = true;
        steps.add(new Step(v.name, v, 0, false, note));
    }

    /** Adds a line for the result of an operation whose code starts at token {@code from}. */
    private Val traced(Val v, int from, String note, long changed) {
        if (steps == null || dead > 0 || steps.size() >= MAX_STEPS) return v;
        v.shown = true;
        steps.add(new Step(text(from, pos), v, changed, true, note));
        return v;
    }

    private void traceStore(String name, Val stored, Val v) {
        stored.name = name;
        if (steps == null || dead > 0 || steps.isEmpty() && v.name == null) return;
        stored.shown = true;
        Val old = vars.get(name);
        long changed = old == null ? 0 : old.v ^ stored.v;
        boolean same = v.number() == stored.number();
        if (v.shown && v.name == null && same && v.t.real() == stored.t.real()) {
            Step last = steps.get(steps.size() - 1);
            last.note = (last.note == null ? "" : last.note + ".  ") + "Stored in " + name;
        } else if (steps.size() < MAX_STEPS) {
            steps.add(new Step(name + " =", stored, stored.t.real() ? 0 : changed, true,
                    same ? "stored in " + name : v.t.real() || stored.t.real() ? "stored in " + name + ", rounded or cut off to fit"
                    : stored.t.bits < v.t.bits ? "stored in " + name + ": only the low " + stored.t.bits + " bits fit"
                    : "stored in " + name + ": the same bits, read as " + (stored.t.unsigned ? "unsigned" : "signed")));
        }
    }

    /** The source code of some tokens, with tidy spacing. */
    private String text(int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            String t = toks.get(i), prev = i > from ? toks.get(i - 1) : null;
            boolean glued = prev == null || prev.equals("(") || prev.equals("~") || prev.equals("!") || t.equals(")") || t.equals(",")
                    || t.equals("(") && isName(prev)
                    || prev.equals("-") && (i - 2 < from || !(isWord(toks.get(i - 2).charAt(0)) || toks.get(i - 2).equals(")")));
            if (!glued) sb.append(' ');
            sb.append(t);
        }
        return sb.toString();
    }

    // ---- literals ----

    private Val number(String tok) throws CException {
        if (tok.matches("(?![0-9]+[uUlL]*$)(?!0[xXbB])[0-9.]+([eE][+-]?[0-9]+)?[fF]?")) {
            boolean f = tok.endsWith("f") || tok.endsWith("F");
            try {
                return new Val(Double.parseDouble(f ? tok.substring(0, tok.length() - 1) : tok), f ? CType.FLOAT : board.doubleType(), true);
            } catch (NumberFormatException e) {
                throw new CException("'" + tok + "' is not a valid number.");
            }
        }
        if (tok.indexOf('_') >= 0) throw new CException("C does not allow _ inside numbers: write " + tok.replace("_", "") + ".");
        int end = tok.length();
        boolean hex = tok.startsWith("0x") || tok.startsWith("0X");
        while (end > 0 && "uUlL".indexOf(tok.charAt(end - 1)) >= 0) end--;
        String suffix = tok.substring(end).toUpperCase(java.util.Locale.ROOT);
        String s = tok.substring(0, end);
        boolean bin = s.startsWith("0b") || s.startsWith("0B");
        boolean octal = !hex && !bin && s.length() > 1 && s.startsWith("0");
        long v;
        try {
            v = hex ? Long.parseLong(s.substring(2), 16) : bin ? Long.parseLong(s.substring(2), 2) : Long.parseLong(s, octal ? 8 : 10);
        } catch (NumberFormatException e) {
            if (octal) throw new CException("'" + tok + "' starts with 0, so C reads it as octal (digits 0..7 only).");
            throw new CException("'" + tok + "' is not a valid number.");
        }
        if (v > 0xFFFFFFFFL) throw new CException("'" + tok + "' does not fit in 32 bits.");
        boolean u = suffix.indexOf('U') >= 0, l = suffix.indexOf('L') >= 0, decimal = !hex && !bin && !octal;
        CType[] order = board == Board.NANO ? new CType[] { CType.INT16, CType.UINT16, CType.INT32, CType.UINT32 }
                : new CType[] { CType.INT32, CType.UINT32 };
        for (CType t : order) {
            if (u && !t.unsigned || l && t.bits < 32) continue;
            if (decimal && !u && t == board.unsignedType()) continue;      // plain decimals go int, then long
            if (t.wrap(v) == v) return new Val(v, t);
        }
        return new Val(v, CType.UINT32);
    }

    private static long charLiteral(String t) throws CException {
        String body = t.substring(1, t.length() - 1);
        if (body.length() == 1) return body.charAt(0);
        int i = body.length() == 2 && body.charAt(0) == '\\' ? "nrt0\\'".indexOf(body.charAt(1)) : -1;
        if (i < 0) throw new CException("Bad character literal " + t);
        return "\n\r\t\0\\'".charAt(i);
    }

    // ---- tokens ----

    private static final String[] OPS = { "<<=", ">>=", "<<", ">>", "<=", ">=", "==", "!=", "&&", "||", "++", "--",
        "|=", "&=", "^=", "+=", "-=", "*=", "/=", "%=" };

    private static List<String> tokenize(String src, boolean decimals) throws CException {
        List<String> l = new ArrayList<String>();
        int i = 0, n = src.length();
        outer:
        while (i < n) {
            char c = src.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (src.startsWith("//", i)) {
                int e = src.indexOf('\n', i);
                i = e < 0 ? n : e;
                continue;
            }
            if (src.startsWith("/*", i)) {
                int e = src.indexOf("*/", i + 2);
                if (e < 0) throw new CException("The comment /* is never closed.");
                i = e + 2;
                continue;
            }
            boolean dot = decimals && c == '.' && i + 1 < n && Character.isDigit(src.charAt(i + 1));
            if (isWord(c) || dot) {
                int j = i;
                while (j < n && (isWord(src.charAt(j)) || decimals && (dot || Character.isDigit(c)) && (src.charAt(j) == '.'
                        || "+-".indexOf(src.charAt(j)) >= 0 && src.substring(i, j).matches("[0-9.]+[eE]")))) j++;
                if (Character.isDigit(c) && j < n && src.charAt(j) == '.') throw new CException("Only whole numbers work in bit code.");
                l.add(src.substring(i, j));
                i = j;
                continue;
            }
            if (c == '\'') {
                int e = src.indexOf('\'', i + (i + 1 < n && src.charAt(i + 1) == '\\' ? 3 : 2));
                if (e < 0) throw new CException("The character literal is never closed.");
                l.add(src.substring(i, e + 1));
                i = e + 1;
                continue;
            }
            for (String op : OPS) {
                if (src.startsWith(op, i)) {
                    if (op.equals("++") || op.equals("--")) throw new CException("'" + op + "' is not supported here. Use += 1 or -= 1.");
                    l.add(op);
                    i += op.length();
                    continue outer;
                }
            }
            if ("+-*/%&|^~!<>()?:,=;".indexOf(c) < 0) throw new CException("Unexpected character '" + c + "'.");
            l.add(String.valueOf(c));
            i++;
        }
        return l;
    }

    private static boolean isWord(char c) { return c < 128 && (Character.isLetterOrDigit(c) || c == '_'); }

    private static boolean isName(String t) { return isWord(t.charAt(0)) && !Character.isDigit(t.charAt(0)) && !CType.isTypeWord(t); }

    private String peek() { return pos < toks.size() ? toks.get(pos) : null; }

    private boolean accept(String t) {
        if (!t.equals(peek())) return false;
        pos++;
        return true;
    }

    private void expect(String t) throws CException {
        if (accept(t)) return;
        if (t.equals(")") && peek() == null) throw new CException("A closing ) is missing.");
        throw new CException("Expected '" + t + "'" + (peek() == null ? " at the end." : " before '" + peek() + "'."));
    }

    private CException unexpected() {
        String t = peek();
        if (t.equals(")")) return new CException("There is one ) too many, or a ( is missing.");
        if (t.equals("=")) return new CException("A single = stores a value. To compare, write ==.");
        if (ASSIGN.contains(t)) return new CException("'" + t + "' must come right after the register name, e.g. " + varName + " " + t + " ...");
        return new CException("Unexpected '" + t + "'.");
    }

    private CType typeName() throws CException {
        StringBuilder sb = new StringBuilder();
        while (peek() != null && CType.isTypeWord(peek())) sb.append(toks.get(pos++)).append(' ');
        CType t = CType.named(sb.toString(), board);
        if (t == null) throw new CException("'" + sb.toString().trim() + "' is not a type this dojo knows.");
        return t;
    }

    /**
     * The code as the body of a C function that returns the result.
     *
     * @param returnVariable true: return the input variable; false: return the value of the last statement
     * @param resultType     type for a "result" that the player did not declare
     */
    public List<String> functionBody(boolean returnVariable, String resultType) {
        List<String> out = new ArrayList<String>();
        boolean declared = false;
        for (int i = 0; i < statements.size(); i++) {
            toks = statements.get(i);
            String code = text(0, toks.size()), first = toks.get(0);
            boolean type = CType.isTypeWord(first), ret = first.equals("return");
            int eq = 0;
            while (eq < toks.size() && !ASSIGN.contains(toks.get(eq))) eq++;
            boolean stores = eq < toks.size();
            String target = stores ? toks.get(eq - 1) : null;
            if (type && "result".equals(target)) declared = true;
            if (stores && !type && target.equals("result") && !declared) {
                code = resultType + " " + code;
                declared = true;
            }
            boolean last = i == statements.size() - 1;
            if (!last || returnVariable || stores || ret) out.add(code + ";");
            else out.add(BIT_WRITERS.contains(first) ? code + ";" : "return " + code + ";");
            if (!last || ret) continue;
            if (returnVariable) out.add("return " + varName + ";");
            else if (stores) out.add("return " + target + ";");
            else if (BIT_WRITERS.contains(first)) out.add("return " + toks.get(2) + ";");
        }
        return out;
    }

    /**
     * "Code golf" length: operands and operators. Parentheses, semicolons and the part that only names
     * the result ("uint8_t result =", "return") are free, so every writing style is judged equally.
     */
    public int tokens() {
        int n = 0;
        for (List<String> s : statements) {
            int i = 0;
            while (i < s.size() && (CType.isTypeWord(s.get(i)) || s.get(i).equals("return"))) i++;
            boolean named = i + 1 < s.size() && s.get(i + 1).equals("=") && (statements.size() == 1 || s.get(i).equals("result"));
            if (named) i += 2;
            for (; i < s.size(); i++) {
                String t = s.get(i);
                if (!t.equals("(") && !t.equals(")") && !t.equals(",")) n++;
            }
        }
        return n;
    }
}
