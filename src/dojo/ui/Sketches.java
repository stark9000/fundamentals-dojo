/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

/** Puts a generated Arduino sketch on the clipboard. */
final class Sketches {
    private Sketches() {}

    /** @return a message for the player */
    static String copy(String sketch) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(sketch), null);
            return "Sketch copied. Paste it into a new Arduino sketch, upload it and open the Serial Monitor (9600 baud).";
        } catch (IllegalStateException e) {
            return "Another program is using the clipboard. Please try again.";
        }
    }
}
