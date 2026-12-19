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

/** Lab 3: byte order explorer, struct packing workbench and layout quiz. */
public class BytesAndStructsPanel extends JPanel {
    final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);

    public BytesAndStructsPanel(ScoreBoard score, Nav nav) {
        setLayout(new BorderLayout());
        tabs.addTab("Byte order", new ByteOrderPanel(nav));
        tabs.addTab("Struct packing", new StructPanel(nav));
        tabs.addTab("Quiz (game)", new LayoutQuizPanel(score, nav));
        add(tabs, BorderLayout.CENTER);
    }

    /** Shows one of the sub-tabs (0-based). */
    public void open(int tab) { tabs.setSelectedIndex(tab); }
}
