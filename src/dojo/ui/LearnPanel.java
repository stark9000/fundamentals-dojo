/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.learn.Lessons;
import dojo.learn.Lessons.Lesson;
import dojo.learn.Markdown;
import dojo.theme.Palette;
import dojo.theme.Splits;
import dojo.theme.Syntax;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.HyperlinkEvent;

/** The lessons: a list on the left, the text on the right, with links into the labs. */
public class LearnPanel extends JPanel {
    private final List<Lesson> lessons = Lessons.loadAll();
    final JList<Lesson> list = new JList<Lesson>(lessons.toArray(new Lesson[0]));
    final JEditorPane page = new JEditorPane();

    public LearnPanel(final Nav nav) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean focus) {
                super.getListCellRendererComponent(l, (i + 1) + ".  " + v, i, sel, false);
                setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 8));
                return this;
            }
        });
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) render(); });

        page.setContentType("text/html");
        page.setEditable(false);
        page.setBackground(Palette.BG_WINDOW);
        page.setBorder(BorderFactory.createEmptyBorder(8, 18, 14, 18));
        page.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        page.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED && e.getDescription().startsWith("go:")) {
                nav.openLab(e.getDescription().substring(3));
            }
        });
        Syntax.ctrlWheelZoom(page);
        Syntax.onSizeChange(new Runnable() {
            @Override public void run() { render(); }
        });

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, framed(list), framed(page));
        add(Splits.remember(split, "learn", () -> 250), BorderLayout.CENTER);
        list.setSelectedIndex(0);
    }

    private static JScrollPane framed(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(Theme.outline());
        sp.setMinimumSize(new Dimension(150, 100));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public void open(String id) {
        for (int i = 0; i < lessons.size(); i++) {
            if (lessons.get(i).id.equals(id)) {
                list.setSelectedIndex(i);
                list.ensureIndexIsVisible(i);
            }
        }
    }

    private void render() {
        Lesson l = list.getSelectedValue();
        if (l == null) return;
        page.setText(Markdown.page("<p style='font-size:" + Syntax.pt(19) + "pt; margin-top:0px; color:" + Syntax.hex(Syntax.READ_HEAD)
                + "'><b>" + l.title.replace("&", "&amp;").replace("<", "&lt;") + "</b></p>" + l.html));
        page.setCaretPosition(0);
    }
}
