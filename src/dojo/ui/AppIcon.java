/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.theme.Palette;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** The app icon: a tile with eight bits that spell "D" (0100 0100), drawn at any size. */
final class AppIcon {
    private AppIcon() {}

    static BufferedImage image(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int arc = size / 4;
        g.setColor(Palette.BG_PANEL);
        g.fillRoundRect(0, 0, size, size, arc, arc);
        double pad = size * 0.12, cell = (size - 2 * pad) / 4;
        for (int bit = 7; bit >= 0; bit--) {
            int col = 3 - bit % 4, row = 1 - bit / 4;
            int x = (int) Math.round(pad + col * cell), y = (int) Math.round(size / 2.0 + (row - 1) * cell * 1.6);
            int w = Math.max(2, (int) Math.round(cell * 0.82)), h = Math.max(3, (int) Math.round(cell * 1.35));
            g.setColor(('D' >> bit & 1) != 0 ? new Color(0x35b5cc) : new Color(0x5A5E66));
            g.fillRoundRect(x, y, w, h, Math.max(1, size / 16), Math.max(1, size / 16));
        }
        g.dispose();
        return img;
    }

    static List<Image> all() {
        List<Image> l = new ArrayList<Image>();
        for (int s : new int[] { 16, 24, 32, 48, 64, 128 }) l.add(image(s));
        return l;
    }
}
