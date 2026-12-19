/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import java.awt.Color;

/**
 * Every color the dark theme uses, in one place. Change these to re-skin
 * the whole application -- the Metal theme, the custom component UIs and
 * the lab drawings all read from here.
 */
public final class Palette {

    private Palette() {
    }

    // surfaces, darkest to lightest
    public static final Color BG_WINDOW   = new Color(0x1E1F22);
    public static final Color BG_PANEL    = new Color(0x2B2D30);
    public static final Color BG_CONTROL  = new Color(0x393B40);
    public static final Color BG_HOVER    = new Color(0x45474D);
    public static final Color BG_PRESSED  = new Color(0x26282B);
    public static final Color BORDER      = new Color(0x4E5157);

    // text
    public static final Color TEXT          = new Color(0xDFE1E5);
    public static final Color TEXT_DIM      = new Color(0x9DA0A8);
    public static final Color TEXT_DISABLED = new Color(0x6F737A);

    // accent
    public static final Color ACCENT       = new Color(0x3574F0);
    public static final Color ACCENT_HOVER = new Color(0x4682FA);
    public static final Color ACCENT_DARK  = new Color(0x2A5FC7);
    public static final Color ACCENT_SOFT  = new Color(53, 116, 240, 70);
    public static final Color SELECTION    = new Color(0x2E436E);

    // status
    public static final Color SUCCESS = new Color(0x6CC070);
    public static final Color WARN    = new Color(0xE5A84B);
    public static final Color ERROR   = new Color(0xF2766E);
}
