/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.layout.ByteOrderUtil;
import dojo.layout.StructLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;

/**
 * Draws a struct (or a few raw bytes) as a grid of memory cells, padding hatched in red. A byte that holds
 * bitfields is divided into its bits, bit 7 on the left. Hovering shows the full name and place.
 */
public class MemoryMapView extends JComponent {
    private static final int BPR = 8, CW = 58, CH = 44, GAP = 3, PAD = 6;

    private StructLayout struct;
    private byte[] bytes;
    private String[] captions;

    public MemoryMapView() { ToolTipManager.sharedInstance().registerComponent(this); }

    public void setStruct(StructLayout s) {
        this.struct = s;
        revalidate();
        repaint();
    }

    /** Optional concrete byte values; when set, cells show hex instead of field names. */
    public void setBytes(byte[] b) {
        this.bytes = b;
        repaint();
    }

    public void setCaptions(String[] c) {
        this.captions = c;
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        int size = struct == null ? 0 : struct.size();
        int cols = Math.max(4, Math.min(size, BPR));
        int rows = Math.max(1, (size + BPR - 1) / BPR);
        return new Dimension(PAD * 2 + cols * (CW + GAP), PAD * 2 + rows * (CH + GAP));
    }

    private static int cellX(int idx) { return PAD + (idx % BPR) * (CW + GAP); }
    private static int cellY(int idx) { return PAD + (idx / BPR) * (CH + GAP); }

    /** Left edge of a bit inside a byte cell; bit -1 gives the right edge of the cell. */
    private static int bitX(int cell, int bit) { return cell + (7 - bit) * CW / 8; }

    @Override public String getToolTipText(MouseEvent e) {
        if (struct == null) return null;
        int col = (e.getX() - PAD) / (CW + GAP), row = (e.getY() - PAD) / (CH + GAP), idx = row * BPR + col;
        if (e.getX() < PAD || e.getY() < PAD || col >= BPR || idx >= struct.size()) return null;
        int bit = idx * 8 + Math.max(0, Math.min(7, 7 - (e.getX() - cellX(idx)) * 8 / CW));
        for (StructLayout.Slot s : struct.slots()) {
            if (bit < s.bit || bit >= s.bit + s.length) continue;
            String name = s.isPadding() ? "padding" : s.name;
            if (s.wholeBytes()) return name + ": byte +" + s.bit / 8 + (s.length > 8 ? " to +" + ((s.bit + s.length) / 8 - 1) : "");
            int last = s.bit + s.length - 1;
            return name + ": " + s.length + (s.length == 1 ? " bit" : " bits") + ", from byte +" + s.bit / 8 + " bit " + s.bit % 8
                    + (s.length > 1 ? " to byte +" + last / 8 + " bit " + last % 8 : "");
        }
        return null;
    }

    private static void hatch(Graphics2D g, int x, int y, int w) {
        g.setColor(Theme.PAD_FILL);
        g.fillRect(x, y, w, CH);
        g.setColor(Theme.PAD_HATCH);
        Shape old = g.getClip();
        g.clipRect(x, y, w, CH);
        for (int k = -CH; k < w; k += 8) g.drawLine(x + k, y + CH, x + k + CH, y);
        g.setClip(old);
    }

    /** The longest form of the name that fits: "pos[0].buf[2]", "buf[2]", "[2]", or the first letters. */
    private static String shorten(String s, FontMetrics fm, int w) {
        String tail = s.substring(s.lastIndexOf('.') + 1);
        String[] forms = { s, tail, tail.indexOf('[') > 0 ? tail.substring(tail.indexOf('[')) : tail };
        for (String f : forms) if (fm.stringWidth(f) <= w) return f;
        s = tail;
        while (s.length() > 1 && fm.stringWidth(s) > w) s = s.substring(0, s.length() - 1);
        return fm.stringWidth(s) > w ? "" : s;
    }

    @Override protected void paintComponent(Graphics g0) {
        if (struct == null) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1f));
        Font bitFont = Theme.MONO_SMALL.deriveFont(11f);
        // pass 1: backgrounds, padding, names of bitfields
        for (StructLayout.Slot s : struct.slots()) {
            Color fill = s.isPadding() ? null : Theme.FIELD_COLORS[s.field % Theme.FIELD_COLORS.length];
            for (int idx = s.bit / 8; idx * 8 < s.bit + s.length; idx++) {
                int low = Math.max(0, s.bit - idx * 8), high = Math.min(7, s.bit + s.length - 1 - idx * 8);
                int x = bitX(cellX(idx), high), w = bitX(cellX(idx), low - 1) - x, y = cellY(idx);
                if (fill == null) {
                    hatch(g, x, y, w);
                    if (high - low == 7) {
                        g.setFont(Theme.MONO_SMALL);
                        g.setColor(Theme.BAD);
                        Theme.centered(g, "pad", x, y, w, CH);
                    }
                } else {
                    g.setColor(fill);
                    g.fillRect(x, y, w, CH);
                }
                if (!s.wholeBytes()) {
                    g.setColor(Theme.BORDER);
                    g.drawRect(x, y, w, CH);
                    if (fill != null) {
                        g.setFont(bitFont);
                        g.setColor(Color.WHITE);
                        Theme.centered(g, shorten(s.name, g.getFontMetrics(), w - 2), x, y + 6, w, CH - 6);
                    }
                }
            }
        }
        // pass 2: byte borders, offsets, hex values
        for (int idx = 0; idx < struct.size(); idx++) {
            int x = cellX(idx), y = cellY(idx);
            g.setColor(Theme.BORDER);
            g.drawRect(x, y, CW, CH);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.TEXT);
            g.drawString("+" + idx, x + 3, y + 11);
            if (bytes != null && idx < bytes.length) {
                g.setFont(Theme.MONO);
                g.setColor(Color.WHITE);
                Theme.centered(g, ByteOrderUtil.hexByte(bytes[idx]), x, y, CW, CH);
            }
            if (captions != null && idx < captions.length && captions[idx].length() > 0) {
                g.setFont(Theme.SMALL);
                g.setColor(Color.WHITE);
                Theme.centered(g, captions[idx], x, y + CH - 14, CW, 12);
            }
        }
        // pass 3: names across the width of each whole-byte value (only when no concrete bytes are shown)
        for (StructLayout.Slot s : struct.slots()) {
            if (bytes != null || s.isPadding() || !s.wholeBytes()) continue;
            int first = s.bit / 8, n = s.length / 8, left = Math.min(n, BPR - first % BPR);
            if (n - left > left) {              // more of it on the next row: write the name there
                first += left;
                left = Math.min(n - left, BPR);
            }
            g.setFont(Theme.MONO_SMALL);
            int x = cellX(first), y = cellY(first), w = left * (CW + GAP) - GAP;
            if (g.getFontMetrics().stringWidth(s.name) > w - 4) g.setFont(bitFont);
            FontMetrics fm = g.getFontMetrics();
            String name = shorten(s.name, fm, w - 4);
            // a patch of the field's colour keeps the cell borders from running through the name
            int tw = fm.stringWidth(name);
            g.setColor(Theme.FIELD_COLORS[s.field % Theme.FIELD_COLORS.length]);
            g.fillRect(x + (w - tw) / 2 - 2, y + (CH - fm.getHeight()) / 2 + 2, tw + 4, fm.getHeight());
            g.setColor(Color.WHITE);
            Theme.centered(g, name, x, y + 2, w, CH);
        }
        g.dispose();
    }
}
