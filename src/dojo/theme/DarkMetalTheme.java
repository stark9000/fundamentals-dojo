/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * Color/font scheme plugged into Swing's built-in Metal look and feel.
 * Metal is only used as the plumbing (it ships with every JRE); every
 * color it draws with comes from {@link Palette}, and the components that
 * matter most visually (buttons, scrollbars, sliders, checkboxes) are
 * replaced entirely by the custom UI classes in this package.
 *
 * Extends DefaultMetalTheme rather than OceanTheme on purpose: Ocean adds
 * light gradients to buttons, menus and scrollbars, which look wrong on a
 * dark surface.
 */
public class DarkMetalTheme extends DefaultMetalTheme {

    private final FontUIResource baseFont;
    private final FontUIResource smallFont;

    public DarkMetalTheme() {
        String family = pickFontFamily();
        baseFont = new FontUIResource(family, Font.PLAIN, 13);
        smallFont = new FontUIResource(family, Font.PLAIN, 11);
    }

    private static String pickFontFamily() {
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (String wanted : new String[]{"Segoe UI", "Inter", "Noto Sans", "DejaVu Sans"}) {
                if (Arrays.asList(names).contains(wanted)) return wanted;
            }
        } catch (Exception ignored) {
        }
        return Font.DIALOG;
    }

    private static ColorUIResource c(Color color) {
        return new ColorUIResource(color);
    }

    @Override
    public String getName() {
        return "Dojo Dark";
    }

    // ---- the six Metal base colors ----
    @Override protected ColorUIResource getPrimary1()   { return c(Palette.ACCENT_HOVER); }
    @Override protected ColorUIResource getPrimary2()   { return c(Palette.ACCENT); }
    @Override protected ColorUIResource getPrimary3()   { return c(Palette.SELECTION); }
    @Override protected ColorUIResource getSecondary1() { return c(Palette.BORDER); }
    @Override protected ColorUIResource getSecondary2() { return c(Palette.BG_CONTROL); }
    @Override protected ColorUIResource getSecondary3() { return c(Palette.BG_PANEL); }
    @Override protected ColorUIResource getBlack()      { return c(Palette.TEXT); }
    @Override protected ColorUIResource getWhite()      { return c(Palette.BG_WINDOW); }

    // ---- derived colors Metal would otherwise compute from the base set ----
    @Override public ColorUIResource getControlHighlight()        { return c(Palette.BG_HOVER); }
    @Override public ColorUIResource getPrimaryControlHighlight() { return c(Palette.BG_HOVER); }
    @Override public ColorUIResource getControlTextColor()        { return c(Palette.TEXT); }
    @Override public ColorUIResource getSystemTextColor()         { return c(Palette.TEXT); }
    @Override public ColorUIResource getUserTextColor()           { return c(Palette.TEXT); }
    @Override public ColorUIResource getInactiveControlTextColor(){ return c(Palette.TEXT_DISABLED); }
    @Override public ColorUIResource getInactiveSystemTextColor() { return c(Palette.TEXT_DISABLED); }
    @Override public ColorUIResource getTextHighlightColor()      { return c(Palette.SELECTION); }
    @Override public ColorUIResource getHighlightedTextColor()    { return c(Palette.TEXT); }
    @Override public ColorUIResource getFocusColor()              { return c(Palette.ACCENT); }
    @Override public ColorUIResource getWindowBackground()        { return c(Palette.BG_WINDOW); }
    @Override public ColorUIResource getMenuBackground()          { return c(Palette.BG_PANEL); }
    @Override public ColorUIResource getMenuForeground()          { return c(Palette.TEXT); }
    @Override public ColorUIResource getMenuSelectedBackground()  { return c(Palette.SELECTION); }
    @Override public ColorUIResource getMenuSelectedForeground()  { return c(Palette.TEXT); }
    @Override public ColorUIResource getMenuDisabledForeground()  { return c(Palette.TEXT_DISABLED); }
    @Override public ColorUIResource getSeparatorForeground()     { return c(Palette.BORDER); }
    @Override public ColorUIResource getSeparatorBackground()     { return c(Palette.BG_PANEL); }
    @Override public ColorUIResource getAcceleratorForeground()   { return c(Palette.TEXT_DIM); }
    @Override public ColorUIResource getAcceleratorSelectedForeground() { return c(Palette.TEXT); }
    @Override public ColorUIResource getDesktopColor()            { return c(Palette.BG_WINDOW); }

    // ---- fonts: Metal defaults to bold, which reads heavy on dark ----
    @Override public FontUIResource getControlTextFont() { return baseFont; }
    @Override public FontUIResource getSystemTextFont()  { return baseFont; }
    @Override public FontUIResource getUserTextFont()    { return baseFont; }
    @Override public FontUIResource getMenuTextFont()    { return baseFont; }
    @Override public FontUIResource getWindowTitleFont() { return baseFont; }
    @Override public FontUIResource getSubTextFont()     { return smallFont; }
}
