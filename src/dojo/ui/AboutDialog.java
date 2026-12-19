/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.core.AppInfo;
import dojo.theme.Syntax;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Name, version, sponsor and licence. The NOTICE file asks that this stays in copies of the app. */
final class AboutDialog {
    private AboutDialog() {}

    static void show(Component parent) {
        JOptionPane.showMessageDialog(parent, content(), "About " + AppInfo.NAME, JOptionPane.PLAIN_MESSAGE);
    }

    static JPanel content() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(6, 24, 6, 24));
        JLabel icon = new JLabel(new ImageIcon(AppIcon.image(72)));
        add(p, icon, 10);
        add(p, text(AppInfo.NAME, Font.BOLD, 20), 2);
        add(p, dim(text("Version " + AppInfo.VERSION, Font.PLAIN, 13)), 2);
        add(p, text(AppInfo.DESCRIPTION, Font.PLAIN, 13), 16);
        add(p, text(AppInfo.SPONSOR, Font.BOLD, 18), 2);
        JLabel link = text(AppInfo.SPONSOR_SITE, Font.PLAIN, 14);
        link.setForeground(Theme.ACCENT);
        link.setToolTipText(AppInfo.SPONSOR_URL);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { browse(AppInfo.SPONSOR_URL); }
        });
        add(p, link, 16);
        add(p, text(AppInfo.COPYRIGHT, Font.PLAIN, 13), 2);
        add(p, text("Licensed under the Apache License, Version 2.0", Font.PLAIN, 13), 2);
        add(p, text("See the LICENSE and NOTICE files; copies must keep the sponsor line.", Font.PLAIN, 13), 10);
        add(p, dim(text("\"digimetz\" is a trade name. The licence gives no right to use it.", Font.PLAIN, 11)), 0);
        return p;
    }

    private static void add(JPanel p, JLabel l, int gap) {
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(gap));
    }

    private static JLabel text(String s, int style, int size) {
        JLabel l = new JLabel(s);
        l.setFont(new Font(Syntax.uiFamily(), style, size));
        return l;
    }

    private static JLabel dim(JLabel l) {
        l.setForeground(Theme.DIM);
        return l;
    }

    private static void browse(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception ignored) {
            // no browser available: the address is visible in the dialog
        }
    }
}
