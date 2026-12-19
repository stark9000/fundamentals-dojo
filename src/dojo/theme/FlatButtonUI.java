/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import java.awt.*;
import java.util.Map;

/**
 * Flat, rounded button renderer used for both JButton and JToggleButton.
 *
 * Two styles:
 *  - toolbar style (button sits in a JToolBar, or has client property
 *    "flat" = true): transparent until hovered, so icon rows look clean.
 *  - normal style (dialog buttons etc.): filled control color with a
 *    1px border; the dialog's default button is filled with the accent.
 *
 * A selected toggle button gets a soft accent fill plus an accent outline,
 * so on/off state is obvious at a glance in the toolbar.
 */
public class FlatButtonUI extends BasicButtonUI {

    private static final int ARC = 8;

    public static ComponentUI createUI(JComponent c) {
        return new FlatButtonUI();
    }

    @Override
    protected void installDefaults(AbstractButton b) {
        super.installDefaults(b);
        LookAndFeel.installProperty(b, "opaque", Boolean.FALSE);
        b.setRolloverEnabled(true);
    }

    private static boolean isFlat(AbstractButton b) {
        return b.getParent() instanceof JToolBar || Boolean.TRUE.equals(b.getClientProperty("flat"));
    }

    private static boolean isDefault(AbstractButton b) {
        return b instanceof JButton && ((JButton) b).isDefaultButton();
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        ButtonModel m = b.getModel();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = c.getWidth(), h = c.getHeight();
        boolean flat = isFlat(b);
        boolean enabled = b.isEnabled();
        boolean pressed = m.isArmed() && m.isPressed();
        boolean hover = m.isRollover();
        boolean selected = m.isSelected();
        boolean def = isDefault(b);

        Color fill = null;
        Color border = null;

        if (selected) {
            fill = hover ? new Color(53, 116, 240, 105) : Palette.ACCENT_SOFT;
            border = Palette.ACCENT;
        } else if (def && enabled) {
            fill = pressed ? Palette.ACCENT_DARK : hover ? Palette.ACCENT_HOVER : Palette.ACCENT;
        } else if (flat) {
            if (enabled && pressed) fill = Palette.BG_PRESSED;
            else if (enabled && hover) fill = Palette.BG_HOVER;
        } else {
            fill = !enabled ? Palette.BG_PANEL : pressed ? Palette.BG_PRESSED : hover ? Palette.BG_HOVER : Palette.BG_CONTROL;
            border = b.isFocusOwner() ? Palette.ACCENT : Palette.BORDER;
        }

        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, ARC, ARC);
        }
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, ARC, ARC);
        }
        g2.dispose();

        super.paint(g, c);
    }

    @Override
    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
        Graphics2D g2 = (Graphics2D) g;
        applyTextHints(g2);
        FontMetrics fm = g2.getFontMetrics(b.getFont());
        Color fg;
        if (!b.isEnabled()) fg = Palette.TEXT_DISABLED;
        else if (isDefault(b)) fg = Color.WHITE;
        else fg = b.getForeground();
        g2.setColor(fg);
        BasicGraphicsUtils.drawStringUnderlineCharAt(g2, text, b.getDisplayedMnemonicIndex(),
                textRect.x + getTextShiftOffset(), textRect.y + fm.getAscent() + getTextShiftOffset());
    }

    @Override
    protected void paintFocus(Graphics g, AbstractButton b, Rectangle viewRect, Rectangle textRect, Rectangle iconRect) {
        // focus is shown by the accent border in paint() instead of a dotted rectangle
    }

    @Override
    protected void paintButtonPressed(Graphics g, AbstractButton b) {
        // pressed state is part of paint()
    }

    /** Uses the desktop's own font smoothing settings when available, plain antialiasing otherwise. */
    static void applyTextHints(Graphics2D g2) {
        Object hints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof Map) {
            g2.addRenderingHints((Map<?, ?>) hints);
        } else {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
    }
}
