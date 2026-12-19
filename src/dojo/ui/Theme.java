/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.theme.Palette;
import dojo.theme.Syntax;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.border.Border;

/** The labs' colours (all on top of {@link Palette}), fonts and small component helpers. */
public final class Theme {
    public static final Color BIT_ON = new Color(0x1f8a9e);
    public static final Color BIT_OFF = Palette.BG_CONTROL;
    public static final Color BORDER = Palette.BORDER;
    public static final Color DIM = Palette.TEXT_DIM;
    public static final Color TEXT = Palette.TEXT;
    public static final Color GOOD = Palette.SUCCESS;
    public static final Color BAD = Palette.ERROR;
    public static final Color WARN = Palette.WARN;
    public static final Color ACCENT = Syntax.LINK;
    public static final Color PAD_FILL = new Color(0x3a2a2c), PAD_HATCH = new Color(0x8a4a4a);
    public static final Color[] FIELD_COLORS = {
        new Color(0x2f5580), new Color(0x3a6b41), new Color(0x7d5a2b), new Color(0x654a7d),
        new Color(0x2a6970), new Color(0x65692f), new Color(0x6b544b), new Color(0x7d4837)
    };

    public static final Font MONO = Syntax.mono(Font.BOLD, 16);
    public static final Font MONO_SMALL = Syntax.mono(Font.PLAIN, 13);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 10);

    private Theme() {}

    /** Gives a component a font that follows the text-size setting, and Ctrl + mouse wheel zoom. */
    public static <T extends JComponent> T zoom(final T c, final boolean mono, final int style, final int size) {
        Runnable r = new Runnable() {
            @Override public void run() {
                c.setFont(mono ? Syntax.mono(style, Syntax.size(size)) : new Font(Syntax.uiFamily(), style, Syntax.size(size)));
                c.revalidate();
            }
        };
        r.run();
        Syntax.onSizeChange(r);
        Syntax.ctrlWheelZoom(c);
        return c;
    }

    public static JLabel title(String text) { return zoom(new JLabel(text), false, Font.BOLD, 17); }

    /** Read-only text that wraps instead of being cut off; for stories, tasks and feedback. */
    public static JTextArea message(int rows) {
        JTextArea a = new JTextArea(rows, 30);
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(false);
        a.setBorder(null);
        return zoom(a, false, Font.PLAIN, 14);
    }

    /** Read-only report in the code font. */
    public static JTextArea report() {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setBackground(Palette.BG_WINDOW);
        a.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return zoom(a, true, Font.PLAIN, 13);
    }

    /** Read-only highlighted C code. */
    public static JTextPane code(int size) {
        JTextPane p = Syntax.codePane(size);
        p.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return zoom(p, true, Font.PLAIN, size);
    }

    public static Border outline() { return BorderFactory.createLineBorder(Palette.BORDER); }

    public static void say(JTextArea a, String text, Color c) {
        a.setText(text);
        a.setForeground(c);
    }

    /** Narrower button for rows where space is tight. */
    public static JButton compact(JButton b) {
        b.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        return b;
    }

    /** Draws text centred inside the given rectangle. */
    public static void centered(Graphics2D g, String s, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, x + (w - fm.stringWidth(s)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
    }
}
