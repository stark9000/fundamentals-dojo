/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.layout.ByteOrderUtil;
import dojo.layout.Field;
import dojo.layout.FieldType;
import dojo.layout.Platform;
import dojo.layout.StructLayout;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Byte-order explorer: see the same number laid out little-endian and big-endian, and what a confused reader sees. */
public class ByteOrderPanel extends JPanel {
    final JComboBox<FieldType> typeBox = new JComboBox<FieldType>(new FieldType[] {
        FieldType.UINT16, FieldType.INT16, FieldType.UINT32, FieldType.INT32, FieldType.FLOAT });
    final JTextField valueField = new JTextField("0x12345678", 14);
    private final MemoryMapView littleView = new MemoryMapView(), bigView = new MemoryMapView();
    private final JTextArea info = Theme.report();

    public ByteOrderPanel(Nav nav) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        typeBox.setSelectedItem(FieldType.UINT32);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.add(new JLabel("Type"));
        controls.add(typeBox);
        controls.add(new JLabel("Value (decimal, 0x hex, 0b binary, or 1.5 for float)"));
        controls.add(valueField);
        controls.add(Nav.lessonButton(nav, "byte-order"));
        add(controls, BorderLayout.NORTH);

        JPanel views = new JPanel(new GridLayout(0, 1, 0, 6));
        views.add(titled(littleView, "Little-endian memory: AVR, ESP32, ESP8266, ARM Cortex-M, x86 (low address first)"));
        views.add(titled(bigView, "Big-endian memory: network byte order, many sensor / EEPROM / protocol fields (low address first)"));
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(views, BorderLayout.NORTH);
        JScrollPane infoScroll = new JScrollPane(info);
        infoScroll.setBorder(Theme.outline());
        center.add(infoScroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        Runnable r = new Runnable() {
            @Override public void run() { update(); }
        };
        typeBox.addActionListener(Listeners.action(r));
        valueField.getDocument().addDocumentListener(Listeners.doc(r));
        update();
    }

    private static JPanel titled(MemoryMapView v, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private static String[] captions(int size, boolean little) {
        String[] c = new String[size];
        for (int i = 0; i < size; i++) {
            boolean lsb = little ? i == 0 : i == size - 1;
            boolean msb = little ? i == size - 1 : i == 0;
            c[i] = lsb ? "LSB" : msb ? "MSB" : "";
        }
        return c;
    }

    private void update() {
        FieldType t = (FieldType) typeBox.getSelectedItem();
        long raw;
        try {
            raw = t.parse(valueField.getText());
        } catch (RuntimeException e) {
            littleView.setStruct(null);
            bigView.setStruct(null);
            info.setText("Can't read that value as " + t.cName + ".");
            return;
        }
        List<Field> one = new ArrayList<Field>();
        one.add(new Field("value", t));
        StructLayout lay = new StructLayout(one, Platform.PACKED);
        byte[] le = ByteOrderUtil.toBytes(raw, t.size, true), be = ByteOrderUtil.toBytes(raw, t.size, false);
        littleView.setStruct(lay);
        littleView.setBytes(le);
        littleView.setCaptions(captions(t.size, true));
        bigView.setStruct(lay);
        bigView.setBytes(be);
        bigView.setCaptions(captions(t.size, false));

        String hex = String.format("0x%0" + (t.size * 2) + "X", raw);
        long misread = ByteOrderUtil.fromBytes(le, false);
        long misread2 = ByteOrderUtil.fromBytes(be, true);
        StringBuilder sb = new StringBuilder();
        if (!t.fits(valueField.getText())) {
            if (t.isFloat) {
                sb.append("OVERFLOW: that number is too big for a float, so it becomes infinity.\n\n");
            } else {
                sb.append("OVERFLOW: ").append(valueField.getText().trim()).append(" does not fit in ").append(t.cName).append(" (")
                        .append(t.minValue()).append("..").append(t.maxValue()).append("). C gives no error: it keeps only the\n")
                        .append("          low ").append(t.size * 8).append(" bits, so the variable really holds ").append(t.format(raw)).append(".\n\n");
            }
        }
        sb.append("Stored value        : ").append(t.format(raw)).append("   (bits ").append(hex).append(")\n");
        sb.append("Little-endian bytes : ").append(ByteOrderUtil.hexBytes(le)).append('\n');
        sb.append("Big-endian bytes    : ").append(ByteOrderUtil.hexBytes(be)).append("\n\n");
        sb.append("Bug 1: an AVR writes this value to EEPROM / Serial as raw bytes and a big-endian reader (or a\n");
        sb.append("       protocol decoder that assumes MSB first) reads ").append(String.format("0x%0" + (t.size * 2) + "X", misread))
                .append(" = ").append(t.format(misread)).append('\n');
        sb.append("Bug 2: a big-endian chip sends this value and a little-endian MCU copies the bytes straight into a\n");
        sb.append("       variable: it reads ").append(String.format("0x%0" + (t.size * 2) + "X", misread2))
                .append(" = ").append(t.format(misread2)).append('\n');
        sb.append("\nFix: agree on one byte order and build the value from single bytes. With b[] received MSB first:\n");
        if (t.size == 2) {
            sb.append("    ").append(t.cName).append(" value = ((uint16_t)b[0] << 8) | b[1];\n");
        } else {
            sb.append("    uint32_t raw = ((uint32_t)b[0] << 24) | ((uint32_t)b[1] << 16) | ((uint32_t)b[2] << 8) | b[3];\n");
            if (t.isFloat) sb.append("    float value;  memcpy(&value, &raw, 4);   // same bits, read as a float\n");
            else if (t.signed) sb.append("    int32_t value = (int32_t)raw;\n");
            sb.append("The (uint32_t) casts matter: on an AVR, b[0] << 24 would shift a 16-bit int.\n");
        }
        info.setText(sb.toString());
        info.setCaretPosition(0);
    }
}
