/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.layout.Field;
import dojo.layout.FieldType;
import dojo.layout.StructDef;
import dojo.layout.StructLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Editable list of struct fields: name, type, number of array elements, width of a bitfield. */
class FieldTable extends JTable {
    /** The entry in the type list that stands for the nested struct. */
    static final String INNER = "struct Inner";
    private static final int MAX_ELEMENTS = 64;

    private final DefaultTableModel rows;
    private int counter = 1;
    /** What is wrong with the entries, or "" - set by {@link #fields}. */
    private String problem = "";

    FieldTable(boolean allowInner, final Runnable onChange) {
        rows = new DefaultTableModel(new Object[] { "Field name", "Type", "Array", "Bits" }, 0) {
            @Override public Class<?> getColumnClass(int c) { return c == 1 ? Object.class : c == 0 ? String.class : Integer.class; }
        };
        setModel(rows);
        JComboBox<Object> types = new JComboBox<Object>(FieldType.values());
        if (allowInner) types.addItem(INNER);
        types.setMaximumRowCount(12);
        getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(types));
        int[] widths = { 100, 110, 50, 45 };
        for (int i = 0; i < widths.length; i++) getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        setRowHeight(24);
        putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setToolTipText("Array: number of elements, e.g. 8.  Bits: width of a bitfield, e.g. 3.  Leave them empty for a plain field.");
        rows.addTableModelListener(e -> onChange.run());
    }

    void add() { rows.addRow(new Object[] { "field" + counter++, FieldType.UINT8, null, null }); }

    void remove() {
        int r = getSelectedRow();
        if (r < 0) return;
        if (isEditing()) getCellEditor().cancelCellEditing();
        rows.removeRow(r);
    }

    void move(int delta) {
        int r = getSelectedRow(), to = r + delta;
        if (r < 0 || to < 0 || to >= rows.getRowCount()) return;
        rows.moveRow(r, r, to);
        setRowSelectionInterval(to, to);
    }

    void optimize(StructDef inner) { load(StructLayout.optimized(fields(inner))); }

    void load(List<Field> fs) {
        if (isEditing()) getCellEditor().cancelCellEditing();
        rows.setRowCount(0);
        for (Field f : fs) {
            rows.addRow(new Object[] { f.name, f.struct != null ? INNER : f.type, f.count > 0 ? f.count : null, f.bits > 0 ? f.bits : null });
        }
    }

    String problem() { return problem; }

    /** The fields as C would accept them; entries that make no sense are left out and reported by {@link #problem}. */
    List<Field> fields(StructDef inner) {
        List<Field> out = new ArrayList<Field>();
        problem = "";
        for (int i = 0; i < rows.getRowCount(); i++) {
            Object n = rows.getValueAt(i, 0), t = rows.getValueAt(i, 1);
            String name = n == null || n.toString().trim().isEmpty() ? "f" + i : n.toString().trim();
            name = name.replaceAll("[^A-Za-z0-9_]", "_");       // keep it a legal C name
            if (Character.isDigit(name.charAt(0))) name = "_" + name;
            int count = number(i, 2), bits = number(i, 3);
            if (count > MAX_ELEMENTS) {
                problem = name + ": arrays are limited to " + MAX_ELEMENTS + " elements here.";
                count = MAX_ELEMENTS;
            }
            FieldType type = t instanceof FieldType ? (FieldType) t : null;
            if (bits > 0) {
                String why = type == null ? "a struct can't be a bitfield" : type.isFloat ? "only whole numbers can be bitfields"
                        : count > 0 ? "a bitfield can't be an array" : bits > type.size * 8 ? "a " + type.cName + " has only " + type.size * 8 + " bits" : null;
                if (why != null) {
                    problem = name + ": " + why + ", so Bits is ignored.";
                    bits = 0;
                }
            }
            if (type == null) out.add(Field.nested(name, inner, count));
            else if (bits > 0) out.add(Field.bits(name, type, bits));
            else if (count > 0) out.add(Field.array(name, type, count));
            else out.add(new Field(name, type));
        }
        return out;
    }

    private int number(int row, int col) {
        Object v = rows.getValueAt(row, col);
        return v instanceof Integer ? Math.max(0, (Integer) v) : 0;
    }
}
