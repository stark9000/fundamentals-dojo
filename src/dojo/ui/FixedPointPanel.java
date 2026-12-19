/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.ScoreBoard;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/** Lab 2: groups the three fixed-point tools into sub-tabs. */
public class FixedPointPanel extends JPanel {
    final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);

    public FixedPointPanel(ScoreBoard score, Nav nav) {
        setLayout(new BorderLayout());
        tabs.addTab("Calculator", new FixedCalcPanel(nav));
        tabs.addTab("Pick the format (game)", new FormatChallengePanel(score, nav));
        tabs.addTab("Drift demo", new DriftPanel(nav));
        add(tabs, BorderLayout.CENTER);
    }

    /** Shows one of the sub-tabs (0-based). */
    public void open(int tab) { tabs.setSelectedIndex(tab); }
}
