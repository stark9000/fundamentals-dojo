/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo;

import dojo.theme.DarkTheme;
import dojo.ui.MainFrame;
import javax.swing.SwingUtilities;

/** Entry point: starts the Swing UI on the event thread. */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                DarkTheme.install();
                new MainFrame().setVisible(true);
            }
        });
    }
}
