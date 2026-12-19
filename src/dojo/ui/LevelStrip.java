/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.Progress;
import dojo.theme.Palette;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;

/** Level picker: one small numbered tile per level. Green = solved, half green = solved with a hint. */
public class LevelStrip extends JComponent {
    private static final int W = 24, H = 24, GAP = 3;

    private final Progress progress;
    private final String word, halfText;
    private final String[] ids, titles;
    private int current, hover = -1;

    /**
     * @param word     what a tile is called: "Level", "Trap"
     * @param halfText tooltip for a half green tile
     */
    public LevelStrip(Progress progress, String word, String halfText, String[] ids, String[] titles, final IntConsumer onPick) {
        this.progress = progress;
        this.word = word;
        this.halfText = halfText;
        this.ids = ids;
        this.titles = titles;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { if (at(e) >= 0) onPick.accept(at(e)); }
            @Override public void mouseMoved(MouseEvent e) { hover = at(e); repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setCurrent(int level) {
        current = level;
        repaint();
    }

    private int at(MouseEvent e) {
        int i = e.getX() / (W + GAP);
        return e.getX() >= 0 && i < ids.length && e.getX() % (W + GAP) < W ? i : -1;
    }

    @Override public Dimension getPreferredSize() { return new Dimension(ids.length * (W + GAP) - GAP + 1, H + 1); }
    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override public String getToolTipText(MouseEvent e) {
        int i = at(e);
        if (i < 0) return null;
        int state = progress.level(ids[i]);
        return word + " " + (i + 1) + ": " + titles[i] + (state == Progress.CLEAN ? " (solved)" : state == Progress.WITH_HINT ? " (" + halfText + ")" : "");
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(getFont() == null ? Theme.SMALL : getFont().deriveFont(Font.BOLD, 11f));
        Color done = new Color(0x3a6b41);
        for (int i = 0; i < ids.length; i++) {
            int x = i * (W + GAP), state = progress.level(ids[i]);
            g.setColor(state == Progress.CLEAN ? done : i == hover ? Palette.BG_HOVER : Palette.BG_CONTROL);
            g.fillRoundRect(x, 0, W, H, 6, 6);
            if (state == Progress.WITH_HINT) {
                g.setColor(done);
                g.fillRoundRect(x, H / 2, W, H - H / 2, 6, 6);
                g.fillRect(x, H / 2, W, 5);
            }
            g.setColor(i == current ? Palette.ACCENT_HOVER : Palette.BORDER);
            g.drawRoundRect(x, 0, W, H, 6, 6);
            if (i == current) g.drawRoundRect(x + 1, 1, W - 2, H - 2, 5, 5);
            g.setColor(state != Progress.OPEN || i == current ? Color.WHITE : Theme.DIM);
            Theme.centered(g, String.valueOf(i + 1), x, 0, W, H);
        }
        g.dispose();
    }
}
