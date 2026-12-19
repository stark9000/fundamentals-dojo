/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.PuzzleLibrary;
import dojo.core.PropsFile;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Point;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * A promo video played by the app itself, full screen, for screen recording: real scenes with big captions.
 *
 * The words are in promo.txt. Put an edited copy in the folder the app runs from and it is used instead of the
 * built-in one.
 *
 * In NetBeans: right-click this file > Run File. It asks for the scenes and remembers the choices in
 * FundamentalsDojo-promo.properties. Esc stops it.
 * It also takes arguments: [short|full] [wait seconds], or scenes=hook,code,end levels=4,10 speed=1.5 large=true wait=5.
 */
public final class PromoPlay {
    static final String[] SCENES = { "hook", "code", "mistake", "levels", "lessons", "floats", "bytes", "structs", "quiz", "traps", "end" };
    private static final String[] NAMES = { "Opening question", "Type real C, see every step", "A mistake, shown bit by bit",
        "Quick cuts of the levels below", "The lessons", "Why floats go wrong", "Byte order", "Struct padding", "The quiz", "A C trap", "End card" };
    private static final String FULL = "hook,code,mistake,levels,lessons,floats,bytes,structs,quiz,traps,end", SHORT = "hook,code,mistake,traps,end";

    private static final class Options {
        TreeSet<String> scenes = new TreeSet<String>(Arrays.asList(FULL.split(",")));
        String levels = "4,10,11,15";
        double speed = 1.3;
        boolean large;
        int wait = 5;
    }

    private final DemoPlayer d;
    private final BitDojoPanel bits;
    private final Map<String, String> words = new HashMap<String, String>();

    private PromoPlay(DemoPlayer d) {
        this.d = d;
        this.bits = d.fr.bits;
    }

    public static void main(String[] a) throws Exception {
        Options o = new Options();
        if (a.length == 0) {
            o = ask();
            if (o == null) return;
        }
        for (int i = 0; i < a.length; i++) {
            int eq = a[i].indexOf('=');
            String k = eq < 0 ? a[i].toLowerCase() : a[i].substring(0, eq).toLowerCase(), v = eq < 0 ? "" : a[i].substring(eq + 1);
            switch (k) {
                case "full": break;
                case "short": preset(o, true); break;
                case "scenes": o.scenes = new TreeSet<String>(Arrays.asList(v.toLowerCase().split(","))); break;
                case "levels": o.levels = v; break;
                case "speed": o.speed = Math.max(0.2, Double.parseDouble(v)); break;
                case "large": o.large = Boolean.parseBoolean(v); break;
                case "wait": o.wait = Integer.parseInt(v); break;
                default: o.wait = Integer.parseInt(k);
            }
        }
        for (String s : o.scenes) {
            if (!Arrays.asList(SCENES).contains(s)) throw new IllegalArgumentException("Unknown scene '" + s + "'. Scenes: " + Arrays.asList(SCENES));
        }
        PromoPlay p = new PromoPlay(new DemoPlayer(o.speed, o.large));
        p.loadWords();
        p.d.pointer.arrowHidden = true;
        Thread.sleep(o.wait * 1000L);
        try {
            p.play(o);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static void preset(Options o, boolean shorter) {
        o.scenes = new TreeSet<String>(Arrays.asList((shorter ? SHORT : FULL).split(",")));
        o.speed = shorter ? 1.7 : 1.3;
    }

    private static Options ask() throws Exception {
        final Options[] out = new Options[1];
        DemoPlayer.ui(new Runnable() {
            @Override public void run() { out[0] = askNow(); }
        });
        return out[0];
    }

    private static Options askNow() {
        dojo.theme.DarkTheme.install();
        PropsFile memo = new PropsFile("FundamentalsDojo-promo.properties", "Promo video: the last choices");
        final Options o = new Options();
        java.util.List<String> last = Arrays.asList(memo.getString("scenes", FULL).split(","));
        final JCheckBox[] box = new JCheckBox[SCENES.length];
        JPanel scenes = new JPanel(new GridLayout(0, 2, 8, 2));
        scenes.setBorder(BorderFactory.createTitledBorder("Scenes"));
        for (int i = 0; i < SCENES.length; i++) scenes.add(box[i] = new JCheckBox(NAMES[i], last.contains(SCENES[i])));
        final JSpinner speed = new JSpinner(new SpinnerNumberModel(Math.max(0.5, Math.min(4, memo.getDouble("speed", 1.3))), 0.5, 4.0, 0.1));
        JSpinner wait = new JSpinner(new SpinnerNumberModel(Math.max(0, Math.min(60, memo.getInt("wait", 5))), 0, 60, 1));
        JTextField levels = new JTextField(memo.getString("levels", o.levels), 12);
        JCheckBox large = new JCheckBox("Large text", memo.getInt("large", 0) == 1);
        final JComboBox<String> preset = new JComboBox<String>(new String[] { "My last choices", "Full version", "Short version (Reels, Shorts)" });
        preset.addActionListener(e -> {
            if (preset.getSelectedIndex() == 0) return;
            Options p = new Options();
            preset(p, preset.getSelectedIndex() == 2);
            for (int i = 0; i < SCENES.length; i++) box[i].setSelected(p.scenes.contains(SCENES[i]));
            speed.setValue(p.speed);
        });
        JPanel more = new JPanel(new GridLayout(0, 2, 8, 6));
        more.add(new JLabel("Levels for the quick cuts (1..16)"));
        more.add(levels);
        more.add(new JLabel("Speed (1 = a person's pace)"));
        more.add(speed);
        more.add(new JLabel("Black screen before it starts (s)"));
        more.add(wait);
        more.add(new JLabel("Esc stops. The words are in promo.txt."));
        more.add(large);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.add(preset, BorderLayout.NORTH);
        p.add(scenes, BorderLayout.CENTER);
        p.add(more, BorderLayout.SOUTH);
        if (JOptionPane.showConfirmDialog(null, p, "Fundamentals Dojo promo video", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return null;
        o.scenes.clear();
        for (int i = 0; i < SCENES.length; i++) if (box[i].isSelected()) o.scenes.add(SCENES[i]);
        o.levels = levels.getText();
        o.speed = ((Number) speed.getValue()).doubleValue();
        o.wait = (Integer) wait.getValue();
        o.large = large.isSelected();
        memo.set("scenes", String.join(",", o.scenes));
        memo.set("levels", o.levels);
        memo.set("speed", o.speed);
        memo.set("wait", o.wait);
        memo.set("large", o.large ? 1 : 0);
        memo.save();
        return o;
    }

    // ---- the words ----

    /** The built-in words first, then whatever an edited promo.txt in the app folder changes. */
    private void loadWords() throws IOException {
        try (InputStream in = PromoPlay.class.getResourceAsStream("promo.txt")) {
            if (in != null) readWords(in);
        }
        File own = new File(System.getProperty("user.dir", "."), "promo.txt");
        if (own.isFile()) {
            try (InputStream in = new FileInputStream(own)) {
                readWords(in);
            }
        }
    }

    private void readWords(InputStream in) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        for (String l; (l = r.readLine()) != null; ) {
            if (l.startsWith("\uFEFF")) l = l.substring(1);      // Notepad may add a byte order mark
            int eq = l.indexOf('=');
            if (eq > 0 && !l.trim().startsWith("#")) words.put(l.substring(0, eq).trim(), l.substring(eq + 1).trim());
        }
    }

    private String w(String key) { return words.containsKey(key) ? words.get(key) : ""; }

    private void side(String key) { d.sideCaption(w(key), w(key + "2")); }
    private void bottom(String key) { d.caption(w(key), w(key + "2")); }

    // ---- the video ----

    private void play(Options o) throws Exception {
        for (String s : SCENES) {
            if (!o.scenes.contains(s)) continue;
            switch (s) {
                case "hook": hook(); break;
                case "code": code(); break;
                case "mistake": mistake(); break;
                case "levels": levels(o.levels); break;
                case "lessons": lessons(); break;
                case "floats": floats(); break;
                case "bytes": bytes(); break;
                case "structs": structs(); break;
                case "quiz": quiz(); break;
                case "traps": traps(); break;
                default: end();
            }
        }
        d.noCaption();
        d.pointer.black(1, 1200);
        Thread.sleep(1500);
    }

    /** Fades out, runs the change, fades in again with the caption already gone. */
    private void cut(Runnable change) throws Exception {
        d.noCaption();
        d.pointer.black(1, 250);
        Thread.sleep(280);
        DemoPlayer.ui(change);
        Thread.sleep(250);
        d.pointer.black(0, 350);
        d.pause(400);
    }

    private void cutTo(final String lab) throws Exception {
        cut(new Runnable() {
            @Override public void run() { d.fr.openLab(lab); }
        });
    }

    private void hook() throws Exception {
        d.level(0);
        d.pointer.title(w("hook1"));
        d.pointer.black(0, 1200);
        d.pause(3600);
        d.pointer.title(w("hook1"), "*" + w("hook2"));
        d.pause(2800);
        d.pointer.black(1, 350);
        Thread.sleep(400);
        d.pointer.title();
    }

    private void code() throws Exception {
        cutTo("bit:1");
        d.pointer.arrowHidden = false;
        side("code");
        d.type(bits.exprField, bits.current.solution, 110);
        d.pause(1500);
        side("steps");
        d.glideTo(bits.steps, new Point(bits.steps.getWidth() / 3, Math.min(80, bits.steps.getHeight() / 2)));
        d.pause(3800);
        d.press(bits.checkBtn);
        side("test");
        d.pause(3600);
    }

    /** The classic: a plain = instead of |=, which switches all the other pins off. */
    private void mistake() throws Exception {
        cutTo("bit:4");
        d.pointer.arrowHidden = false;
        String right = bits.current.solution;
        side("mistake");
        d.type(bits.exprField, right.replaceFirst("\\|=", "="), 70);
        d.press(bits.checkBtn);
        d.pause(4200);
        side("fix");
        d.type(bits.exprField, right, 50);
        d.press(bits.checkBtn);
        d.pause(2600);
    }

    private void levels(String list) throws Exception {
        d.pointer.arrowHidden = true;
        boolean first = true;
        for (String s : list.split("[,;\\s]+")) {
            if (!s.matches("\\d{1,2}")) continue;
            final int n = Integer.parseInt(s);
            if (n < 1 || n > PuzzleLibrary.IDS.length) continue;
            cut(new Runnable() {
                @Override public void run() {
                    d.fr.openLab("bit:" + n);
                    bits.exprField.setText(bits.current.solution);
                    bits.checkBtn.doClick();
                }
            });
            if (first && bits.current.width == 8) side("levels");
            first = false;
            d.pause(3200);
        }
    }

    private void lessons() throws Exception {
        cut(new Runnable() {
            @Override public void run() { d.fr.openLesson("set-clear-toggle"); }
        });
        d.pointer.arrowHidden = true;
        bottom("lessons");
        d.pause(3000);
        DemoPlayer.ui(new Runnable() {
            @Override public void run() { d.fr.openLesson("structs"); }
        });
        d.pause(2400);
    }

    private void floats() throws Exception {
        cutTo("drift");
        d.pointer.arrowHidden = false;
        d.driftPreset(1);
        bottom("floats");
        d.pause(4600);
    }

    private void bytes() throws Exception {
        cutTo("order");
        d.pointer.arrowHidden = false;
        bottom("bytes");
        d.type(DemoPlayer.find(d.fr.bytes, ByteOrderPanel.class).valueField, "0xCAFE1234", 110);
        d.pause(2800);
    }

    private void structs() throws Exception {
        cutTo("struct");
        d.pointer.arrowHidden = false;
        bottom("structs");
        d.pause(2600);
        d.press(d.fr.bytes, "Optimize order");
        d.pause(3000);
    }

    private void quiz() throws Exception {
        cutTo("quiz");
        d.pointer.arrowHidden = false;
        bottom("quiz");
        d.pause(800);
        d.noCaption();
        d.answerQuiz();
        d.pause(1200);
        bottom("quiz");
        d.pause(2600);
    }

    /** Falls into the first trap on purpose, then repairs it. */
    private void traps() throws Exception {
        cut(new Runnable() {
            @Override public void run() {
                d.fr.openLab("traps");
                d.fr.traps.open(0);
            }
        });
        d.pointer.arrowHidden = false;
        bottom("traps");
        d.pause(1800);
        d.type(d.fr.traps.answer, "90000", 130);
        d.press(d.fr.traps.guessBtn);
        d.noCaption();
        d.pause(4200);
        d.type(d.fr.traps.fixField, d.fr.traps.current.fixSolution, 70);
        d.press(d.fr.traps.fixBtn);
        d.pause(2600);
    }

    /** The end card; lines left empty in promo.txt are not shown. */
    private void end() throws Exception {
        d.noCaption();
        d.pointer.arrowHidden = true;
        d.pointer.black(1, 350);
        Thread.sleep(400);
        d.level(0);
        d.pointer.title(w("end1"), w("end2"));
        d.pointer.black(0, 600);
        d.pause(2600);
        d.pointer.title(w("end1"), w("end2"), w("end3"), w("end4"), w("end5"), w("end6"));
        Thread.sleep(4500);
    }
}
