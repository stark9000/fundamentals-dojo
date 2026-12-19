/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.bits;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The C traps, in playing order. The ids are used in the progress file, so don't rename them. */
public final class TrapLibrary {
    private static final String[] BOOL = { "true", "false" };

    private TrapLibrary() {}

    public static List<Trap> all() {
        List<Trap> l = new ArrayList<Trap>();
        Trap t;

        t = new Trap("trap.multiply", "The long that came too late", "A square plot is 300 by 300. The area goes into a long, so there is plenty of room.",
                "int w = 300;\nlong area = w * w;", "what is area?", "24464", "90000");
        t.why = "w * w is calculated first, in int. On the Nano an int holds at most 32767, so 90000 wraps around. "
                + "Only then is the broken result stored in the long.";
        edit(t, "Make it right for any w, on both boards.", "w", "int", "long area = w * w;", "long area = (long)w * w;", 300, 10, 1000);
        t.expected = w -> w * (double) w;
        t.sketch = "int w = 300;\nlong area = w * w;\nSerial.println(area);";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.wrap", "One more than full", "A byte holds a brightness of 255. One step brighter, please.",
                "uint8_t level = 255;\nuint8_t next = level + 1;", "what is next?", "0", "0");
        t.why = "level + 1 really is 256, but next has only 8 bits. 256 is 1 0000 0000 in binary: the 1 falls off and 0 is left.";
        edit(t, "Make next hold the true value.", "level", "uint8_t", "uint8_t next = level + 1;", "uint16_t next = level + 1;", 255, 10);
        t.expected = v -> v + 1;
        t.sketch = "uint8_t level = 255;\nuint8_t next = level + 1;\nSerial.println(next);";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.precedence", "Is the pin on?", "Bit 3 of pins is 1. The test looks at bit 3 (its value is 8).",
                "uint8_t pins = 0b00001000;\nif (pins & 8 == 8) {\n  turnLedOn();\n}", "does the LED turn on?", "no", "no");
        t.choices = new String[] { "yes", "no" };
        t.why = "C does == before &. So it first works out 8 == 8, which is 1, and then pins & 1. It tests bit 0 instead of bit 3.";
        edit(t, "Write the test so that it looks at bit 3.", "pins", "uint8_t", "pins & 8 == 8", "(pins & 8) == 8", 8, 1, 0, 255, 247);
        t.expected = v -> v & 8;
        t.condition = true;
        t.sketch = "uint8_t pins = 0b00001000;\nif (pins & 8 == 8) Serial.println(\"yes\");\nelse Serial.println(\"no\");";
        t.lesson = "read-bits";
        l.add(t);

        t = new Trap("trap.octal", "The tidy column of numbers", "Somebody added a zero to make the numbers line up.",
                "int pinA = 100;\nint pinB = 010;", "what is pinB?", "8", "8");
        t.why = "A number that starts with 0 is octal (base 8) in C. So 010 means 1 x 8 + 0.";
        edit(t, "pinB should be ten.", null, "int", "int pinB = 010;", "int pinB = 10;", 0);
        t.expected = v -> 10;
        t.sketch = "int pinB = 010;\nSerial.println(pinB);";
        t.lesson = "bits-and-hex";
        l.add(t);

        t = new Trap("trap.divide", "The lost half", "Two readings add up to 5. Their average goes into a float.",
                "int total = 5;\nfloat average = total / 2;", "what is average?", "2", "2");
        t.why = "total and 2 are both whole numbers, so C divides them as whole numbers: 2, and the rest is dropped. "
                + "Storing 2 in a float gives 2.0. The .5 was gone before the float saw it.";
        edit(t, "Keep the half.", "total", "int", "float average = total / 2;", "float average = total / 2.0;", 5, 4, 7);
        t.expected = v -> v / 2.0;
        t.sketch = "int total = 5;\nfloat average = total / 2;\nSerial.println(average);";
        l.add(t);

        t = new Trap("trap.percent", "Minus fourteen percent", "The ADC reads 512, the middle of 0 to 1023. Turn it into percent.",
                "int adc = 512;\nint percent = adc * 100 / 1023;", "what is percent?", "-14", "50");
        t.why = "512 x 100 is 51200, too big for a 16-bit int. It wraps around to -14336, and -14336 / 1023 is -14. "
                + "On an ESP32 it fits, so the bug only shows up on the Nano.";
        edit(t, "Make it right for every reading from 0 to 1023.", "adc", "int", "int percent = adc * 100 / 1023;",
                "int percent = adc * 100L / 1023;", 512, 0, 100, 1023);
        t.expected = v -> v * 100 / 1023;
        t.sketch = "int adc = 512;\nint percent = adc * 100 / 1023;\nSerial.println(percent);";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.order", "Always zero", "3 of 10 parts are done. How many percent is that?",
                "int done = 3;\nint percent = done / 10 * 100;", "what is percent?", "0", "0");
        t.why = "C works from left to right: 3 / 10 is 0 with whole numbers, and 0 x 100 is still 0. Multiply first, then divide.";
        edit(t, "Get the right percentage, using whole numbers or not.", "done", "int", "int percent = done / 10 * 100;",
                "int percent = done * 100 / 10;", 3, 7, 10);
        t.expected = v -> v * 10;
        t.sketch = "int done = 3;\nint percent = done / 10 * 100;\nSerial.println(percent);";
        l.add(t);

        t = new Trap("trap.average", "The shrinking average", "Two bright readings, 200 and 100. Their average should be 150.",
                "uint8_t a = 200;\nuint8_t b = 100;\nuint8_t sum = a + b;\nint average = sum / 2;", "what is average?", "22", "22");
        t.why = "a + b is 300, and that is fine: C adds in int. But sum has only 8 bits, so it keeps 300 - 256 = 44. Half of 44 is 22.";
        edit(t, "Fix the last two lines.", "a", "uint8_t", "uint8_t sum = a + b; int average = sum / 2;",
                "uint16_t sum = a + b; int average = sum / 2;", 200, 10, 255);
        t.fixPrelude = "uint8_t b = 100; ";
        t.expected = v -> (v + 100) / 2;
        t.sketch = "uint8_t a = 200;\nuint8_t b = 100;\nuint8_t sum = a + b;\nint average = sum / 2;\nSerial.println(average);";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.shift", "The mask that filled up", "A 32-bit mask with only bit 15 set.",
                "unsigned long mask = 1 << 15;", "what is mask?", "4294934528", "32768");
        t.choices = new String[] { "0", "15", "32768", "4294934528" };
        t.why = "1 is a 16-bit int. Shifted to bit 15 it lands in the sign bit, so the int is -32768. Making it longer copies the sign "
                + "into all the new bits: 0xFFFF8000. Seventeen bits are set instead of one.";
        edit(t, "Make a mask with only bit n set, for any n from 0 to 31.", "n", "uint8_t", "unsigned long mask = 1 << n;",
                "unsigned long mask = 1UL << n;", 15, 3, 0, 20, 31);
        t.expected = n -> (double) (1L << n);
        t.trace = "unsigned long mask = 1 << 15;";
        t.sketch = "unsigned long mask = 1 << 15;\nSerial.println(mask);";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.compare", "Colder than the limit", "It is 5 degrees below zero. The heater should start when temp is under the limit.",
                "int temp = -5;\nunsigned int limit = 10;\nif (temp < limit) {\n  heaterOn();\n}", "does the heater start?", "no", "no");
        t.choices = new String[] { "yes", "no" };
        t.why = "When a signed and an unsigned int meet, C turns the signed one into unsigned. -5 becomes 65531 (on an ESP32 4294967291), "
                + "and that is not less than 10.";
        edit(t, "Write a test that also works below zero.", "temp", "int", "temp < limit", "temp < (int)limit", -5, 3, 10, 20);
        t.fixPrelude = "unsigned int limit = 10; ";
        t.expected = v -> v < 10 ? 1 : 0;
        t.condition = true;
        t.sketch = "int temp = -5;\nunsigned int limit = 10;\nif (temp < limit) Serial.println(\"yes\");\nelse Serial.println(\"no\");";
        l.add(t);

        t = new Trap("trap.invert", "The flipped byte", "Flip all the bits of 0x0F and you get 0xF0. Or do you?",
                "uint8_t a = 0x0F;\nbool same = (~a == 0xF0);", "what is same?", "false", "false");
        t.choices = BOOL;
        t.why = "a grows to an int before ~ flips it, so all the extra zeros in front become ones: 0xFFF0 on the Nano, 0xFFFFFFF0 on an ESP32. "
                + "Neither is equal to 0xF0.";
        edit(t, "Compare only the 8 bits that matter.", "a", "uint8_t", "~a == 0xF0", "(uint8_t)~a == 0xF0", 0x0F, 0, 0xF0, 0xFF);
        t.expected = v -> v == 0x0F ? 1 : 0;
        t.condition = true;
        t.sketch = "uint8_t a = 0x0F;\nbool same = (~a == 0xF0);\nSerial.println(same ? \"true\" : \"false\");";
        t.lesson = "c-int";
        l.add(t);

        t = new Trap("trap.assign", "One sign too few", "x is 0. The alarm should sound only when x is 5.",
                "int x = 0;\nif (x = 5) {\n  alarm();\n}", "does the alarm sound?", "yes", "yes");
        t.choices = new String[] { "yes", "no" };
        t.why = "A single = stores. x = 5 puts 5 into x, and the value of that is 5. Anything that is not 0 counts as true, so the alarm "
                + "sounds every time, and x is changed as well.";
        edit(t, "Compare instead of storing.", "x", "int", "x = 5", "x == 5", 0, 5, 6);
        t.expected = v -> v == 5 ? 1 : 0;
        t.condition = true;
        t.sketch = "int x = 0;\nif (x = 5) Serial.println(\"yes\");\nelse Serial.println(\"no\");";
        l.add(t);

        t = new Trap("trap.loop", "The countdown", "Count down from 10 to 0, then launch.",
                "for (uint8_t i = 10; i >= 0; i--) {\n  Serial.println(i);\n}\nlaunch();", "what happens?", "it never stops", "it never stops");
        t.choices = new String[] { "it prints 10 to 0, then launches", "it prints 10 to 1, then launches", "it never stops", "it launches at once" };
        t.why = "An unsigned number is never below 0, so i >= 0 is always true. After 0 comes 255, and the countdown starts again.";
        t.fixTask = "Which line counts 10 to 0 and then stops?";
        t.fixOptions = new String[] { "for (int i = 10; i >= 0; i--)", "for (uint8_t i = 10; i > 0; i--)",
            "for (uint16_t i = 10; i >= 0; i--)", "for (uint8_t i = 10; i == 0; i--)" };
        t.fixWhy = "An int can become -1, and that ends the loop. With i > 0 the 0 is never printed, uint16_t is unsigned too, "
                + "and i == 0 is false at the start, so nothing is printed.";
        t.var = "i";
        t.varType = "uint8_t";
        t.trace = "uint8_t next = i - 1; next >= 0";
        t.sketch = "int rounds = 0;\nfor (uint8_t i = 10; i >= 0; i--) {\n  rounds++;\n  if (rounds == 1000) break;   // otherwise it would run forever\n}\n"
                + "Serial.print(rounds);\nSerial.println(rounds == 1000 ? \" rounds and still going: it never stops\" : \" rounds\");";
        l.add(t);

        t = new Trap("trap.float", "Is 0.1 equal to 0.1?", "Store 0.1 in a float, then compare it with 0.1.",
                "float f = 0.1;\nbool same = (f == 0.1);", "what is same?", "true", "false");
        t.choices = BOOL;
        t.why = "On the Nano, 0.1 and f are both 32-bit floats, so they match. On an ESP32 the 0.1 in your code is a 64-bit double with more digits, "
                + "so they differ. Code that worked for years breaks when you change the board.";
        t.fixTask = "Which test is safe on every board?";
        t.fixOptions = new String[] { "fabs(f - 0.1) < 0.001", "(int)f == 0.1", "f = 0.1", "(double)f == 0.1" };
        t.fixWhy = "Never ask whether floats are equal, ask whether they are close. (int)f is 0, a single = stores, and a float turned into "
                + "a double still has the float's rounding.";
        t.trace = "float f = 0.1; f == 0.1";
        t.sketch = "float f = 0.1;\nbool same = (f == 0.1);\nSerial.println(same ? \"true\" : \"false\");";
        t.lesson = "float-drift";
        l.add(t);

        t = new Trap("trap.macro", "The square that isn't", "A handy macro for squares. 2 + 1 is 3, and 3 squared is 9.",
                "#define SQUARE(x) x * x\n\nint s = SQUARE(2 + 1);", "what is s?", "5", "5");
        t.why = "A macro is plain text replacement. SQUARE(2 + 1) becomes 2 + 1 * 2 + 1, and C multiplies first: 2 + 2 + 1 = 5.";
        t.fixTask = "Which macro always works?";
        t.fixOptions = new String[] { "#define SQUARE(x) ((x) * (x))", "#define SQUARE(x) (x * x)", "#define SQUARE(x) (x) * x",
            "#define SQUARE(x) x * x;" };
        t.fixWhy = "Brackets around every x and around the whole thing. A normal function is even safer: it works out 2 + 1 only once.";
        t.trace = "int s = 2 + 1 * 2 + 1;";
        t.sketchTop = "#define SQUARE(x) x * x";
        t.sketch = "int s = SQUARE(2 + 1);\nSerial.println(s);";
        l.add(t);

        for (Trap x : l) if (x.trace == null) x.trace = x.fixStart;
        return Collections.unmodifiableList(l);
    }

    private static void edit(Trap t, String task, String var, String type, String start, String solution, long... inputs) {
        t.fixTask = task;
        t.var = var;
        t.varType = type;
        t.fixStart = start;
        t.fixSolution = solution;
        t.inputs = Arrays.copyOf(inputs, inputs.length);
    }

    public static String[] ids() {
        List<Trap> l = all();
        String[] ids = new String[l.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = l.get(i).id;
        return ids;
    }
}
