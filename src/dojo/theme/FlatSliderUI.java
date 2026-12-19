/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;

/** Slider with a thin rounded track, accent-filled progress and a round thumb. */
public class FlatSliderUI extends BasicSliderUI {

    public FlatSliderUI(JSlider slider) {
        super(slider);
    }

    public static ComponentUI createUI(JComponent c) {
        return new FlatSliderUI((JSlider) c);
    }

    @Override
    protected Dimension getThumbSize() {
        return new Dimension(16, 16);
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FlatButtonUI.applyTextHints(g2);
        super.paint(g2, c);
        g2.dispose();
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        int thick = 4;
        if (slider.getOrientation() == SwingConstants.HORIZONTAL) {
            int cy = trackRect.y + trackRect.height / 2 - thick / 2;
            g2.setColor(Palette.BG_HOVER);
            g2.fillRoundRect(trackRect.x, cy, trackRect.width, thick, thick, thick);
            int fillTo = thumbRect.x + thumbRect.width / 2;
            g2.setColor(slider.isEnabled() ? Palette.ACCENT : Palette.TEXT_DISABLED);
            g2.fillRoundRect(trackRect.x, cy, Math.max(thick, fillTo - trackRect.x), thick, thick, thick);
        } else {
            int cx = trackRect.x + trackRect.width / 2 - thick / 2;
            g2.setColor(Palette.BG_HOVER);
            g2.fillRoundRect(cx, trackRect.y, thick, trackRect.height, thick, thick);
            int fillFrom = thumbRect.y + thumbRect.height / 2;
            g2.setColor(slider.isEnabled() ? Palette.ACCENT : Palette.TEXT_DISABLED);
            int bottom = trackRect.y + trackRect.height;
            g2.fillRoundRect(cx, fillFrom, thick, Math.max(thick, bottom - fillFrom), thick, thick);
        }
    }

    @Override
    public void paintThumb(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        Rectangle r = thumbRect;
        int d = Math.min(r.width, r.height) - 2;
        int x = r.x + (r.width - d) / 2, y = r.y + (r.height - d) / 2;
        g2.setColor(slider.isEnabled() ? Palette.TEXT : Palette.TEXT_DISABLED);
        g2.fillOval(x, y, d, d);
        g2.setColor(slider.isEnabled() ? Palette.ACCENT : Palette.BORDER);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(x + 1, y + 1, d - 2, d - 2);
    }

    @Override
    public void paintFocus(Graphics g) {
        // no dotted focus rectangle
    }
}
