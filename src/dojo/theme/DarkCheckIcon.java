/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.plaf.UIResource;
import java.awt.*;
import java.io.Serializable;

/** Rounded checkbox: hollow when off, accent-filled with a white tick when on. */
public class DarkCheckIcon implements Icon, UIResource, Serializable {

    private static final int SIZE = 16;

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        ButtonModel m = (c instanceof AbstractButton) ? ((AbstractButton) c).getModel() : null;
        boolean selected = m != null && m.isSelected();
        boolean enabled = m == null || m.isEnabled();
        boolean hover = m != null && m.isRollover();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int bx = x + 1, by = y + 1, s = SIZE - 2;

        if (selected) {
            g2.setColor(enabled ? Palette.ACCENT : Palette.TEXT_DISABLED);
            g2.fillRoundRect(bx, by, s, s, 5, 5);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{bx + 3, bx + 6, bx + 11}, new int[]{by + 7, by + 10, by + 4}, 3);
        } else {
            g2.setColor(Palette.BG_CONTROL);
            g2.fillRoundRect(bx, by, s, s, 5, 5);
            g2.setColor(!enabled ? Palette.BG_HOVER : hover ? Palette.ACCENT : Palette.BORDER);
            g2.drawRoundRect(bx, by, s - 1, s - 1, 5, 5);
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }
}
