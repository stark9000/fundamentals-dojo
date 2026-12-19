/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import dojo.bits.Puzzle.Goal;
import java.util.Random;
import java.util.function.IntUnaryOperator;

/**
 * Creates the puzzles, with new random numbers every time. Everything matches the real ATmega328P on an
 * Arduino Uno/Nano: only pins that exist on the headers, and only real register fields.
 */
public class PuzzleLibrary {
    private final Random rnd = new Random();

    /** A multi-bit setting inside a hardware register. */
    private static class RegField {
        final String reg, names, what;
        final int low, width, implemented;
        /** Meaning of each value, null where the value is reserved or not worth asking for. */
        final String[] meanings;

        RegField(String reg, String names, int low, int width, int implemented, String what, String... meanings) {
            this.reg = reg;
            this.names = names;
            this.low = low;
            this.width = width;
            this.implemented = implemented;
            this.what = what;
            this.meanings = meanings;
        }

        int mask() { return (1 << width) - 1; }
        String bits() { return "bits " + (low + width - 1) + ".." + low; }
    }

    private static final RegField[] WRITE_FIELDS = {
        new RegField("TCCR1B", "CS12:CS10", 0, 3, 0xDF, "the Timer1 clock", null, "no prescaler", "clk/8", "clk/64", "clk/256", "clk/1024", null, null),
        new RegField("TCCR0B", "CS02:CS00", 0, 3, 0x0F, "the Timer0 clock", null, "no prescaler", "clk/8", "clk/64", "clk/256", "clk/1024", null, null),
        new RegField("TCCR2B", "CS22:CS20", 0, 3, 0x0F, "the Timer2 clock", null, "no prescaler", "clk/8", "clk/32", "clk/64", "clk/128", "clk/256", "clk/1024"),
        new RegField("ADMUX", "REFS1:REFS0", 6, 2, 0xEF, "the ADC reference", "the AREF pin", "AVcc", null, "the internal 1.1 V"),
        new RegField("EICRA", "ISC11:ISC10", 2, 2, 0x0F, "the INT1 trigger", "low level", "any change", "falling edge", "rising edge"),
        new RegField("UCSR0C", "UPM01:UPM00", 4, 2, 0xFF, "the UART parity", "none", null, "even", "odd"),
        new RegField("SMCR", "SM2:SM0", 1, 3, 0x0F, "the sleep mode", "idle", "ADC noise reduction", "power-down", "power-save", null, null, "standby", null)
    };

    private static final RegField[] READ_FIELDS = {
        new RegField("ADMUX", "REFS1:REFS0", 6, 2, 0xEF, "which voltage reference the ADC uses"),
        new RegField("TCCR1A", "COM1A1:COM1A0", 6, 2, 0xF3, "how Timer1 drives pin OC1A (D9)"),
        new RegField("TCCR1B", "WGM13:WGM12", 3, 2, 0xDF, "the upper part of the Timer1 mode"),
        new RegField("UCSR0C", "UPM01:UPM00", 4, 2, 0xFF, "the UART parity setting"),
        new RegField("EICRA", "ISC11:ISC10", 2, 2, 0x0F, "which edge triggers INT1"),
        new RegField("SMCR", "SM2:SM0", 1, 3, 0x0F, "the selected sleep mode")
    };

    /** One id per level, easiest first. The ids are used in the progress file, so don't rename them. */
    public static final String[] IDS = {
        "setBit", "clearBit", "toggleBit", "setTwoBits", "clearMask", "testBit", "lowNibble", "highNibble",
        "extractField", "writeField", "swapNibbles", "lowestSetBit", "clearLowestSetBit", "lowOnes", "swapBytes", "setAndClear16"
    };

    /** A new random version of a level (0-based). */
    public Puzzle create(int level) {
        switch (IDS[level]) {
            case "setBit": return setBit();
            case "clearBit": return clearBit();
            case "toggleBit": return toggleBit();
            case "setTwoBits": return setTwoBits();
            case "clearMask": return clearMask();
            case "testBit": return testBit();
            case "lowNibble": return lowNibble();
            case "highNibble": return highNibble();
            case "extractField": return extractField();
            case "writeField": return writeField();
            case "swapNibbles": return swapNibbles();
            case "lowestSetBit": return lowestSetBit();
            case "clearLowestSetBit": return clearLowestSetBit();
            case "lowOnes": return lowOnes();
            case "swapBytes": return swapBytes();
            case "setAndClear16": return setAndClear16();
            default: throw new IllegalArgumentException("No puzzle for " + IDS[level]);
        }
    }

    /** Creates the puzzle with a random start value that is never already the answer. */
    private Puzzle make(Goal goal, String title, String story, String var, int width, int implemented,
                        IntUnaryOperator ref, String solution, String hint, int points) {
        int all = (1 << width) - 1, start;
        do {
            start = rnd.nextInt(1 << width) & implemented;
        } while ((ref.applyAsInt(start) & all) == start);
        return new Puzzle(goal, title, story, var, width, start, ref, solution, hint, points);
    }

    private <T> T pick(T[] a) { return a[rnd.nextInt(a.length)]; }

    private Puzzle setBit() {
        final int n = rnd.nextInt(6);
        return make(Goal.WRITE, "Set a bit",
                "Make pin PB" + n + " (Arduino D" + (8 + n) + ") an output: turn ON bit " + n + " of DDRB and leave every other bit alone.",
                "DDRB", 8, 0xFF, r -> r | (1 << n),
                "DDRB |= (1 << " + n + ");", "OR sets bits. Build a mask that has only bit " + n + " set.", 10);
    }

    private Puzzle clearBit() {
        final int n = rnd.nextInt(6);
        return make(Goal.WRITE, "Clear a bit",
                "Drive output pin PB" + n + " (Arduino D" + (8 + n) + ") LOW: turn OFF bit " + n + " of PORTB, leave the rest untouched.",
                "PORTB", 8, 0xFF, r -> r & ~(1 << n),
                "PORTB &= ~(1 << " + n + ");", "AND with a mask where every bit is 1 except bit " + n + " (the ~ operator helps).", 10);
    }

    private Puzzle toggleBit() {
        final int n = 2 + rnd.nextInt(6);
        return make(Goal.WRITE, "Toggle a bit",
                "Blink! Flip bit " + n + " of PORTD (Arduino D" + n + "): 0 becomes 1 and 1 becomes 0.",
                "PORTD", 8, 0xFF, r -> r ^ (1 << n),
                "PORTD ^= (1 << " + n + ");", "XOR with 1 flips a bit, XOR with 0 leaves it.", 10);
    }

    private Puzzle setTwoBits() {
        final int a = rnd.nextInt(6);
        final int b = (a + 1 + rnd.nextInt(5)) % 6;
        return make(Goal.WRITE, "Set two bits at once",
                "Buttons sit on PC" + a + " and PC" + b + " (Arduino A" + a + " and A" + b + "), already set as inputs. "
                        + "Enable both pull-ups: turn ON bits " + a + " and " + b + " of PORTC.",
                "PORTC", 8, 0x7F, r -> r | (1 << a) | (1 << b),
                "PORTC |= (1 << " + a + ") | (1 << " + b + ");", "Combine two single-bit masks with | before applying them.", 15);
    }

    private Puzzle clearMask() {
        int m = 0;
        while (Integer.bitCount(m) < 3) m |= 1 << rnd.nextInt(6);
        final int mask = m;
        return make(Goal.WRITE, "Clear a mask",
                "Turn OFF every bit of PORTB that is ON in the mask " + Puzzle.hex(mask, 8) + " (" + Puzzle.bin(mask, 8) + ").",
                "PORTB", 8, 0xFF, r -> r & ~mask,
                "PORTB &= ~" + Puzzle.hex(mask, 8) + ";", "Invert the mask, then AND.", 15);
    }

    private Puzzle testBit() {
        final int n = 2 + rnd.nextInt(6);
        return make(Goal.READ, "Read one pin",
                "Read pin PD" + n + " (Arduino D" + n + ") from PIND. The result must be exactly 1 if the pin is HIGH, otherwise 0 "
                        + "(not 'some non-zero number').",
                "PIND", 8, 0xFF, r -> (r >> n) & 1,
                "(PIND >> " + n + ") & 1", "Shift the wanted bit down to position 0, then mask everything else away.", 15);
    }

    private Puzzle lowNibble() {
        return make(Goal.READ, "Keep the low nibble",
                "Four switches sit on PB0..PB3 (Arduino D8..D11). Return only the lower four bits of PINB and zero the upper four.",
                "PINB", 8, 0xFF, r -> r & 0x0F,
                "PINB & 0x0F", "A nibble is 4 bits: 0x0F has exactly those bits set.", 10);
    }

    private Puzzle highNibble() {
        return make(Goal.READ, "Fetch the high nibble",
                "A 4-bit code arrives on PD4..PD7 (Arduino D4..D7), the upper half of PIND. Return it as a plain number 0..15.",
                "PIND", 8, 0xFF, r -> (r >> 4) & 0x0F,
                "PIND >> 4", "Shift right so the upper nibble lands in the low four bits.", 10);
    }

    private Puzzle extractField() {
        final RegField f = pick(READ_FIELDS);
        return make(Goal.READ, "Extract a field",
                f.names + ", " + f.bits() + " of " + f.reg + ", hold " + f.what + ". Return that field as a number 0.." + f.mask() + ".",
                f.reg, 8, f.implemented, r -> (r >> f.low) & f.mask(),
                "(" + f.reg + " >> " + f.low + ") & " + Puzzle.hex(f.mask(), 8),
                "Shift the field down to bit 0, then keep only its " + f.width + " bits (mask " + Puzzle.hex(f.mask(), 8) + ").", 20);
    }

    private Puzzle writeField() {
        final RegField f = pick(WRITE_FIELDS);
        int choice;
        do {
            choice = rnd.nextInt(f.meanings.length);
        } while (choice == 0 || f.meanings[choice] == null);
        final int v = choice;
        return make(Goal.WRITE, "Write a field",
                "Set " + f.what + " to " + f.meanings[v] + ": write " + v + " (" + Puzzle.bin(v, f.width) + ") into "
                        + f.names + ", " + f.bits() + " of " + f.reg + ", without disturbing the other bits.",
                f.reg, 8, f.implemented, r -> (r & ~(f.mask() << f.low)) | (v << f.low),
                f.reg + " = (" + f.reg + " & ~(" + f.mask() + " << " + f.low + ")) | (" + v + " << " + f.low + ");",
                "Two steps: clear the whole field first (AND with an inverted mask), then OR in the new value.", 25);
    }

    private Puzzle swapNibbles() {
        return make(Goal.VALUE, "Swap the nibbles",
                "Swap the high and low nibbles of the byte: 0xA5 becomes 0x5A.",
                "val", 8, 0xFF, r -> ((r & 0x0F) << 4) | (r >> 4),
                "((val & 0x0F) << 4) | (val >> 4)", "Move each half to the other side, then OR them together.", 25);
    }

    private Puzzle lowestSetBit() {
        return make(Goal.VALUE, "Isolate the lowest 1",
                "Return a value that keeps only the lowest set bit of val (zero stays zero). 0b01101000 becomes 0b00001000.",
                "val", 8, 0xFF, r -> r & -r,
                "val & -val", "Two's complement: -x flips every bit above the lowest 1 and keeps that bit.", 25);
    }

    private Puzzle clearLowestSetBit() {
        return make(Goal.VALUE, "Clear the lowest 1",
                "Return val with its lowest set bit turned off. 0b01101000 becomes 0b01100000.",
                "val", 8, 0xFF, r -> r & (r - 1),
                "val & (val - 1)", "Subtracting 1 flips the lowest 1 and every 0 below it.", 25);
    }

    private Puzzle lowOnes() {
        final int n = 1 + rnd.nextInt(7);
        return make(Goal.VALUE, "Fill the low bits",
                "Force the lowest " + (n == 1 ? "bit" : n + " bits") + " of val to 1 and keep the rest as they were.",
                "val", 8, 0xFF, r -> r | ((1 << n) - 1),
                "val | ((1 << " + n + ") - 1)", "(1 << n) - 1 produces n ones in a row.", 20);
    }

    private Puzzle swapBytes() {
        return make(Goal.VALUE, "Swap the bytes",
                "A 16-bit sensor value arrived MSB first. Swap the two bytes: 0x1234 becomes 0x3412.",
                "val", 16, 0xFFFF, r -> ((r & 0xFF) << 8) | (r >> 8),
                "((val & 0xFF) << 8) | (val >> 8)", "Shift each byte to the other end and OR them.", 25);
    }

    private Puzzle setAndClear16() {
        final int a = 8 + rnd.nextInt(8);
        final int b = rnd.nextInt(8);
        return make(Goal.WRITE, "Two jobs on a 16-bit register",
                "OCR1A is 16 bits wide. Set bit " + a + " and clear bit " + b + ", leave the rest alone.",
                "OCR1A", 16, 0xFFFF, r -> (r | (1 << a)) & ~(1 << b),
                "OCR1A = (OCR1A | (1 << " + a + ")) & ~(1 << " + b + ");", "Do the OR and the AND one after the other.", 30);
    }
}
