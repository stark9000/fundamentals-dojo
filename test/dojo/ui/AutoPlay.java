/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.PuzzleLibrary;
import java.awt.GridLayout;
import java.awt.Point;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Plays the Bit Dojo by itself, full screen, like a person would: opens the lesson, reads the task, types the
 * solution, presses Check and goes on; then a tour of the other labs. Made for screen recording.
 *
 * In NetBeans: right-click this file > Run File. It asks what to play; Esc stops it.
 * It also takes arguments: [from] [to] [speed] [lessons|nolessons] [labs|nolabs] [large|normal] [wait seconds].
 * Your own progress is never touched.
 */
public final class AutoPlay {
    private final DemoPlayer d;
    private final BitDojoPanel bits;

    private AutoPlay(DemoPlayer d) {
        this.d = d;
        this.bits = d.fr.bits;
    }

    public static void main(String[] a) throws Exception {
        if (a.length == 0) {
            a = ask();
            if (a == null) return;
        }
        int last = PuzzleLibrary.IDS.length;
        int from = clamp(Integer.parseInt(a[0]), 1, last);
        int to = clamp(a.length > 1 ? Integer.parseInt(a[1]) : last, from, last);
        double speed = Math.max(0.2, a.length > 2 ? Double.parseDouble(a[2]) : 1.5);
        boolean lessons = !has(a, "nolessons"), labs = !has(a, "nolabs");
        int wait = a.length > 6 ? Integer.parseInt(a[6]) : 5;
        AutoPlay p = new AutoPlay(new DemoPlayer(speed, has(a, "large")));
        Thread.sleep(wait * 1000L);
        try {
            p.play(from - 1, to - 1, lessons, labs);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static boolean has(String[] a, String word) {
        for (String s : a) if (s.equalsIgnoreCase(word)) return true;
        return false;
    }

    private static String[] ask() throws Exception {
        final String[][] out = new String[1][];
        DemoPlayer.ui(new Runnable() {
            @Override public void run() {
                dojo.theme.DarkTheme.install();
                PuzzleLibrary lib = new PuzzleLibrary();
                String[] names = new String[PuzzleLibrary.IDS.length];
                for (int i = 0; i < names.length; i++) names[i] = (i + 1) + "  " + lib.create(i).title;
                JComboBox<String> from = new JComboBox<String>(names), to = new JComboBox<String>(names);
                to.setSelectedIndex(names.length - 1);
                JSpinner speed = new JSpinner(new SpinnerNumberModel(1.5, 0.5, 6.0, 0.25));
                JSpinner wait = new JSpinner(new SpinnerNumberModel(5, 0, 60, 1));
                JCheckBox lessons = new JCheckBox("Open each lesson before its levels", true);
                JCheckBox labs = new JCheckBox("Show the other labs afterwards", true);
                JCheckBox large = new JCheckBox("Large text", false);
                JPanel p = new JPanel(new GridLayout(0, 2, 8, 6));
                Object[][] rows = { { "First level", from }, { "Last level", to }, { "Speed (1 = a person's pace)", speed },
                    { "Black screen before it starts (s)", wait }, { "", lessons }, { "", labs }, { "", large },
                    { "Esc stops. Your progress is not touched.", new JLabel() } };
                for (Object[] r : rows) {
                    p.add(new JLabel((String) r[0]));
                    p.add((JComponent) r[1]);
                }
                if (JOptionPane.showConfirmDialog(null, p, "Fundamentals Dojo AutoPlay", JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
                int f = from.getSelectedIndex() + 1, t = to.getSelectedIndex() + 1;
                out[0] = new String[] { "" + Math.min(f, t), "" + Math.max(f, t), "" + speed.getValue(),
                    lessons.isSelected() ? "lessons" : "nolessons", labs.isSelected() ? "labs" : "nolabs",
                    large.isSelected() ? "large" : "normal", "" + wait.getValue() };
            }
        });
        return out[0];
    }

    private void play(int from, int to, boolean lessons, boolean labs) throws Exception {
        d.level(from);
        d.pointer.black(0, 900);
        d.pause(1200);
        String lesson = "";
        for (int i = from; i <= to; i++) {
            if (lessons && !BitDojoPanel.LESSONS[i].equals(lesson)) {
                lesson = BitDojoPanel.LESSONS[i];
                lesson();
            }
            level();
            if (i < to) d.press(bits.nextBtn);
        }
        if (labs) labs();
        d.pointer.black(1, 1200);
        Thread.sleep(1500);
    }

    private void lesson() throws Exception {
        d.press(bits, "Lesson");
        d.pause(3500);
        d.scrollDown(d.fr.learn.page, 4500);
        d.pause(3000);
        d.tab(d.fr.tabs, 1);
    }

    private void level() throws Exception {
        d.read(bits.current.story, 2200, 6500);
        d.type(bits.exprField, bits.current.solution, 75);
        d.glideTo(bits.steps, new Point(bits.steps.getWidth() / 3, Math.min(90, bits.steps.getHeight() / 2)));
        d.pause(3200);
        d.press(bits.checkBtn);
        d.pause(2200);
    }

    private void labs() throws Exception {
        d.openTab(2, 0);
        FixedCalcPanel calc = DemoPlayer.find(d.fr.fixed, FixedCalcPanel.class);
        d.caption("Fixed-point calculator", "Decimals made from whole numbers, compared with float");
        d.type(calc.aField, "7.3", 160);
        d.choose(calc.opBox, 2);
        d.pause(3500);

        d.openTab(2, 1);
        d.caption("Pick the format", "Find the smallest format that is still accurate enough");
        FormatChallengePanel f = DemoPlayer.find(d.fr.fixed, FormatChallengePanel.class);
        d.pause(2600);
        int[] best = f.demoAnswer();
        if (f.signed.isSelected() != (best[2] == 1)) d.press(f.signed);
        d.spin(f.intBits, best[0]);
        d.spin(f.fracBits, best[1]);
        d.press(f.checkBtn);
        d.pause(2500);

        d.openTab(2, 2);
        d.caption("Why floats drift", "Add 0.1 a million times and see who stays honest");
        d.pause(3200);
        d.driftPreset(1);
        d.pause(3500);

        d.openTab(3, 0);
        d.caption("Byte order", "The same number, stored two ways");
        ByteOrderPanel o = DemoPlayer.find(d.fr.bytes, ByteOrderPanel.class);
        d.type(o.valueField, "0xCAFE1234", 110);
        d.pause(3000);

        d.openTab(3, 1);
        d.caption("Struct packing", "Put the widest fields first and the padding shrinks");
        d.pause(2600);
        d.press(d.fr.bytes, "Optimize order");
        d.pause(3000);
        StructPanel st = DemoPlayer.find(d.fr.bytes, StructPanel.class);
        d.caption("Bitfields and nested structs", "See every single bit of your struct");
        d.choose(st.presetBox, 5);
        d.pause(3200);
        d.choose(st.presetBox, 6);
        d.pause(3200);

        d.openTab(3, 2);
        d.noCaption();
        for (int i = 0; i < 2; i++) {
            d.answerQuiz();
            d.pause(2600);
            d.press(d.fr.bytes, "Next question");
        }

        // two C traps: one guessed wrong, one right
        d.openTab(4, -1);
        TrapsPanel t = d.fr.traps;
        for (int i = 0; i < 2; i++) {
            d.pause(3500);
            d.type(t.answer, i == 0 ? "90000" : t.current.nano, 150);
            d.press(t.guessBtn);
            d.pause(5000);
            d.press(t.espBtn);
            d.pause(2500);
            d.press(t.nanoBtn);
            d.type(t.fixField, t.current.fixSolution, 80);
            d.press(t.fixBtn);
            d.pause(2800);
            d.press(t.nextBtn);
        }
    }
}
