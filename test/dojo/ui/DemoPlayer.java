/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.PropsFile;
import dojo.theme.DarkTheme;
import dojo.theme.Syntax;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.JTextComponent;

/**
 * Plays the app by itself, full screen, for screen recordings: moves the drawn pointer, clicks, types.
 * Runs on the main thread; everything that touches Swing goes through {@link #ui}. Your own progress and
 * settings are never read or changed.
 */
class DemoPlayer {
    final MainFrame fr;
    final DemoPointer pointer = new DemoPointer();
    final double speed;

    /** Opens the app full screen. Must be called from the main thread. */
    DemoPlayer(double speed, final boolean largeText) throws Exception {
        this.speed = speed;
        PropsFile.useMemoryOnly();
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        final MainFrame[] f = new MainFrame[1];
        ui(new Runnable() {
            @Override public void run() {
                DarkTheme.install();
                f[0] = new MainFrame();
                if (largeText) {
                    Syntax.changeSize(1);
                    Syntax.changeSize(1);
                }
                f[0].setUndecorated(true);
                f[0].setBounds(f[0].getGraphicsConfiguration().getBounds());     // the whole screen, taskbar included
                f[0].setGlassPane(pointer);
                pointer.setVisible(true);
                pointer.black(1, 1);
                f[0].getRootPane().registerKeyboardAction(e -> System.exit(0), KeyStroke.getKeyStroke("ESCAPE"),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
                f[0].setVisible(true);
                BufferedImage blank = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                hideCursor(f[0], f[0].getToolkit().createCustomCursor(blank, new Point(0, 0), "none"));
                new Timer(16, e -> pointer.repaint()).start();      // smooth pointer, fades and slides
            }
        });
        fr = f[0];
        Thread.sleep(900);
        pointer.at = screen(fr.getContentPane(), null);
    }

    private static void hideCursor(Component c, Cursor none) {
        c.setCursor(none);
        if (c instanceof Container) for (Component k : ((Container) c).getComponents()) hideCursor(k, none);
    }

    static void ui(Runnable r) throws Exception {
        try {
            SwingUtilities.invokeAndWait(r);
        } catch (InvocationTargetException e) {
            throw new Exception("demo step failed", e.getCause());
        }
    }

    void pause(long ms) throws InterruptedException { Thread.sleep(Math.max(1, (long) (ms / speed))); }

    /** Long enough to read the text, within limits. */
    void read(String text, int min, int max) throws InterruptedException {
        pause(Math.max(min, Math.min(max, text.length() * 48)));
    }

    /** A component's centre, or a point inside it, on the screen. */
    Point screen(final Component c, final Point inside) throws Exception {
        final Point[] out = new Point[1];
        ui(new Runnable() {
            @Override public void run() {
                Point p = inside != null ? new Point(inside) : new Point(c.getWidth() / 2, c.getHeight() / 2);
                SwingUtilities.convertPointToScreen(p, c);
                out[0] = p;
            }
        });
        return out[0];
    }

    void glideTo(Component c, Point inside) throws Exception { pointer.glide(screen(c, inside), speed); }

    void press(final AbstractButton b) throws Exception {
        glideTo(b, null);
        pause(200);
        pointer.click();
        ui(new Runnable() {
            @Override public void run() { b.doClick(); }
        });
        pause(250);
    }

    /** Clicks a button found by its text inside a container. */
    void press(Container in, String text) throws Exception {
        AbstractButton b = button(in, text);
        if (b == null) throw new IllegalStateException("no button \"" + text + "\"");
        press(b);
    }

    /** Clicks at a point of a component that handles the mouse itself (bit rows, the level strip). */
    void clickAt(final Component c, final Point p) throws Exception {
        glideTo(c, p);
        pause(150);
        pointer.click();
        ui(new Runnable() {
            @Override public void run() {
                c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), 0, p.x, p.y, 1, false, MouseEvent.BUTTON1));
            }
        });
        pause(250);
    }

    void tab(final JTabbedPane tabs, final int i) throws Exception {
        if (tabs.getSelectedIndex() == i) return;
        Rectangle r = tabs.getBoundsAt(i);
        glideTo(tabs, new Point(r.x + r.width / 2, r.y + r.height / 2));
        pause(150);
        pointer.click();
        ui(new Runnable() {
            @Override public void run() { tabs.setSelectedIndex(i); }
        });
        pause(400);
    }

    /** Opens a main tab and, if sub is not negative, one of its sub-tabs. */
    void openTab(int main, int sub) throws Exception {
        noCaption();
        tab(fr.tabs, main);
        if (sub >= 0) tab(main == 2 ? fr.fixed.tabs : fr.bytes.tabs, sub);
    }

    /** Types text into a field letter by letter, replacing what was there. */
    void type(final JTextComponent field, String text, long perKey) throws Exception {
        glideTo(field, new Point(Math.min(60, field.getWidth() / 2), field.getHeight() / 2));
        pointer.click();
        ui(new Runnable() {
            @Override public void run() {
                field.requestFocusInWindow();
                field.setText("");
            }
        });
        pause(250);
        for (final char ch : text.toCharArray()) {
            ui(new Runnable() {
                @Override public void run() {
                    field.setCaretPosition(field.getDocument().getLength());
                    field.replaceSelection(String.valueOf(ch));
                }
            });
            pause(ch == ' ' ? perKey * 2 : perKey);
        }
    }

    /** Scrolls the page around a component slowly to the bottom; returns at once if everything is visible. */
    void scrollDown(final JComponent c, long ms) throws Exception {
        final JScrollPane sp = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, c);
        final int[] max = new int[1];
        ui(new Runnable() {
            @Override public void run() { max[0] = sp.getVerticalScrollBar().getMaximum() - sp.getVerticalScrollBar().getVisibleAmount(); }
        });
        int steps = (int) Math.max(1, ms / speed / 30);
        for (int i = 1; max[0] > 0 && i <= steps; i++) {
            final int v = max[0] * i / steps;
            ui(new Runnable() {
                @Override public void run() { sp.getVerticalScrollBar().setValue(v); }
            });
            Thread.sleep(30);
        }
    }

    void sideCaption(String big, String small) { pointer.caption(DemoPointer.Place.SIDE, big, small); }
    void caption(String big, String small) { pointer.caption(DemoPointer.Place.BOTTOM, big, small); }
    void noCaption() { pointer.caption(DemoPointer.Place.BOTTOM, null, null); }

    static AbstractButton button(Container c, String text) {
        for (Component k : c.getComponents()) {
            if (k instanceof AbstractButton && text.equals(((AbstractButton) k).getText())) return (AbstractButton) k;
            if (k instanceof Container) {
                AbstractButton b = button((Container) k, text);
                if (b != null) return b;
            }
        }
        return null;
    }

    static <T extends Component> T find(Container c, Class<T> type) {
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) return type.cast(k);
            if (k instanceof Container) {
                T t = find((Container) k, type);
                if (t != null) return t;
            }
        }
        return null;
    }

    // ---- scenes used by both recordings ----

    /** Jumps to a level without a visible click. */
    void level(final int i) throws Exception {
        ui(new Runnable() {
            @Override public void run() { fr.openLab("bit:" + (i + 1)); }
        });
    }

    /** Picks a preset of the drift demo. */
    void driftPreset(final int i) throws Exception { choose(find(fr.fixed, DriftPanel.class).presets, i); }

    void choose(final javax.swing.JComboBox<?> box, final int i) throws Exception {
        glideTo(box, null);
        pause(150);
        pointer.click();
        ui(new Runnable() {
            @Override public void run() { box.setSelectedIndex(i); }
        });
        pause(300);
    }

    /** Steps a spinner to a value, one click at a time. */
    void spin(final javax.swing.JSpinner s, int to) throws Exception {
        glideTo(s, new Point(s.getWidth() - 8, s.getHeight() / 2));
        while ((Integer) s.getValue() != to) {
            final boolean up = (Integer) s.getValue() < to;
            pointer.click();
            ui(new Runnable() {
                @Override public void run() { s.setValue(up ? s.getNextValue() : s.getPreviousValue()); }
            });
            pause(170);
        }
    }

    /** Answers the current quiz question correctly. */
    void answerQuiz() throws Exception {
        LayoutQuizPanel q = find(fr.bytes, LayoutQuizPanel.class);
        pause(2600);
        type(q.answerField, q.q.radix == 16 ? String.format("%02X", q.q.answer) : Long.toString(q.q.answer), 160);
        press(q.checkBtn);
    }
}
