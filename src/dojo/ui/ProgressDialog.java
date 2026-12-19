/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.PuzzleLibrary;
import dojo.bits.TrapLibrary;
import dojo.core.Progress;
import dojo.core.ScoreBoard;
import java.awt.Component;
import javax.swing.JOptionPane;

/** Summary of everything achieved so far, with a way to start over. */
final class ProgressDialog {
    private ProgressDialog() {}

    static String summary(Progress p) {
        int clean = 0;
        for (String id : PuzzleLibrary.IDS) if (p.level(id) == Progress.CLEAN) clean++;
        int solved = p.levelsSolved(PuzzleLibrary.IDS), asked = p.get("quiz.asked"), right = p.get("quiz.right");
        return "Bit Dojo:  " + solved + " of " + PuzzleLibrary.IDS.length + " levels solved, " + clean + " without a hint\n"
                + "C traps:  " + p.levelsSolved(TrapLibrary.ids()) + " of " + TrapLibrary.ids().length + " repaired\n"
                + "Pick the format:  " + p.get("format.solved") + " solved, " + p.get("format.perfect") + " with the smallest format\n"
                + "Bytes & structs quiz:  " + right + " of " + asked + " right" + (asked > 0 ? " (" + Math.round(100.0 * right / asked) + " %)" : "") + "\n\n"
                + "Score " + p.get("score") + ", best streak " + p.get("bestStreak") + "\n\n"
                + (p.saveFailed() ? "Your progress could NOT be saved, because this file can't be written:\n" : "Saved in:\n") + p.path();
    }

    static void show(Component parent, ScoreBoard score) {
        Object[] options = { "Close", "Start over..." };
        int r = JOptionPane.showOptionDialog(parent, summary(score.progress()), "Your progress", JOptionPane.DEFAULT_OPTION,
                score.progress().saveFailed() ? JOptionPane.WARNING_MESSAGE : JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (r != 1) return;
        Object[] sure = { "Keep my progress", "Delete it" };
        if (JOptionPane.showOptionDialog(parent, "Delete your score, solved levels and quiz results? This can't be undone.", "Start over",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, sure, sure[0]) == 1) {
            score.reset();
        }
    }
}
