/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.CProgram;
import dojo.bits.Puzzle;
import dojo.bits.PuzzleChecker;
import dojo.bits.PuzzleLibrary;
import dojo.bits.SketchWriter;
import dojo.core.Progress;
import dojo.core.ScoreBoard;
import dojo.theme.Icons;
import dojo.theme.Palette;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Collections;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Lab 1: write C bit-manipulation expressions that turn a register into the target value. */
public class BitDojoPanel extends JPanel {
    private final ScoreBoard score;
    private final PuzzleLibrary library = new PuzzleLibrary();
    private final PuzzleChecker checker = new PuzzleChecker();
    private final String[] ids = PuzzleLibrary.IDS;
    final LevelStrip strip;
    final StepsView steps = new StepsView();
    int index;
    Puzzle current;
    private boolean hintUsed, solutionShown, solved;

    private final JLabel levelLabel = Theme.title(" ");
    private final JTextArea storyArea = Theme.message(1), howTo = Theme.message(1), status = Theme.message(2);
    private final JLabel inputLabel = new JLabel(), targetLabel = new JLabel("Target"), resultLabel = new JLabel("Your result");
    final BitToggleRow inputRow = new BitToggleRow(), targetRow = new BitToggleRow(), resultRow = new BitToggleRow();
    private final JLabel inputInfo = new JLabel(), targetInfo = new JLabel(), resultInfo = new JLabel();
    final CodeField exprField = new CodeField(new Runnable() {
        @Override public void run() { check(); }
    });
    final JButton checkBtn = new JButton("Check", Icons.get("run")), hintBtn = new JButton("Hint", Icons.get("hint"));
    final JButton solBtn = new JButton("Show solution"), nextBtn = new JButton("Skip", Icons.get("step"));

    /** Lesson that explains each level. */
    static final String[] LESSONS = {
        "set-clear-toggle", "set-clear-toggle", "set-clear-toggle", "set-clear-toggle", "set-clear-toggle",
        "read-bits", "read-bits", "read-bits", "read-bits", "write-field",
        "bit-tricks", "bit-tricks", "bit-tricks", "bit-tricks", "c-int", "c-int"
    };

    public BitDojoPanel(ScoreBoard score, final Nav nav) {
        this.score = score;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        String[] titles = new String[ids.length];
        for (int i = 0; i < ids.length; i++) titles[i] = library.create(i).title;
        strip = new LevelStrip(score.progress(), "Level", "solved with a hint", ids, titles, new java.util.function.IntConsumer() {
            @Override public void accept(int level) { openLevel(level); }
        });
        score.addListener(new ScoreBoard.Listener() {
            @Override public void scoreChanged(ScoreBoard b) { strip.repaint(); }
        });
        JButton lessonBtn = new JButton("Lesson", Icons.get("learn"));
        lessonBtn.setToolTipText("Read the short lesson for this level. Your code stays here.");
        lessonBtn.addActionListener(e -> nav.openLesson(LESSONS[index]));
        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.add(levelLabel, BorderLayout.CENTER);
        titleRow.add(strip, BorderLayout.EAST);
        howTo.setForeground(Theme.DIM);
        checkBtn.setDisabledIcon(Icons.disabled("run"));
        hintBtn.setDisabledIcon(Icons.disabled("hint"));

        inputRow.setEditable(true);
        inputRow.setToolTipText("Click a bit to try another value");
        JPanel rows = new JPanel(new GridBagLayout());
        addRow(rows, 0, inputLabel, inputRow, inputInfo);
        addRow(rows, 1, targetLabel, targetRow, targetInfo);
        addRow(rows, 2, resultLabel, resultRow, resultInfo);

        JPanel exprRow = new JPanel(new BorderLayout(10, 0));
        exprRow.add(new JLabel("C code"), BorderLayout.WEST);
        exprRow.add(exprField.inFrame(), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        buttons.add(checkBtn);
        buttons.add(hintBtn);
        buttons.add(solBtn);
        buttons.add(nextBtn);
        buttons.add(lessonBtn);
        JButton copyBtn = new JButton("Copy as sketch");
        copyBtn.setToolTipText("Copies a complete Arduino sketch that tests your code on a real Nano and counts its clock cycles");
        copyBtn.addActionListener(e -> copySketch());
        buttons.add(copyBtn);

        // one column, top to bottom: task, bits, code, feedback
        final JPanel column = new JPanel(new GridBagLayout());
        JComponent[] parts = { titleRow, storyArea, howTo, rows, exprRow, buttons, status };
        int[] gaps = { 0, 6, 4, 8, 8, 8, 8 };
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < parts.length; i++) {
            c.gridy = i;
            c.insets = new Insets(gaps[i], 0, 0, 0);
            column.add(parts[i], c);
        }
        add(column, BorderLayout.NORTH);
        // wrapped text only knows its height once it has a width
        column.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { column.revalidate(); }
        });

        JScrollPane stepScroll = new JScrollPane(steps);
        stepScroll.getViewport().setBackground(Palette.BG_WINDOW);
        stepScroll.getVerticalScrollBar().setUnitIncrement(16);
        stepScroll.setBorder(Theme.outline());
        JLabel stepTitle = new JLabel("Step by step: how C works out your code");
        stepTitle.setForeground(Theme.DIM);
        JPanel stepPanel = new JPanel(new BorderLayout(0, 4));
        stepPanel.add(stepTitle, BorderLayout.NORTH);
        stepPanel.add(stepScroll, BorderLayout.CENTER);
        add(stepPanel, BorderLayout.CENTER);

        exprField.onEdit(new Runnable() {
            @Override public void run() { refresh(); }
        });
        inputRow.addChangeListener(Listeners.change(new Runnable() {
            @Override public void run() { refresh(); }
        }));
        checkBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { check(); }
        }));
        hintBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() {
                hintUsed = true;
                setStatus("Hint: " + current.hint, Theme.ACCENT);
                exprField.requestFocusInWindow();
            }
        }));
        solBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() {
                if (!solutionShown) BitDojoPanel.this.score.wrong();
                solutionShown = true;
                exprField.setText(current.solution);
                setStatus("Solution revealed, so this level will not score. Press Check to confirm it, then go on.", Theme.WARN);
                exprField.requestFocusInWindow();
            }
        }));
        nextBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { next(); }
        }));

        index = Math.max(0, firstOpen());
        loadPuzzle();
    }

    /** The first level that has not been solved yet, or -1. */
    private int firstOpen() {
        for (int i = 0; i < ids.length; i++) {
            if (score.progress().level(ids[i]) == Progress.OPEN) return i;
        }
        return -1;
    }

    /** Jumps to a level (0-based). Leaving a level you have started counts like Skip. */
    public void openLevel(int level) {
        if (level == index && !solved) return;
        boolean started = hintUsed || !exprField.getText().trim().isEmpty();
        if (started && !solved && !solutionShown) score.wrong();
        index = level;
        loadPuzzle();
    }

    private static void addRow(JPanel p, int y, JComponent label, JComponent comp, JComponent info) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(5, 0, 5, 12);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        p.add(label, c);
        c.gridx = 1;
        p.add(comp, c);
        c.gridx = 2;
        c.weightx = 1;
        p.add(info, c);
        info.setFont(Theme.MONO_SMALL);
    }

    private void loadPuzzle() {
        current = library.create(index);
        strip.setCurrent(index);
        hintUsed = false;
        solutionShown = false;
        solved = false;
        levelLabel.setText("Level " + (index + 1) + "  -  " + current.title);
        storyArea.setText(current.story);
        howTo.setText(current.howTo());
        inputLabel.setText(current.varName + " now");
        inputRow.setBits(current.width);
        targetRow.setBits(current.width);
        resultRow.setBits(current.width);
        inputRow.setValue(current.start);
        exprField.setText("");
        nextBtn.setText("Skip");
        checkBtn.setEnabled(true);
        hintBtn.setEnabled(true);
        solBtn.setEnabled(true);
        setStatus("Write your code and watch the result change. Click the top row of bits to try other values.", Theme.DIM);
        refresh();
        exprField.requestFocusInWindow();
    }

    private String describe(int v) {
        return Puzzle.hex(v, current.width) + "  =  " + v;
    }

    private void setStatus(String text, Color c) { Theme.say(status, text, c); }

    private void refresh() {
        if (current == null) return;
        int in = inputRow.getValue();
        int target = current.target(in);
        targetRow.setValue(target);
        inputInfo.setText(describe(in));
        targetInfo.setText(describe(target));
        String text = exprField.getText();
        showSteps(text, in);
        if (text.trim().isEmpty()) {
            resultRow.setCompare(null);
            resultRow.setValue(in);
            resultInfo.setText(describe(in) + "  (unchanged)");
            return;
        }
        PuzzleChecker.Result r = checker.evaluate(current, text, in);
        if (r.status == PuzzleChecker.Status.OK) {
            resultRow.setValue(r.value);
            resultRow.setCompare(target);
            resultInfo.setText(describe(r.value));
            if (!solved) {
                if (r.message != null) setStatus(r.message, Theme.WARN);
                else if (r.value == target) setStatus("Matches for this input. Press Check (Enter) to test every value.", Theme.GOOD);
                else setStatus("Bits that differ from the target are outlined in red.", Theme.DIM);
            }
        } else {
            resultRow.setCompare(null);
            resultRow.setValue(in);
            resultInfo.setText("-");
            if (!solved) setStatus(r.message, Theme.WARN);
        }
    }

    private void showSteps(String text, int in) {
        java.util.List<CProgram.Step> l = Collections.emptyList();
        String empty = "Start typing: every operation appears here with its bits.";
        if (!text.trim().isEmpty()) {
            l = checker.trace(current, text, in);
            empty = "The steps appear as soon as the code is complete.";
        }
        steps.show(l, current.width, empty);
    }

    private void copySketch() {
        String code = exprField.getText();
        PuzzleChecker.Result r = checker.evaluate(current, code, inputRow.getValue());
        if (r.status == PuzzleChecker.Status.NOT_VALID) {
            setStatus(code.trim().isEmpty() ? "Write your code first, then copy it as a sketch." : "The code has to run before it can be copied: " + r.message, Theme.WARN);
            return;
        }
        try {
            setStatus(Sketches.copy(SketchWriter.forPuzzle(current, index + 1, code)), Theme.ACCENT);
        } catch (CProgram.CException e) {
            setStatus(e.getMessage(), Theme.WARN);
        }
    }

    private void check() {
        if (solved) return;
        PuzzleChecker.Result r = checker.check(current, exprField.getText());
        if (r.status == PuzzleChecker.Status.NOT_VALID) {
            setStatus(r.message + "\n(A typo does not cost you your streak.)", Theme.WARN);
            return;
        }
        if (r.status == PuzzleChecker.Status.WRONG) {
            score.wrong();
            inputRow.setValue(r.input);     // show the case that fails
            refresh();
            setStatus(r.message, Theme.BAD);
            return;
        }
        solved = true;
        nextBtn.setText("Next level");
        checkBtn.setEnabled(false);
        hintBtn.setEnabled(false);
        solBtn.setEnabled(false);
        int tokens = checker.tokens(current, exprField.getText());
        int par = checker.tokens(current, current.solution);
        String msg;
        if (solutionShown) {
            msg = "Correct, but you peeked, so no points.";
        } else {
            int pts = current.points - (hintUsed ? 3 : 0);
            if (tokens <= par) pts += 5;
            score.progress().levelSolved(ids[index], hintUsed);
            pts = score.correct(pts);
            msg = "Correct for all " + (current.maxValue() + 1) + " values! +" + pts + " points" + (tokens <= par ? " (lean solution bonus)." : ".");
        }
        refresh();
        setStatus(msg + "\nReference: " + current.solution + "   (" + par + " tokens, yours " + tokens + ")", Theme.GOOD);
        nextBtn.requestFocusInWindow();
    }

    private void next() {
        if (!solved && !solutionShown) score.wrong();
        if (index + 1 < ids.length) {
            index++;
        } else {
            int open = firstOpen();
            JOptionPane.showMessageDialog(this, open < 0
                    ? "Dojo cleared! All " + ids.length + " levels are solved.\nThey start again with new numbers."
                    : "That was the last level. Still open: " + (ids.length - score.progress().levelsSolved(ids)) + ". Going to level " + (open + 1) + ".",
                    open < 0 ? "Well done" : "End of the list", JOptionPane.INFORMATION_MESSAGE);
            index = Math.max(0, open);
        }
        loadPuzzle();
    }
}
