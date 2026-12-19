/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.Board;
import dojo.bits.SketchWriter;
import dojo.bits.Trap;
import dojo.bits.TrapLibrary;
import dojo.core.Progress;
import dojo.core.ScoreBoard;
import dojo.theme.Icons;
import dojo.theme.Palette;
import dojo.theme.Syntax;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.JToggleButton;

/** Lab 4: code that looks right but isn't. Guess what it gives, see why, then repair it. */
public class TrapsPanel extends JPanel {
    private final ScoreBoard score;
    private final List<Trap> traps = TrapLibrary.all();
    private final String[] ids = TrapLibrary.ids();
    private final LevelStrip strip;
    private int index;
    Trap current;
    private boolean guessed, guessRight, fixed, shown;
    private Board board = Board.NANO;

    private final JLabel title = Theme.title(" ");
    private final JTextArea story = Theme.message(1), result = Theme.message(1), why = Theme.message(2);
    private final JTextArea fixTask = Theme.message(1), fixResult = Theme.message(1);
    private final JTextPane code = Theme.code(15);
    private final JLabel question = Theme.zoom(new JLabel(), false, Font.BOLD, 14);
    final JTextField answer = new JTextField(9);
    final JButton guessBtn = new JButton("Check", Icons.get("run"));
    final JPanel choices = row(), fixChoices = new JPanel(new GridLayout(0, 2, 8, 6));
    private final JPanel ask = row(), fixCode = new JPanel(new BorderLayout(10, 0)), solvedPart = new JPanel(new GridBagLayout());
    final CodeField fixField = new CodeField(new Runnable() {
        @Override public void run() { checkFix(); }
    });
    final JButton fixBtn = new JButton("Check fix", Icons.get("run"));
    private final JButton showBtn = new JButton("Show fix");
    final JButton nextBtn = new JButton("Skip", Icons.get("step"));
    final JToggleButton nanoBtn = new JToggleButton("Nano"), espBtn = new JToggleButton("ESP32");
    private final StepsView steps = new StepsView();
    private final JPanel stepPanel = new JPanel(new BorderLayout(0, 4));

    private static JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        return p;
    }

    public TrapsPanel(ScoreBoard score, final Nav nav) {
        this.score = score;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        String[] titles = new String[ids.length];
        for (int i = 0; i < ids.length; i++) titles[i] = traps.get(i).title;
        strip = new LevelStrip(score.progress(), "Trap", "repaired, but the first guess was wrong", ids, titles, new java.util.function.IntConsumer() {
            @Override public void accept(int i) { open(i); }
        });
        score.addListener(new ScoreBoard.Listener() {
            @Override public void scoreChanged(ScoreBoard b) { strip.repaint(); }
        });
        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.add(title, BorderLayout.CENTER);
        titleRow.add(strip, BorderLayout.EAST);

        code.setBorder(BorderFactory.createCompoundBorder(Theme.outline(), code.getBorder()));
        answer.addActionListener(e -> guess(answer.getText()));
        guessBtn.addActionListener(e -> guess(answer.getText()));
        ask.add(answer);
        ask.add(guessBtn);

        JButton lessonBtn = new JButton("Lesson", Icons.get("learn")), copyBtn = new JButton("Copy as sketch");
        lessonBtn.addActionListener(e -> nav.openLesson(current.lesson));
        copyBtn.setToolTipText("Copies a complete Arduino sketch that shows this trap on your own board");
        copyBtn.addActionListener(e -> Theme.say(guessed ? fixResult : result, Sketches.copy(SketchWriter.forTrap(current)), Theme.ACCENT));
        nextBtn.addActionListener(e -> open((index + 1) % traps.size()));
        JPanel tools = row();
        tools.add(nextBtn);
        tools.add(lessonBtn);
        tools.add(copyBtn);

        JPanel fixButtons = row();
        fixButtons.add(fixBtn);
        fixButtons.add(showBtn);
        fixCode.add(fixField.inFrame(), BorderLayout.CENTER);
        fixCode.add(fixButtons, BorderLayout.EAST);
        fixBtn.addActionListener(e -> checkFix());
        showBtn.addActionListener(e -> {
            shown = true;
            fixField.setText(current.fixSolution);
            Theme.say(fixResult, "One possible fix. This trap won't count as solved until you repair it yourself.", Theme.WARN);
        });
        fixTask.setForeground(Theme.TEXT);
        JPanel fixWrap = new JPanel(new BorderLayout());     // two columns, so long answers are never cut off
        fixWrap.add(fixChoices, BorderLayout.WEST);
        column(solvedPart, new int[] { 0, 8, 6, 6, 6 }, why, fixTask, fixCode, fixWrap, fixResult);

        final JPanel col = new JPanel(new GridBagLayout());
        column(col, new int[] { 0, 6, 8, 8, 6, 6, 6, 8 }, titleRow, story, code, question, ask, choices, result, tools);
        JPanel top = new JPanel(new GridBagLayout());
        column(top, new int[] { 0, 8 }, col, solvedPart);
        add(top, BorderLayout.NORTH);
        top.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { col.revalidate(); }
        });

        JScrollPane sp = new JScrollPane(steps);
        sp.getViewport().setBackground(Palette.BG_WINDOW);
        sp.setBorder(Theme.outline());
        ButtonGroup g = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[] { nanoBtn, espBtn }) {
            g.add(b);
            b.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            b.addActionListener(e -> {
                board = nanoBtn.isSelected() ? Board.NANO : Board.ESP32;
                showSteps();
            });
        }
        JPanel stepBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        stepBar.setBorder(BorderFactory.createEmptyBorder(0, -6, 0, 0));
        JLabel l = new JLabel("Step by step on");
        l.setForeground(Theme.DIM);
        stepBar.add(l);
        stepBar.add(nanoBtn);
        stepBar.add(espBtn);
        stepPanel.add(stepBar, BorderLayout.NORTH);
        stepPanel.add(sp, BorderLayout.CENTER);
        add(stepPanel, BorderLayout.CENTER);
        fixField.onEdit(new Runnable() {
            @Override public void run() { if (guessed) showSteps(); }
        });

        int first = 0;
        while (first < ids.length && score.progress().level(ids[first]) != Progress.OPEN) first++;
        open(first % ids.length);
    }

    private static void column(JPanel p, int[] gaps, JComponent... parts) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < parts.length; i++) {
            c.gridy = i;
            c.insets = new Insets(gaps[i], 0, 0, 0);
            p.add(parts[i], c);
        }
    }

    /** Opens a trap (0-based) from the start. */
    public void open(int i) {
        index = i;
        current = traps.get(i);
        guessed = guessRight = fixed = shown = false;
        strip.setCurrent(i);
        title.setText("Trap " + (i + 1) + "  -  " + current.title);
        story.setText(current.story);
        Syntax.apply(code, current.code);
        question.setText("On an Arduino Nano, " + current.question);
        boolean typed = current.choices == null;
        ask.setVisible(typed);
        choices.setVisible(!typed);
        answer.setText("");
        answer.setEnabled(true);
        guessBtn.setEnabled(true);
        buttons(choices, typed ? new String[0] : current.choices, false);
        Theme.say(result, "Guess first. A wrong guess costs nothing: that is how you learn the trap.", Theme.DIM);
        solvedPart.setVisible(false);
        stepPanel.setVisible(false);
        nextBtn.setText("Skip");
        nanoBtn.setSelected(true);
        board = Board.NANO;
        revalidate();
        repaint();
        if (typed) answer.requestFocusInWindow();
    }

    private void buttons(JPanel p, String[] texts, final boolean fix) {
        p.removeAll();
        for (final String s : texts) {
            JButton b = new JButton(s);
            if (fix) {
                b.setFont(Syntax.mono(Font.PLAIN, 13));
                Theme.compact(b);
            }
            b.addActionListener(e -> { if (fix) chooseFix(s); else guess(s); });
            p.add(b);
        }
    }

    private static void mark(JPanel p, String right) {
        for (java.awt.Component c : p.getComponents()) {
            JButton b = (JButton) c;
            if (b.getText().equals(right)) b.setForeground(Theme.GOOD);
            else b.setEnabled(false);
        }
    }

    void guess(String given) {
        if (guessed) return;
        if (current.choices == null && !given.trim().replace(",", "").matches("[+-]?[0-9]*\\.?[0-9]+|[+-]?[0-9]+\\.")) {
            Theme.say(result, "Type a number.", Theme.WARN);
            return;
        }
        guessed = true;
        guessRight = current.matches(given, Board.NANO);
        answer.setEnabled(false);
        guessBtn.setEnabled(false);
        mark(choices, current.nano);
        String both = current.nano.equals(current.esp) ? " It is the same on an ESP32." : " On an ESP32: " + current.esp + ".";
        if (guessRight) {
            int pts = score.correct(10);
            Theme.say(result, "Right, you saw the trap! The answer is: " + current.nano + "." + both + "  +" + pts + " points", Theme.GOOD);
        } else {
            Theme.say(result, "The answer is: " + current.nano + "." + both + (current.matches(given, Board.ESP32) ? " So your answer is right for an ESP32." : ""), Theme.BAD);
        }
        why.setText(current.why);
        fixTask.setText("Now repair it. " + current.fixTask);
        boolean edit = current.fixStart != null;
        fixCode.setVisible(edit);
        fixChoices.setVisible(!edit);
        if (edit) {
            fixField.setText(current.fixStart);
            fixBtn.setEnabled(true);
            showBtn.setEnabled(true);
        } else {
            String[] o = current.fixOptions.clone();
            Collections.shuffle(Arrays.asList(o));
            buttons(fixChoices, o, true);
        }
        Theme.say(fixResult, " ", Theme.DIM);
        solvedPart.setVisible(true);
        stepPanel.setVisible(true);
        showSteps();
        revalidate();
        repaint();
        if (edit) fixField.requestFocusInWindow();
    }

    private void showSteps() {
        boolean edited = current.fixStart != null && !fixField.getText().trim().equals(current.fixStart);
        steps.show(current.steps(edited ? fixField.getText() : current.trace, board), StepsView.ALL_BITS, "The steps appear as soon as the code is complete.");
    }

    void checkFix() {
        if (fixed || !guessed) return;
        String wrong = current.checkFix(fixField.getText());
        if (wrong != null) Theme.say(fixResult, wrong, Theme.BAD);
        else if (shown && fixField.getText().trim().equals(current.fixSolution)) Theme.say(fixResult, "That works on both boards. Change it into a fix of your own, or come back later.", Theme.WARN);
        else repaired("It works on both boards, for every value tested.");
    }

    private void chooseFix(String option) {
        if (fixed) return;
        if (option.equals(current.fixOptions[0])) {
            mark(fixChoices, option);
            repaired(current.fixWhy);
        } else {
            Theme.say(fixResult, "Not that one. Try another.", Theme.BAD);
            for (java.awt.Component c : fixChoices.getComponents()) if (((JButton) c).getText().equals(option)) c.setEnabled(false);
        }
    }

    private void repaired(String text) {
        fixed = true;
        score.progress().levelSolved(current.id, !guessRight);
        int pts = score.correct(10);
        Theme.say(fixResult, "Repaired! " + text + "  +" + pts + " points", Theme.GOOD);
        fixBtn.setEnabled(false);
        showBtn.setEnabled(false);
        nextBtn.setText(index + 1 < traps.size() ? "Next trap" : "Back to trap 1");
    }
}
