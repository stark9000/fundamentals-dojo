/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.ScoreBoard;
import dojo.fixed.FixedPointFormat;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;

/** Game: choose the smallest Qm.n format that covers a sensor's range with the required accuracy. */
public class FormatChallengePanel extends JPanel {
    private static class Scenario {
        final String name, unit;
        final double lo, hi, tol;

        Scenario(String name, String unit, double lo, double hi, double tol) {
            this.name = name;
            this.unit = unit;
            this.lo = lo;
            this.hi = hi;
            this.tol = tol;
        }
    }

    private static final Scenario[] SCENARIOS = {
        new Scenario("Temperature sensor", "C", -40, 125, 0.1),
        new Scenario("Battery voltage", "V", 0, 4.3, 0.005),
        new Scenario("PWM duty cycle", "%", 0, 100, 0.25),
        new Scenario("Ultrasonic distance", "cm", 0, 400, 0.5),
        new Scenario("Motor speed", "RPM", -3000, 3000, 1),
        new Scenario("Joystick axis", "", -1.0, 0.99, 0.01),
        new Scenario("Light level", "lux", 0, 1000, 1),
        new Scenario("Servo angle", "deg", -180, 180, 0.1)
    };

    private final ScoreBoard score;
    private final Random rnd = new Random();
    Scenario current;
    int par;
    private boolean answered;

    private final JTextArea task = Theme.message(3);
    final JSpinner intBits = new JSpinner(new SpinnerNumberModel(8, 0, 32, 1));
    final JSpinner fracBits = new JSpinner(new SpinnerNumberModel(8, 0, 32, 1));
    final JCheckBox signed = new JCheckBox("Signed", true);
    private final JTextArea live = Theme.report();
    private final JTextArea feedback = Theme.message(2);
    final JButton checkBtn = new JButton("Check my format"), nextBtn = new JButton("Skip");

    public FormatChallengePanel(ScoreBoard score, Nav nav) {
        this.score = score;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        add(task, BorderLayout.NORTH);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.add(new JLabel("Integer bits"));
        controls.add(intBits);
        controls.add(new JLabel("Fraction bits"));
        controls.add(fracBits);
        controls.add(signed);
        controls.add(checkBtn);
        controls.add(nextBtn);
        controls.add(Nav.lessonButton(nav, "fixed-point"));
        controls.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        live.setBorder(BorderFactory.createCompoundBorder(Theme.outline(), live.getBorder()));
        JPanel mid = new JPanel(new BorderLayout(0, 10));
        mid.add(controls, BorderLayout.NORTH);
        mid.add(live, BorderLayout.CENTER);
        mid.add(feedback, BorderLayout.SOUTH);
        JPanel top = new JPanel(new BorderLayout());
        top.add(mid, BorderLayout.NORTH);
        add(top, BorderLayout.CENTER);

        Runnable r = new Runnable() {
            @Override public void run() { updateLive(); }
        };
        intBits.addChangeListener(Listeners.change(r));
        fracBits.addChangeListener(Listeners.change(r));
        signed.addActionListener(Listeners.action(r));
        checkBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { check(); }
        }));
        nextBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() {
                if (!answered) FormatChallengePanel.this.score.wrong();
                newChallenge();
            }
        }));
        newChallenge();
    }

    private static boolean fits(FixedPointFormat f, Scenario s) {
        return f.minValue() <= s.lo && f.maxValue() >= s.hi && f.resolution() / 2 <= s.tol + 1e-12;
    }

    /** The smallest format for the current task: {integer bits, fraction bits, signed}. */
    int[] demoAnswer() {
        for (int sg = 0; sg < 2; sg++) {
            for (int i = 0; i <= par; i++) {
                if (fits(new FixedPointFormat(i, par - i, sg == 1), current)) return new int[] { i, par - i, sg };
            }
        }
        throw new IllegalStateException("no format fits");
    }

    private static int minimalBits(Scenario s) {
        int best = 99;
        for (int i = 0; i <= 32; i++) {
            for (int f = 0; f <= 32; f++) {
                if (i + f < 1 || i + f > 32) continue;
                for (int sg = 0; sg < 2; sg++) {
                    if (fits(new FixedPointFormat(i, f, sg == 1), s)) best = Math.min(best, i + f);
                }
            }
        }
        return best;
    }

    private void newChallenge() {
        Scenario previous = current;
        while (current == previous) current = SCENARIOS[rnd.nextInt(SCENARIOS.length)];
        par = minimalBits(current);
        answered = false;
        checkBtn.setEnabled(true);
        nextBtn.setText("Skip");
        task.setText(current.name + ": values from " + Fmt.num(current.lo) + " to " + Fmt.num(current.hi)
                + (current.unit.isEmpty() ? "" : " " + current.unit) + ", must be stored to within +/-"
                + Fmt.num(current.tol) + " (round-to-nearest). Pick the Qm.n format with the FEWEST total bits that still works.");
        feedback.setText(" ");
        updateLive();
    }

    private FixedPointFormat format() {
        int ib = (Integer) intBits.getValue(), fb = (Integer) fracBits.getValue();
        if (ib + fb < 1 || ib + fb > 32) return null;
        return new FixedPointFormat(ib, fb, signed.isSelected());
    }

    private void updateLive() {
        FixedPointFormat f = format();
        if (f == null) {
            live.setText("Total bits (integer + fraction) must be between 1 and 32.");
            return;
        }
        // only the facts here: deciding whether they are good enough is the player's job
        live.setText(String.format("Your format : %s  (%d bits, stored in %s)\n", f.name(), f.totalBits(), f.ctype())
                + String.format("Range       : %s .. %s\n", Fmt.num(f.minValue()), Fmt.num(f.maxValue()))
                + String.format("Step size   : %s  (one raw count)", Fmt.num(f.resolution(), 6)));
    }

    private void check() {
        if (answered) return;
        FixedPointFormat f = format();
        if (f == null) return;
        if (f.minValue() > current.lo || f.maxValue() < current.hi) {
            score.wrong();
            setFeedback("Range too small: the sensor values would overflow. Add integer bits (or make it signed if it goes negative).", Theme.BAD);
            return;
        }
        if (f.resolution() / 2 > current.tol + 1e-12) {
            score.wrong();
            setFeedback("Too coarse: rounding can be off by half a step, +/-" + Fmt.num(f.resolution() / 2, 6) + ", but only +/-" + Fmt.num(current.tol) + " is allowed. Add fraction bits.", Theme.BAD);
            return;
        }
        answered = true;
        checkBtn.setEnabled(false);
        nextBtn.setText("New challenge");
        int total = f.totalBits();
        int pts = total == par ? 20 : total <= par + 1 ? 12 : 6;
        score.progress().count("format.solved");
        if (total == par) score.progress().count("format.perfect");
        pts = score.correct(pts);
        setFeedback((total == par ? "Perfect - that is the smallest possible. " : "It works, but " + total + " bits is more than needed (smallest is " + par + "). ")
                + "+" + pts + " points."
                + (total != par || total == 8 || total == 16 || total == 32 ? "" : "\nIn C it still sits in " + (f.signed ? "an " : "a ") + f.ctype() + ", so the spare bits are free extra range or precision."), Theme.GOOD);
    }

    private void setFeedback(String s, java.awt.Color c) { Theme.say(feedback, s, c); }
}
