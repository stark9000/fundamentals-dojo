/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.bits.CProgram;
import dojo.theme.Palette;
import dojo.theme.Syntax;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Collections;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;

/**
 * Shows how C works out an expression: one line per operation with the code, its bits and a short
 * explanation. Bits that an operation changed get an outline.
 */
public class StepsView extends JComponent {
    /** For {@link #show}: no bits are dimmed, and values are also shown in decimal. */
    public static final int ALL_BITS = 64;
    private static final int PAD = 10, NIBBLE = 5;

    private List<CProgram.Step> steps = Collections.emptyList();
    private int mainBits = 8;
    private String emptyText = "";

    public StepsView() {
        ToolTipManager.sharedInstance().registerComponent(this);
        Syntax.ctrlWheelZoom(this);
        Syntax.onSizeChange(new Runnable() {
            @Override public void run() { revalidate(); repaint(); }
        });
    }

    /** @param mainBits width of the puzzle variable; higher bits are drawn dimmed */
    public void show(List<CProgram.Step> steps, int mainBits, String emptyText) {
        this.steps = steps;
        this.mainBits = mainBits;
        this.emptyText = emptyText;
        revalidate();
        repaint();
    }

    private int columns() {
        int n = mainBits == ALL_BITS ? 16 : mainBits;
        for (CProgram.Step s : steps) if (!s.real) n = Math.max(n, s.bits);
        return n;
    }

    private Font codeFont() { return Syntax.mono(Font.PLAIN, Syntax.size(13)); }
    private int rowHeight() { return Syntax.size(22); }
    private int cell() { return columns() > 16 ? Syntax.size(11) : Syntax.size(16); }
    private int bitsWidth() { int n = columns(); return n * cell() + (n / 4 - 1) * NIBBLE; }

    private Font textFont() { return new Font(Syntax.uiFamily(), Font.PLAIN, Syntax.size(12)); }

    private String number(CProgram.Step s) {
        if (s.real) return new BigDecimal(s.number).round(new MathContext(s.bits == 32 ? 9 : 17)).stripTrailingZeros().toPlainString();
        if (mainBits == ALL_BITS) return s.value + "  (0x" + String.format("%0" + s.bits / 4 + "X", s.value & ((1L << s.bits) - 1)) + ")";
        return String.format("0x%0" + s.bits / 4 + "X", s.value & ((1L << s.bits) - 1)) + (s.value < 0 ? " (" + s.value + ")" : "");
    }

    private int numberWidth() {
        FontMetrics fm = getFontMetrics(codeFont());
        int w = 0;
        for (CProgram.Step s : steps) w = Math.max(w, fm.stringWidth(number(s)));
        return w;
    }

    private int codeWidth() {
        FontMetrics fm = getFontMetrics(codeFont());
        int w = 80;
        for (CProgram.Step s : steps) w = Math.max(w, fm.stringWidth(s.code));
        return Math.min(w, Syntax.size(300));
    }

    @Override public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(textFont());
        int notes = 0;
        for (CProgram.Step s : steps) if (s.note() != null) notes = Math.max(notes, fm.stringWidth(s.note()));
        return new Dimension(PAD + codeWidth() + 16 + bitsWidth() + 12 + numberWidth() + 14 + notes + 6, PAD + Math.max(1, steps.size()) * rowHeight() + 4);
    }

    @Override public String getToolTipText(MouseEvent e) {
        int i = (e.getY() - PAD / 2) / rowHeight();
        if (i < 0 || i >= steps.size()) return null;
        CProgram.Step s = steps.get(i);
        return s.note() == null ? s.code : s.code + "   -   " + s.note();
    }

    private static String fit(String s, FontMetrics fm, int w) {
        if (fm.stringWidth(s) <= w) return s;
        while (s.length() > 1 && fm.stringWidth(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Font code = codeFont(), bitFont = Syntax.mono(Font.BOLD, Syntax.size(columns() > 16 ? 11 : 13));
        Font text = textFont();
        int rh = rowHeight(), cw = cell(), ch = rh - 4, codeW = codeWidth(), cols = columns(), numW = numberWidth();
        if (steps.isEmpty()) {
            g.setFont(text);
            g.setColor(Theme.DIM);
            g.drawString(emptyText, PAD, PAD / 2 + g.getFontMetrics().getAscent() + 3);
            g.dispose();
            return;
        }
        for (int row = 0; row < steps.size(); row++) {
            CProgram.Step s = steps.get(row);
            int y = PAD / 2 + row * rh;
            FontMetrics fm = g.getFontMetrics(code);
            int base = y + (ch - fm.getHeight()) / 2 + fm.getAscent();
            // code, coloured like in the editor; inputs are a little dimmer
            g.setFont(code);
            int x = PAD;
            for (Syntax.Token t : Syntax.tokens(fit(s.code, fm, codeW))) {
                g.setColor(Syntax.color(t.kind));
                g.drawString(t.text, x, base);
                x += fm.stringWidth(t.text);
            }
            // bits, right-aligned so that b0 always sits in the same column
            x = PAD + codeW + 16;
            g.setFont(bitFont);
            for (int b = cols - 1; b >= 0 && !s.real; b--) {
                int bx = x + (cols - 1 - b) * cw + (cols - 1 - b) / 4 * NIBBLE;
                if (b >= s.bits) continue;
                boolean on = ((s.value >> b) & 1) != 0, high = b >= mainBits;
                g.setColor(on ? high ? mix(Theme.BIT_ON) : Theme.BIT_ON : high ? Palette.BG_WINDOW : Theme.BIT_OFF);
                g.fillRect(bx, y, cw - 1, ch);
                if (((s.changed >> b) & 1) != 0 && !high) {
                    g.setColor(Theme.WARN);
                    g.drawRect(bx, y, cw - 2, ch - 1);
                }
                g.setColor(high ? Palette.TEXT_DISABLED : on ? Color.WHITE : Theme.DIM);
                Theme.centered(g, on ? "1" : "0", bx, y, cw - 1, ch);
            }
            x += bitsWidth() + 12;
            g.setFont(code);
            g.setColor(Theme.TEXT);
            g.drawString(number(s), x, base);
            x += numW + 14;
            if (s.note() != null) {
                g.setFont(text);
                g.setColor(Theme.DIM);
                g.drawString(fit(s.note(), g.getFontMetrics(), Math.max(20, getWidth() - x - 4)), x, base);
            }
        }
        g.dispose();
    }

    private static Color mix(Color c) {
        Color w = Palette.BG_WINDOW;
        return new Color((c.getRed() + w.getRed() * 2) / 3, (c.getGreen() + w.getGreen() * 2) / 3, (c.getBlue() + w.getBlue() * 2) / 3);
    }
}
