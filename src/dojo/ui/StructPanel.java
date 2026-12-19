/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.layout.Field;
import dojo.layout.FieldType;
import dojo.layout.Platform;
import dojo.layout.StructDef;
import dojo.layout.StructLayout;
import dojo.theme.Splits;
import dojo.theme.Syntax;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextPane;

/** Struct packing workbench: edit fields, pick a platform, see padding and the C declaration. */
public class StructPanel extends JPanel {
    private static final String[] PRESETS = { "Examples...", "Sensor packet", "EEPROM settings", "Bad field order", "Arrays",
        "Bitfields", "Nested struct", "64-bit types" };

    private boolean loading;
    private final Runnable onChange = new Runnable() {
        @Override public void run() { update(); }
    };
    final FieldTable table = new FieldTable(true, onChange), innerTable = new FieldTable(false, onChange);
    final JTabbedPane structs = new JTabbedPane();
    final JComboBox<Platform> platformBox = new JComboBox<Platform>(Platform.values());
    final JComboBox<String> presetBox = new JComboBox<String>(PRESETS);
    final MemoryMapView map = new MemoryMapView();
    private final JLabel summary = new JLabel(" ");
    private final JLabel compare = new JLabel(" ");
    private final JLabel warn = new JLabel(" ");
    private final JTextPane cArea = Theme.code(13);

    public StructPanel(Nav nav) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        structs.addTab("struct Packet", new JScrollPane(table));
        structs.addTab(FieldTable.INNER, new JScrollPane(innerTable));
        structs.setToolTipTextAt(1, "The struct you can use as a type inside Packet");
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(structs, BorderLayout.CENTER);
        JPanel btns = new JPanel(new GridLayout(0, 2, 4, 4));
        btns.add(button("Add", new Runnable() {
            @Override public void run() { shown().add(); }
        }));
        btns.add(button("Remove", new Runnable() {
            @Override public void run() { shown().remove(); }
        }));
        btns.add(button("Move up", new Runnable() {
            @Override public void run() { shown().move(-1); }
        }));
        btns.add(button("Move down", new Runnable() {
            @Override public void run() { shown().move(1); }
        }));
        btns.add(button("Optimize order", new Runnable() {
            @Override public void run() { shown().optimize(inner()); }
        }));
        btns.add(presetBox);
        presetBox.setMaximumRowCount(PRESETS.length);
        left.add(btns, BorderLayout.SOUTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(new JLabel("Platform"));
        top.add(platformBox);
        top.add(Nav.lessonButton(nav, "structs"));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        JPanel mapWrap = new JPanel(new BorderLayout());
        mapWrap.setBorder(BorderFactory.createTitledBorder("Memory layout (red hatching = padding, hover for details)"));
        JScrollPane mapScroll = new JScrollPane(map);
        mapScroll.getVerticalScrollBar().setUnitIncrement(16);
        mapWrap.add(mapScroll, BorderLayout.CENTER);
        right.add(mapWrap, BorderLayout.CENTER);
        JPanel info = new JPanel(new GridLayout(0, 1, 0, 2));
        info.add(summary);
        info.add(compare);
        info.add(warn);
        right.add(info, BorderLayout.NORTH);
        JScrollPane cScroll = new JScrollPane(cArea);
        cScroll.setBorder(Theme.outline());
        cScroll.setPreferredSize(new Dimension(300, 205));
        right.add(cScroll, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        left.setMinimumSize(new Dimension(250, 100));
        left.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        right.setMinimumSize(new Dimension(320, 100));
        right.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        add(Splits.remember(split, "struct", () -> 330), BorderLayout.CENTER);

        warn.setForeground(Theme.WARN);
        platformBox.setSelectedItem(Platform.MCU32);
        platformBox.addActionListener(Listeners.action(onChange));
        presetBox.addActionListener(Listeners.action(new Runnable() {
            @Override public void run() { loadPreset(presetBox.getSelectedIndex()); }
        }));
        loadPreset(3);
    }

    private static JButton button(String text, final Runnable r) {
        JButton b = Theme.compact(new JButton(text));
        b.addActionListener(Listeners.action(r));
        return b;
    }

    private FieldTable shown() { return structs.getSelectedIndex() == 1 ? innerTable : table; }

    private StructDef inner() { return new StructDef("Inner", innerTable.fields(null)); }

    private static Field f(String name, FieldType t) { return new Field(name, t); }

    private void loadPreset(int i) {
        List<Field> in = Arrays.asList(f("x", FieldType.INT16), f("y", FieldType.INT16), f("valid", FieldType.UINT8)), out;
        StructDef def = new StructDef("Inner", in);
        switch (i) {
            case 1:
                out = Arrays.asList(f("id", FieldType.UINT8), f("timestamp", FieldType.UINT32), f("temperature", FieldType.INT16),
                        f("status", FieldType.UINT8), f("voltage", FieldType.FLOAT));
                break;
            case 2:
                out = Arrays.asList(f("version", FieldType.UINT8), f("crc", FieldType.UINT32), f("mode", FieldType.UINT8),
                        f("threshold", FieldType.UINT16), f("flags", FieldType.UINT8));
                break;
            case 3:
                out = Arrays.asList(f("a", FieldType.UINT8), f("b", FieldType.UINT32), f("c", FieldType.UINT8),
                        f("d", FieldType.UINT16), f("e", FieldType.UINT8));
                break;
            case 4:
                out = Arrays.asList(f("length", FieldType.UINT8), Field.array("samples", FieldType.INT16, 3),
                        Field.array("name", FieldType.UINT8, 5), f("crc", FieldType.UINT16));
                break;
            case 5:
                out = Arrays.asList(Field.bits("on", FieldType.UINT8, 1), Field.bits("mode", FieldType.UINT8, 3),
                        Field.bits("level", FieldType.UINT8, 6), Field.bits("hour", FieldType.UINT16, 5),
                        Field.bits("minute", FieldType.UINT16, 6), f("id", FieldType.UINT16));
                break;
            case 6:
                out = Arrays.asList(f("id", FieldType.UINT8), Field.nested("pos", def, 2), f("time", FieldType.UINT32));
                break;
            case 7:
                out = Arrays.asList(f("flag", FieldType.UINT8), f("micros", FieldType.UINT64), f("channel", FieldType.UINT8),
                        f("value", FieldType.DOUBLE));
                break;
            default:
                return;
        }
        loading = true;
        innerTable.load(in);
        table.load(out);
        loading = false;
        structs.setSelectedIndex(0);
        update();
    }

    private void update() {
        if (loading) return;
        StructDef inner = inner();
        List<Field> fs = table.fields(inner);
        String problem = !table.problem().isEmpty() ? table.problem() : innerTable.problem();
        boolean emptyInner = false;
        for (Field x : fs) if (x.struct != null && inner.fields.isEmpty()) emptyInner = true;
        if (emptyInner) {
            problem = "struct Inner has no fields yet. Add some on its own tab.";
            fs = Collections.emptyList();
        }
        Platform p = (Platform) platformBox.getSelectedItem();
        StructLayout lay = new StructLayout(fs, p);
        map.setStruct(lay);
        int size = lay.size();
        summary.setText(String.format("sizeof = %d bytes   (%s of padding%s)", size, lay.paddingText(),
                size > 0 ? String.format(", %.0f%% wasted", 100.0 * lay.paddingBits() / 8 / size) : ""));
        StringBuilder sb = new StringBuilder("Size on each platform:  ");
        boolean differ = false;
        int first = -1;
        for (Platform pl : Platform.values()) {
            int s = new StructLayout(fs, pl).size();
            if (first < 0) first = s;
            else if (s != first) differ = true;
            sb.append(pl == Platform.AVR ? "AVR " : pl == Platform.MCU32 ? "ESP32/ARM " : "ESP32/ARM packed ").append(s).append("   ");
        }
        compare.setText(sb.toString());
        warn.setText(!problem.isEmpty() ? problem : differ ? "Sizes differ! Never send this struct raw from one platform to another." : " ");
        Syntax.apply(cArea, lay.toC("Packet", true));
        cArea.setCaretPosition(0);
    }
}
