/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.fixed.AvrCostModel;
import dojo.fixed.FixedPointFormat;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Fixed-point calculator: pick a Qm.n format, enter two numbers and compare with float32 / double. */
public class FixedCalcPanel extends JPanel {
    private final JSpinner intBits = new JSpinner(new SpinnerNumberModel(8, 0, 32, 1));
    private final JSpinner fracBits = new JSpinner(new SpinnerNumberModel(8, 0, 32, 1));
    private final JCheckBox signed = new JCheckBox("Signed (int bits include sign)", true);
    private final JCheckBox round = new JCheckBox("Round to nearest (else cut off, like plain C)", true);
    private final JCheckBox saturate = new JCheckBox("Saturate on overflow (else wrap)", true);
    final JTextField aField = new JTextField("3.14159", 9), bField = new JTextField("2.5", 9);
    final JComboBox<String> opBox = new JComboBox<String>(new String[] { "A + B", "A - B", "A x B", "A / B" });
    private final JTextArea out = Theme.report();

    public FixedCalcPanel(Nav nav) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel controls = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
        JPanel r1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r1.add(new JLabel("Integer bits"));
        r1.add(intBits);
        r1.add(new JLabel("Fraction bits"));
        r1.add(fracBits);
        r1.add(signed);
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r2.add(round);
        r2.add(saturate);
        JPanel r3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r3.add(new JLabel("A"));
        r3.add(aField);
        r3.add(opBox);
        r3.add(new JLabel("B"));
        r3.add(bField);
        r3.add(Nav.lessonButton(nav, "fixed-point"));
        controls.add(r1);
        controls.add(r2);
        controls.add(r3);
        add(controls, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(out);
        sp.setBorder(Theme.outline());
        add(sp, BorderLayout.CENTER);

        Runnable r = new Runnable() {
            @Override public void run() { update(); }
        };
        intBits.addChangeListener(Listeners.change(r));
        fracBits.addChangeListener(Listeners.change(r));
        signed.addActionListener(Listeners.action(r));
        round.addActionListener(Listeners.action(r));
        saturate.addActionListener(Listeners.action(r));
        opBox.addActionListener(Listeners.action(r));
        aField.getDocument().addDocumentListener(Listeners.doc(r));
        bField.getDocument().addDocumentListener(Listeners.doc(r));
        update();
    }

    private void appendInput(StringBuilder sb, String name, double x, FixedPointFormat.Result r, FixedPointFormat f) {
        double stored = f.toDouble(r.raw);
        sb.append(String.format("%s = %s\n", name, Fmt.num(x)));
        sb.append(String.format("    raw %d  %s  [%s]  ->  %s   (error %s)%s\n", r.raw, f.toHex(r.raw), f.toBinary(r.raw),
                Fmt.num(stored), Fmt.num(stored - x, 6), r.overflow ? "   OUT OF RANGE" : ""));
    }

    private void update() {
        int ib = (Integer) intBits.getValue(), fb = (Integer) fracBits.getValue();
        if (ib + fb < 1 || ib + fb > 32) {
            out.setText("Integer bits + fraction bits must be between 1 and 32.");
            return;
        }
        double a, b;
        try {
            a = Double.parseDouble(aField.getText().trim());
            b = Double.parseDouble(bField.getText().trim());
        } catch (NumberFormatException e) {
            out.setText("Enter decimal numbers for A and B.");
            return;
        }
        if (Double.isNaN(a) || Double.isInfinite(a) || Double.isNaN(b) || Double.isInfinite(b)) {
            out.setText("A and B must be ordinary numbers.");
            return;
        }
        FixedPointFormat f = new FixedPointFormat(ib, fb, signed.isSelected());
        boolean rnd = round.isSelected(), sat = saturate.isSelected();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Format     : %s   %d bits, stored in %s\n", f.name(), f.totalBits(), f.ctype()));
        sb.append(String.format("Range      : %s .. %s\n", Fmt.num(f.minValue()), Fmt.num(f.maxValue())));
        sb.append(String.format("Resolution : %s  (1/%d)\n\n", Fmt.num(f.resolution()), 1L << fb));

        FixedPointFormat.Result ra = f.fromDouble(a, rnd, sat), rb = f.fromDouble(b, rnd, sat);
        appendInput(sb, "A", a, ra, f);
        appendInput(sb, "B", b, rb, f);
        sb.append('\n');

        int op = opBox.getSelectedIndex();
        FixedPointFormat.Result r;
        double exact;
        float fl;
        AvrCostModel.Op cost = AvrCostModel.Op.values()[op];
        String sym;
        switch (op) {
            case 0:
                sym = "A + B";
                r = f.add(ra.raw, rb.raw, sat);
                exact = a + b;
                fl = (float) a + (float) b;
                break;
            case 1:
                sym = "A - B";
                r = f.sub(ra.raw, rb.raw, sat);
                exact = a - b;
                fl = (float) a - (float) b;
                break;
            case 2:
                sym = "A x B";
                r = f.mul(ra.raw, rb.raw, rnd, sat);
                exact = a * b;
                fl = (float) a * (float) b;
                break;
            default:
                sym = "A / B";
                if (rb.raw == 0) {
                    out.setText(sb + "B is 0 in this format, so the fixed-point division would divide by zero.");
                    return;
                }
                r = f.div(ra.raw, rb.raw, rnd, sat);
                exact = a / b;
                fl = (float) a / (float) b;
                break;
        }
        double fixedVal = f.toDouble(r.raw);
        sb.append(sym).append('\n');
        sb.append(String.format("    fixed-point : raw %d  %s  [%s]  ->  %s\n", r.raw, f.toHex(r.raw), f.toBinary(r.raw), Fmt.num(fixedVal)));
        sb.append(String.format("    double      : %s\n", Fmt.num(exact)));
        sb.append(String.format("    float32     : %s\n", Fmt.num((double) fl, 9)));
        sb.append(String.format("    fixed error : %s     float32 error : %s\n", Fmt.num(fixedVal - exact, 6), Fmt.num(fl - exact, 6)));
        if (r.overflow) {
            sb.append("\n    OVERFLOW: the true result does not fit in ").append(f.name()).append(sat ? " (clamped to the limit)." : " (wrapped around - a classic bug!).").append('\n');
        }
        if (!rnd && op >= 2 && exact < 0) {
            sb.append(op == 2
                    ? "\n    Note: the product is scaled with >>, which always goes DOWN: -2.5 becomes -3.\n"
                    : "\n    Note: C division with / cuts toward ZERO: -2.5 becomes -2. (A >> would give -3.)\n");
        }
        appendCost(sb, cost, f, rnd, sat);
        out.setText(sb.toString());
        out.setCaretPosition(0);
    }

    private static String micros(int cycles) { return String.format("%d cycles = %.1f us", cycles, cycles / AvrCostModel.MHZ); }

    /** How long the operation takes on a Nano, next to the same operation in float. */
    private static void appendCost(StringBuilder sb, AvrCostModel.Op op, FixedPointFormat f, boolean round, boolean saturate) {
        int fixed = AvrCostModel.fixed(op, f, round, saturate);
        int[] fl = AvrCostModel.floating(op);
        if (fixed < 0 || fl == null) return;
        sb.append("\nTime on an Arduino Nano (16 MHz)\n");
        sb.append(String.format("    %-12s: %s\n", f.name(), micros(fixed)));
        sb.append(String.format("    %-12s: %s   (%d to %d, depending on the numbers)\n", "float", micros(fl[0]), fl[1], fl[2]));
        double ratio = (double) fl[0] / fixed;
        sb.append("    ").append(ratio >= 1.15 ? String.format("%s is %.1f times faster than float.", f.name(), ratio)
                : ratio <= 0.87 ? String.format("Here %s is SLOWER than float: %.1f times as long.", f.name(), 1 / ratio)
                : "Both take about the same time.").append('\n');
        if (op == AvrCostModel.Op.MUL || op == AvrCostModel.Op.DIV) {
            int storage = f.totalBits() <= 8 ? 8 : f.totalBits() <= 16 ? 16 : 32;
            if (f.fracBits % 8 != 0 && storage > 8) {
                sb.append("    Tip: an AVR shifts one bit at a time, but can move whole bytes at once. 8, 16 or 24 fraction bits are usually quicker.\n");
            }
            if (storage == 32) sb.append("    32-bit formats need 64-bit maths in between, which is hard work for an 8-bit chip.\n");
            else if (op == AvrCostModel.Op.DIV) sb.append("    Division is always slow here: the chip has no divide instruction.\n");
        }
        if (saturate) {
            int wrap = AvrCostModel.fixed(op, f, round, false);
            if (fixed - wrap > 0) sb.append("    Saturating costs ").append(fixed - wrap).append(" of those cycles.\n");
        }
        sb.append("    (measured with avr-gcc -Os on a simulated ATmega328P, average of many numbers, without the function call)\n");
    }
}
