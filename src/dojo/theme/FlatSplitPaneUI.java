/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.JComponent;
import javax.swing.JSplitPane;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Split pane with a flat divider: a thin line plus a small grip in the middle, so every
 * resizable boundary looks (and can be found) the same. The grip lights up under the mouse.
 */
public class FlatSplitPaneUI extends BasicSplitPaneUI {

    public static ComponentUI createUI(JComponent c) {
        return new FlatSplitPaneUI();
    }

    @Override
    public BasicSplitPaneDivider createDefaultDivider() {
        return new Divider(this);
    }

    private static final class Divider extends BasicSplitPaneDivider {
        private boolean hover;

        Divider(BasicSplitPaneUI ui) {
            super(ui);
            setBorder(null);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }

        @Override
        public void paint(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            int w = getWidth();
            int h = getHeight();
            g.setColor(Palette.BG_WINDOW);
            g.fillRect(0, 0, w, h);
            boolean vertical = splitPane.getOrientation() == JSplitPane.VERTICAL_SPLIT;
            g.setColor(Palette.BORDER);
            if (vertical) {
                g.drawLine(0, h / 2, w, h / 2);
            } else {
                g.drawLine(w / 2, 0, w / 2, h);
            }
            // grip: three dots across the middle
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(hover ? Palette.ACCENT_HOVER : new Color(0x6F737A));
            for (int i = -1; i <= 1; i++) {
                int cx = vertical ? w / 2 + i * 6 : w / 2;
                int cy = vertical ? h / 2 : h / 2 + i * 6;
                g.fillOval(cx - 1, cy - 1, 3, 3);
            }
            g.dispose();
        }
    }
}
