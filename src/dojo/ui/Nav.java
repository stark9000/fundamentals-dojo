/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.theme.Icons;
import javax.swing.JButton;

/** Lets the labs open a lesson and the lessons open a lab. */
public interface Nav {
    void openLesson(String id);

    /** Opens a lab: "bit:N" (level N, counted from 1), "calc", "format", "drift", "order", "struct", "quiz" or "traps". */
    void openLab(String target);

    /** A "Lesson" button that opens the given lesson. */
    static JButton lessonButton(final Nav nav, final String id) {
        JButton b = new JButton("Lesson", Icons.get("learn"));
        b.setToolTipText("Read the short lesson about this topic");
        b.addActionListener(e -> nav.openLesson(id));
        return b;
    }
}
