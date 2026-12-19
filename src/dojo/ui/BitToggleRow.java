/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

/** A row of clickable bit cells (MSB on the left). Can outline bits that differ from a comparison value. */
public class BitToggleRow extends JComponent {
    private static final int GAP = 4, NIBBLE_GAP = 10, H = 32, LABEL_H = 13, PAD = 4;

    private int bits = 8;
    private int cell = 34;
    private int value;
    private boolean editable;
    private Integer compare;
    private final List<ChangeListener> listeners = new ArrayList<ChangeListener>();

    public BitToggleRow() {
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (!editable) return;
                for (int pos = 0; pos < bits; pos++) {
                    int x = cellX(pos);
                    if (e.getX() >= x && e.getX() < x + cell && e.getY() <= H + 2) {
                        value ^= 1 << (bits - 1 - pos);
                        repaint();
                        fire();
                        return;
                    }
                }
            }
        });
    }

    public void setBits(int bits) {
        this.bits = bits;
        cell = bits > 8 ? 30 : 34;
        value &= mask();
        revalidate();
        repaint();
    }

    private int mask() { return bits >= 32 ? -1 : (1 << bits) - 1; }

    public int getValue() { return value; }

    public void setValue(int v) {
        value = v & mask();
        repaint();
    }

    public void setEditable(boolean b) {
        editable = b;
        setCursor(b ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    /** Bits that differ from this value get a red outline; null turns the comparison off. */
    public void setCompare(Integer c) {
        compare = c;
        repaint();
    }

    public void addChangeListener(ChangeListener l) { listeners.add(l); }

    private void fire() {
        ChangeEvent ev = new ChangeEvent(this);
        for (ChangeListener l : listeners) l.stateChanged(ev);
    }

    private int cellX(int pos) { return PAD + pos * (cell + GAP) + (pos / 4) * NIBBLE_GAP; }

    @Override public Dimension getPreferredSize() {
        return new Dimension(cellX(bits - 1) + cell + PAD, H + LABEL_H + PAD);
    }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int pos = 0; pos < bits; pos++) {
            int idx = bits - 1 - pos;
            boolean on = ((value >> idx) & 1) != 0;
            boolean diff = compare != null && (((compare ^ value) >> idx) & 1) != 0;
            int x = cellX(pos), y = 2;
            g.setColor(on ? Theme.BIT_ON : Theme.BIT_OFF);
            g.fillRoundRect(x, y, cell, H, 8, 8);
            g.setStroke(new BasicStroke(diff ? 3f : 1f));
            g.setColor(diff ? Theme.BAD : Theme.BORDER);
            g.drawRoundRect(x, y, cell, H, 8, 8);
            g.setFont(Theme.MONO);
            g.setColor(on ? Color.WHITE : Theme.DIM);
            Theme.centered(g, on ? "1" : "0", x, y, cell, H);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.DIM);
            Theme.centered(g, "b" + idx, x, y + H, cell, LABEL_H);
        }
        g.dispose();
    }
}
