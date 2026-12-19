/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.DimensionUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.awt.*;

/**
 * Installs the app's custom dark theme. Pure JDK -- no Nimbus, no
 * third-party look-and-feel jars.
 *
 * How it's built:
 *  1. Metal (always present in the JRE) provides the baseline component
 *     behavior, driven by {@link DarkMetalTheme} for every color and font.
 *  2. Buttons, toggle buttons, scrollbars and sliders are swapped for the
 *     flat renderers in this package.
 *  3. The remaining per-component keys (menus, text fields, tables,
 *     tooltips, option panes, file chooser, color chooser ...) are pointed
 *     at the same {@link Palette}.
 *
 * Call {@link #install()} once on the EDT before creating any window.
 */
public final class DarkTheme {

    private DarkTheme() {
    }

    /**
     * Swing binds F8 (split panes: move the divider; tables: focus the header) and F2 (tables:
     * edit the cell) on ancestors of the focused component, which runs BEFORE menu accelerators.
     * Those bindings are removed: otherwise the
     * keys silently do nothing whenever the focus is inside a split pane or a table.
     */
    private static void freeAppShortcuts() {
        String[][] maps = {
                {"SplitPane.ancestorInputMap", "F8"},
                {"Table.ancestorInputMap", "F8", "F2"},
                {"Tree.focusInputMap", "F2"},
                {"List.focusInputMap", "F2"},
        };
        for (String[] m : maps) {
            Object im = UIManager.get(m[0]);
            if (im instanceof InputMap) {
                for (int i = 1; i < m.length; i++) {
                    ((InputMap) im).remove(KeyStroke.getKeyStroke(m[i]));
                }
            }
        }
    }

    public static void install() {
        MetalLookAndFeel.setCurrentTheme(new DarkMetalTheme());
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException e) {
            return; // Metal is always supported; keep whatever is active if not
        }
        freeAppShortcuts();

        // ---- custom component renderers ----
        UIManager.put("ButtonUI", FlatButtonUI.class.getName());
        UIManager.put("ToggleButtonUI", FlatButtonUI.class.getName());
        UIManager.put("ScrollBarUI", FlatScrollBarUI.class.getName());
        UIManager.put("SliderUI", FlatSliderUI.class.getName());
        UIManager.put("SplitPaneUI", FlatSplitPaneUI.class.getName());

        ColorUIResource window = res(Palette.BG_WINDOW);
        ColorUIResource panel = res(Palette.BG_PANEL);
        ColorUIResource control = res(Palette.BG_CONTROL);
        ColorUIResource text = res(Palette.TEXT);
        ColorUIResource dim = res(Palette.TEXT_DIM);
        ColorUIResource disabled = res(Palette.TEXT_DISABLED);
        ColorUIResource selection = res(Palette.SELECTION);
        ColorUIResource border = res(Palette.BORDER);
        ColorUIResource accent = res(Palette.ACCENT);

        // ---- general ----
        put("control", panel);
        put("text", text);
        put("Panel.background", panel);
        put("Panel.foreground", text);
        put("Label.foreground", text);
        put("Label.disabledForeground", disabled);
        put("Viewport.background", window);
        put("RootPane.background", panel);

        // ---- buttons ----
        Border buttonPad = new BorderUIResource(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        for (String p : new String[]{"Button.", "ToggleButton."}) {
            put(p + "background", control);
            put(p + "foreground", text);
            put(p + "select", control);
            put(p + "disabledText", disabled);
            put(p + "border", buttonPad);
            put(p + "margin", new InsetsUIResource(6, 14, 6, 14));
        }
        put("Button.defaultButtonFollowsFocus", Boolean.FALSE);

        // ---- checkboxes ----
        put("CheckBox.background", panel);
        put("CheckBox.foreground", text);
        put("CheckBox.disabledText", disabled);
        put("CheckBox.icon", new DarkCheckIcon());
        put("CheckBox.focus", panel);
        put("RadioButton.background", panel);
        put("RadioButton.foreground", text);

        // ---- toolbar / menus ----
        put("ToolBar.background", panel);
        put("ToolBar.foreground", text);
        put("ToolBar.border", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Palette.BORDER),
                BorderFactory.createEmptyBorder(4, 6, 4, 6))));
        put("ToolBar.separatorSize", new DimensionUIResource(14, 24));
        put("MenuBar.background", panel);
        put("MenuBar.foreground", text);
        put("MenuBar.border", new BorderUIResource(BorderFactory.createMatteBorder(0, 0, 1, 0, Palette.BORDER)));
        for (String p : new String[]{"Menu.", "MenuItem.", "CheckBoxMenuItem.", "RadioButtonMenuItem."}) {
            put(p + "background", panel);
            put(p + "foreground", text);
            put(p + "selectionBackground", selection);
            put(p + "selectionForeground", text);
            put(p + "disabledForeground", disabled);
            put(p + "acceleratorForeground", dim);
            put(p + "acceleratorSelectionForeground", text);
            put(p + "margin", new InsetsUIResource(4, 6, 4, 6));
        }
        put("MenuItem.acceleratorDelimiter", "+");
        put("PopupMenu.background", panel);
        put("PopupMenu.border", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Palette.BORDER), BorderFactory.createEmptyBorder(4, 0, 4, 0))));
        put("Separator.foreground", border);
        put("Separator.background", panel);
        put("PopupMenuSeparator.foreground", border);
        put("PopupMenuSeparator.background", panel);
        put("ToolBar.separatorColor", border);

        // ---- text input ----
        Border fieldBorder = new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Palette.BORDER), BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        for (String p : new String[]{"TextField.", "FormattedTextField.", "PasswordField.", "TextArea.", "EditorPane.", "TextPane."}) {
            put(p + "background", control);
            put(p + "foreground", text);
            put(p + "caretForeground", text);
            put(p + "selectionBackground", selection);
            put(p + "selectionForeground", text);
            put(p + "inactiveForeground", disabled);
            put(p + "inactiveBackground", panel);
        }
        put("TextField.border", fieldBorder);
        put("FormattedTextField.border", fieldBorder);
        put("PasswordField.border", fieldBorder);
        put("Spinner.background", control);
        put("Spinner.foreground", text);
        put("Spinner.border", new BorderUIResource(BorderFactory.createLineBorder(Palette.BORDER)));

        // ---- combo / list / table / tree ----
        put("ComboBox.background", control);
        put("ComboBox.foreground", text);
        put("ComboBox.selectionBackground", selection);
        put("ComboBox.selectionForeground", text);
        put("ComboBox.buttonBackground", control);
        put("ComboBox.disabledBackground", panel);
        put("ComboBox.disabledForeground", disabled);
        put("List.background", window);
        put("List.foreground", text);
        put("List.selectionBackground", selection);
        put("List.selectionForeground", text);
        put("Table.background", window);
        put("Table.foreground", text);
        put("Table.gridColor", border);
        put("Table.selectionBackground", selection);
        put("Table.selectionForeground", text);
        put("Table.focusCellHighlightBorder", new BorderUIResource(BorderFactory.createEmptyBorder(1, 1, 1, 1)));
        put("TableHeader.background", control);
        put("TableHeader.foreground", text);
        put("TableHeader.cellBorder", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, Palette.BORDER), BorderFactory.createEmptyBorder(4, 6, 4, 6))));
        put("Tree.background", window);
        put("Tree.foreground", text);
        put("Tree.textBackground", window);
        put("Tree.textForeground", text);
        put("Tree.selectionBackground", selection);
        put("Tree.selectionForeground", text);

        // ---- scrolling ----
        put("ScrollPane.background", window);
        put("ScrollPane.border", new BorderUIResource(BorderFactory.createEmptyBorder()));
        put("ScrollBar.width", 12);
        put("ScrollBar.minimumThumbSize", new DimensionUIResource(32, 32));
        put("ScrollBar.background", window);

        // ---- misc ----
        put("ToolTip.background", control);
        put("ToolTip.foreground", text);
        put("ToolTip.border", new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Palette.BORDER), BorderFactory.createEmptyBorder(4, 8, 4, 8))));
        put("ProgressBar.foreground", accent);
        put("ProgressBar.background", control);
        put("ProgressBar.selectionForeground", text);
        put("ProgressBar.selectionBackground", text);
        put("ProgressBar.border", new BorderUIResource(BorderFactory.createLineBorder(Palette.BORDER)));
        put("Slider.background", panel);
        put("Slider.foreground", dim);
        put("Slider.tickColor", dim);
        put("Slider.focus", panel);
        put("OptionPane.background", panel);
        put("OptionPane.messageForeground", text);
        put("OptionPane.foreground", text);
        put("TitledBorder.titleColor", text);
        put("TitledBorder.border", new BorderUIResource(BorderFactory.createLineBorder(Palette.BORDER)));
        put("ColorChooser.background", panel);
        put("ColorChooser.foreground", text);
        put("ColorChooser.swatchesDefaultRecentColor", control);
        put("TabbedPane.background", panel);
        put("TabbedPane.foreground", text);
        put("TabbedPane.selected", control);
        put("TabbedPane.contentAreaColor", control);
        put("TabbedPane.unselectedBackground", panel);
        put("TabbedPane.tabAreaBackground", panel);
        put("TabbedPane.light", border);
        put("TabbedPane.highlight", border);
        put("TabbedPane.shadow", border);
        put("TabbedPane.darkShadow", border);
        put("TabbedPane.borderHightlightColor", border);
        put("TabbedPane.focus", accent);
        put("FileChooser.listViewBackground", window);
        put("SplitPane.background", panel);
        put("SplitPane.dividerFocusColor", accent);
    }

    private static ColorUIResource res(Color c) {
        return new ColorUIResource(c);
    }

    private static void put(String key, Object value) {
        UIManager.put(key, value);
    }

    /** Toolbar button helper: icon only, tooltip text, faded disabled icon, compact padding. */
    public static void styleToolButton(AbstractButton b, String iconName) {
        b.setHideActionText(true);
        b.setIcon(Icons.get(iconName));
        b.setDisabledIcon(Icons.disabled(iconName));
        b.setFocusable(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        b.putClientProperty("flat", Boolean.TRUE);
    }
}
