/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import java.util.function.IntSupplier;
import javax.swing.JSplitPane;

/**
 * Remembers where the user leaves each divider (as a share of the pane), between runs.
 * The first time a pane is shown it gets the saved position, or the default.
 */
public final class Splits {

    public static final int DIVIDER = 7;
    private static final String PREFIX = "split.";

    private static final java.util.List<Object[]> ALL = new java.util.ArrayList<>();
    private static final java.util.Map<JSplitPane, boolean[]> TOUCHED = new java.util.WeakHashMap<>();

    private Splits() {
    }

    /** Standard look plus a remembered position. def gives the default location in pixels. */
    public static JSplitPane remember(JSplitPane sp, String key, IntSupplier def) {
        sp.setDividerSize(DIVIDER);
        sp.setBorder(null);
        sp.setContinuousLayout(true);
        ALL.add(new Object[]{sp, def});
        // Until the user drags this divider it follows its saved share (or default) through every
        // resize, which also settles nested split panes whose size is not final when first shown.
        boolean[] touched = {false};
        sp.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (!touched[0] && sp.getTopComponent() != null && sp.getBottomComponent() != null) {
                    restore(sp, key, def);
                }
            }
        });
        if (sp.getUI() instanceof javax.swing.plaf.basic.BasicSplitPaneUI) {
            ((javax.swing.plaf.basic.BasicSplitPaneUI) sp.getUI()).getDivider().addMouseListener(
                    new java.awt.event.MouseAdapter() {
                        @Override public void mousePressed(java.awt.event.MouseEvent e) { touched[0] = true; }
                    });
        }
        sp.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, e -> {
            int total = extent(sp);
            if (touched[0] && sp.isShowing() && total > 40
                    && sp.getTopComponent() != null && sp.getBottomComponent() != null) {
                Settings.putDouble(PREFIX + key, sp.getDividerLocation() / (double) total);
            }
        });
        TOUCHED.put(sp, touched);
        return sp;
    }

    /** Puts the divider back where the user left it (or at the default). */
    public static void restore(JSplitPane sp, String key, IntSupplier def) {
        int total = extent(sp);
        double r = Settings.getDouble(PREFIX + key, -1);
        if (r > 0.02 && r < 0.98 && total > 40) {
            sp.setDividerLocation((int) Math.round(r * total));
        } else {
            sp.setDividerLocation(def.getAsInt());
        }
    }

    /** Forgets every saved position and puts the visible dividers back to their defaults. */
    public static void forgetAll() {
        for (Object[] o : ALL) {
            JSplitPane sp = (JSplitPane) o[0];
            boolean[] t = TOUCHED.get(sp);
            if (t != null) t[0] = false;
            if (sp.isShowing() && sp.getTopComponent() != null && sp.getBottomComponent() != null) {
                sp.setDividerLocation(((IntSupplier) o[1]).getAsInt());
            }
        }
        Settings.removeAll(PREFIX);
    }

    private static int extent(JSplitPane sp) {
        return sp.getOrientation() == JSplitPane.VERTICAL_SPLIT ? sp.getHeight() : sp.getWidth();
    }
}
