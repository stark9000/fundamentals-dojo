/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.fixed.FixedPointFormat;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Adds a small step many times in double, float32 and fixed-point to show drift and absorption. */
public class DriftPanel extends JPanel {
    private static final String[] PRESET_NAMES = {
        "Classic: add 0.1 a million times",
        "Float32 absorbs +1 above 16,777,216",
        "Tiny steps on a big number"
    };
    private static final String[][] PRESET_VALUES = {
        // start, step, times, fraction bits that suit the range
        { "0", "0.1", "1000000", "12" },
        { "16777216", "1", "100", "4" },
        { "1000", "0.00001", "1000000", "20" }
    };

    final JComboBox<String> presets = new JComboBox<String>(PRESET_NAMES);
    private final JTextField startField = new JTextField("0", 10), stepField = new JTextField("0.1", 8), countField = new JTextField("1000000", 10);
    private final JSpinner fracSpinner = new JSpinner(new SpinnerNumberModel(12, 1, 30, 1));
    private final JButton runBtn = new JButton("Run");
    private final JTextArea out = Theme.report();

    public DriftPanel(Nav nav) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel controls = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
        JPanel r1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r1.add(new JLabel("Preset"));
        r1.add(presets);
        r1.add(Nav.lessonButton(nav, "float-drift"));
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r2.add(new JLabel("Start"));
        r2.add(startField);
        r2.add(new JLabel("Step"));
        r2.add(stepField);
        r2.add(new JLabel("Times"));
        r2.add(countField);
        r2.add(new JLabel("Fixed-point fraction bits (32-bit signed)"));
        r2.add(fracSpinner);
        r2.add(runBtn);
        controls.add(r1);
        controls.add(r2);
        add(controls, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(out);
        sp.setBorder(Theme.outline());
        add(sp, BorderLayout.CENTER);

        presets.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() {
                String[] v = PRESET_VALUES[presets.getSelectedIndex()];
                startField.setText(v[0]);
                stepField.setText(v[1]);
                countField.setText(v[2]);
                fracSpinner.setValue(Integer.valueOf(v[3]));
                DriftPanel.this.run();
            }
        }));
        runBtn.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { DriftPanel.this.run(); }
        }));
        run();
    }

    private void run() {
        BigDecimal startD, stepD;
        long count;
        try {
            startD = new BigDecimal(startField.getText().trim());
            stepD = new BigDecimal(stepField.getText().trim());
            count = Long.parseLong(countField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            out.setText("Check the numbers (plain decimals, whole number for 'Times').");
            return;
        }
        if (unreasonable(startD) || unreasonable(stepD)) {
            out.setText("Start and Step must be below 1,000,000,000,000 and have at most 30 decimal places.");
            return;
        }
        if (count < 1 || count > 200000000L) {
            out.setText("'Times' must be between 1 and 200,000,000.");
            return;
        }
        double start = startD.doubleValue(), step = stepD.doubleValue();
        BigDecimal exact = startD.add(stepD.multiply(BigDecimal.valueOf(count)));

        double d = start;
        float fl = (float) start, fs = (float) step;
        for (long i = 0; i < count; i++) {
            d += step;
            fl += fs;
        }

        int fb = (Integer) fracSpinner.getValue();
        FixedPointFormat f = new FixedPointFormat(32 - fb, fb, true);
        long raw = f.fromDouble(start, true, true).raw, sraw = f.fromDouble(step, true, true).raw;
        long max = f.maxRaw(), min = f.minRaw();
        boolean clipped = false;
        for (long i = 0; i < count; i++) {
            raw += sraw;
            if (raw > max) { raw = max; clipped = true; }
            else if (raw < min) { raw = min; clipped = true; }
        }
        double fixedVal = f.toDouble(raw);

        StringBuilder sb = new StringBuilder();
        sb.append("Adding ").append(stepD.toPlainString()).append(" to ").append(startD.toPlainString()).append(", ").append(count).append(" times\n\n");
        sb.append(String.format("Exact result         : %s\n\n", exact.stripTrailingZeros().toPlainString()));
        sb.append(row("double (64-bit)", d, exact));
        sb.append(row("float32 (AVR float)", (double) fl, exact));
        sb.append(row(f.name() + " fixed-point", fixedVal, exact));
        sb.append(String.format("\nThe step as stored: float32 %s,  %s %s\n", Fmt.num((double) fs, 12), f.name(), Fmt.num(f.toDouble(sraw), 12)));
        if (sraw == 0 && stepD.signum() != 0) sb.append("The step is too small for this format and became 0 - use more fraction bits.\n");
        if (clipped) sb.append("The fixed-point total hit its limit and saturated - pick more integer bits (fewer fraction bits).\n");
        sb.append("\nWhat to notice:\n");
        sb.append(" - float32 has about 7 decimal digits. Once the total is large, a tiny step is smaller than half a unit\n");
        sb.append("   in the last place and is silently ADDED AS ZERO (try the 16,777,216 preset).\n");
        sb.append(" - Fixed-point rounds the step once, so its error grows in a straight line (count x step error), but\n");
        sb.append("   a step that fits the format is never lost, and the error is the same everywhere in the range.\n");
        out.setText(sb.toString());
        out.setCaretPosition(0);
    }

    /** Numbers like 1e9000000 would take forever to print in full. */
    private static boolean unreasonable(BigDecimal d) {
        return d.signum() != 0 && ((long) d.precision() - d.scale() > 12 || d.scale() > 30) || Math.abs((long) d.scale()) > 1000;
    }

    private static String row(String name, double value, BigDecimal exact) {
        BigDecimal err = new BigDecimal(value).subtract(exact);
        return String.format("%-22s: %-24s error %s\n", name, Fmt.num(value, 12), Fmt.num(err.doubleValue(), 6));
    }
}
