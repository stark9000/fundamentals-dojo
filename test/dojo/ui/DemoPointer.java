/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.theme.Palette;
import dojo.theme.Syntax;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * The drawn mouse pointer and the overlays of the recordings (from Flow Lab's AutoPlay): an arrow with a click
 * ring, a title card, a caption and a fade to black. It is the window's glass pane and never takes the mouse.
 */
final class DemoPointer extends JComponent {
    /** Where a caption goes: centred at the bottom, or in the free space right of the bit rows. */
    enum Place { BOTTOM, SIDE }

    volatile Point at = new Point(0, 0);      // in screen coordinates
    volatile boolean arrowHidden;
    private volatile long clickAt, titleAt, captionAt, blackAt, blackMs = 1;
    private volatile String[] title, caption;
    private volatile Place place = Place.BOTTOM;
    private volatile double blackFrom, blackTo;

    DemoPointer() { setOpaque(false); }

    /** Moves to a point like a hand does: a gentle arc, slow at both ends. */
    void glide(Point to, double speed) throws InterruptedException {
        Point from = new Point(at);
        double dist = from.distance(to);
        long ms = (long) ((280 + dist * 0.55) / speed);
        int steps = Math.max(8, (int) (ms / 16));
        double bend = Math.min(60, dist * 0.12) * (from.x < to.x ? 1 : -1);
        double nx = -(to.y - from.y) / Math.max(1, dist), ny = (to.x - from.x) / Math.max(1, dist);
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double e = t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
            double arc = Math.sin(Math.PI * e) * bend;
            at = new Point((int) Math.round(from.x + (to.x - from.x) * e + nx * arc),
                    (int) Math.round(from.y + (to.y - from.y) * e + ny * arc));
            Thread.sleep(16);
        }
        at = new Point(to);
    }

    void click() { clickAt = System.currentTimeMillis(); }

    /** A big centred card: first line large, the rest smaller; a line starting with * is bold blue. No lines = gone. */
    void title(String... lines) {
        boolean showing = title != null;
        List<String> l = new ArrayList<String>();
        for (String s : lines) if (s != null && !s.isEmpty()) l.add(s);
        title = l.isEmpty() ? null : l.toArray(new String[0]);
        if (!showing) titleAt = System.currentTimeMillis();      // adding lines to a card doesn't fade it in again
    }

    void caption(Place where, String big, String small) {
        place = where;
        caption = big == null || big.isEmpty() ? null : new String[] { big, small == null ? "" : small };
        captionAt = System.currentTimeMillis();
    }

    /** Fades the whole screen to black (1) or back (0). */
    void black(double to, long ms) {
        blackFrom = blackLevel();
        blackTo = to;
        blackAt = System.currentTimeMillis();
        blackMs = Math.max(1, ms);
    }

    private double blackLevel() {
        return blackFrom + (blackTo - blackFrom) * Math.min(1, (System.currentTimeMillis() - blackAt) / (double) blackMs);
    }

    @Override public boolean contains(int x, int y) { return false; }

    private static Font font(int style, int size) { return new Font(Syntax.uiFamily(), style, size); }

    private static void alpha(Graphics2D g, double a) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, a))));
    }

    private static List<String> wrap(String text, FontMetrics fm, int w) {
        List<String> out = new ArrayList<String>();
        String line = "";
        for (String word : text.split(" ")) {
            String t = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(t) > w && !line.isEmpty()) {
                out.add(line);
                line = word;
            } else {
                line = t;
            }
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    @Override protected void paintComponent(Graphics g0) {
        if (!isShowing()) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        long now = System.currentTimeMillis();
        String[] c = caption, t = title;
        if (c != null) paintCaption(g, c, (now - captionAt) / 350.0);
        if (!arrowHidden) paintArrow(g, now);
        if (t != null) paintTitle(g, t, (now - titleAt) / 500.0);
        double b = blackLevel();
        if (b > 0.001) {
            alpha(g, b);
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        g.dispose();
    }

    private void paintArrow(Graphics2D g, long now) {
        Point p = new Point(at);
        SwingUtilities.convertPointFromScreen(p, this);
        double ct = (now - clickAt) / 450.0;
        if (ct >= 0 && ct < 1) {
            alpha(g, 0.7 * (1 - ct));
            g.setColor(Palette.ACCENT_HOVER);
            g.setStroke(new BasicStroke(3f));
            double r = 8 + ct * 22;
            g.draw(new Ellipse2D.Double(p.x - r, p.y - r, r * 2, r * 2));
            alpha(g, 1);
        }
        Path2D a = new Path2D.Double();
        a.moveTo(0, 0);
        a.lineTo(0, 21);
        a.lineTo(5, 16.5);
        a.lineTo(8.5, 24.5);
        a.lineTo(12, 23);
        a.lineTo(8.5, 15);
        a.lineTo(15, 15);
        a.closePath();
        Graphics2D h = (Graphics2D) g.create();
        h.translate(p.x + 1.5, p.y + 2);
        h.setColor(new Color(0, 0, 0, 80));
        h.fill(a);
        h.translate(-1.5, -2);
        h.setColor(Color.WHITE);
        h.fill(a);
        h.setColor(new Color(0x1F2328));
        h.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        h.draw(a);
        h.dispose();
    }

    private void paintCaption(Graphics2D g, String[] c, double fade) {
        boolean side = place == Place.SIDE;
        Font bf = font(Font.BOLD, side ? 26 : 30), sf = font(Font.PLAIN, 18);
        FontMetrics bm = g.getFontMetrics(bf), sm = g.getFontMetrics(sf);
        int left = side ? getWidth() / 2 : 60, room = getWidth() - left - (side ? 30 : 60);
        List<String> big = wrap(c[0], bm, room - 56), small = c[1].isEmpty() ? new ArrayList<String>() : wrap(c[1], sm, room - 56);
        int w = 0;
        for (String s : big) w = Math.max(w, bm.stringWidth(s));
        for (String s : small) w = Math.max(w, sm.stringWidth(s));
        w += 56;
        int h = 26 + big.size() * bm.getHeight() + small.size() * (sm.getHeight() + 2) + (small.isEmpty() ? 0 : 4);
        double a = Math.min(1, fade);
        int x = left + (room - w) / 2, y = (side ? 250 - h / 2 : getHeight() - h - 34) + (int) ((1 - a) * 24);
        alpha(g, a);
        g.setColor(new Color(10, 16, 26, 235));
        g.fillRoundRect(x, y, w, h, 18, 18);
        g.setColor(Palette.ACCENT);
        g.fillRoundRect(x, y + h - 4, w, 4, 4, 4);
        y += 11;
        g.setFont(bf);
        g.setColor(Color.WHITE);
        for (String s : big) {
            g.drawString(s, x + (w - bm.stringWidth(s)) / 2, y + bm.getAscent());
            y += bm.getHeight();
        }
        y += 4;
        g.setFont(sf);
        g.setColor(new Color(0xBFD9F2));
        for (String s : small) {
            g.drawString(s, x + (w - sm.stringWidth(s)) / 2, y + sm.getAscent());
            y += sm.getHeight() + 2;
        }
        alpha(g, 1);
    }

    private void paintTitle(Graphics2D g, String[] t, double fade) {
        double a = Math.min(1, fade);
        alpha(g, a * 0.8);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        alpha(g, a);
        int size = 52;
        while (size > 24 && g.getFontMetrics(font(Font.BOLD, size)).stringWidth(t[0]) > getWidth() - 100) size -= 2;
        int total = 0;
        Font[] f = new Font[t.length];
        for (int i = 0; i < t.length; i++) {
            f[i] = i == 0 ? font(Font.BOLD, size) : t[i].startsWith("*") ? font(Font.BOLD, 28) : font(Font.PLAIN, 26);
            total += g.getFontMetrics(f[i]).getHeight() + (i == 0 ? 18 : 8);
        }
        int y = (getHeight() - total) / 2 - (int) ((1 - a) * 20);
        for (int i = 0; i < t.length; i++) {
            boolean accent = i > 0 && t[i].startsWith("*");
            String s = accent ? t[i].substring(1) : t[i];
            FontMetrics m = g.getFontMetrics(f[i]);
            g.setFont(f[i]);
            g.setColor(accent ? new Color(0x7DB4FF) : i == 0 ? Color.WHITE : new Color(0xE6EEF7));
            g.drawString(s, (getWidth() - m.stringWidth(s)) / 2, y + m.getAscent());
            y += m.getHeight() + (i == 0 ? 18 : 8);
        }
        alpha(g, 1);
    }
}
