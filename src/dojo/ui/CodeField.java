/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.ui;

import dojo.theme.Palette;
import dojo.theme.Syntax;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/** One-line C editor: colours the code while you type, Enter runs an action, Tab moves the focus on. */
public class CodeField extends JTextPane {
    private boolean stylePending;

    public CodeField(final Runnable onEnter) {
        setBackground(Palette.BG_WINDOW);
        setForeground(Syntax.PLAIN);
        setCaretColor(Palette.TEXT);
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        Theme.zoom(this, true, Font.PLAIN, 17);
        ((AbstractDocument) getDocument()).setDocumentFilter(new OneLine());
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), onEnter);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), new Runnable() {
            @Override public void run() { transferFocus(); }
        });
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, KeyEvent.SHIFT_DOWN_MASK), new Runnable() {
            @Override public void run() { transferFocusBackward(); }
        });
    }

    private void bind(KeyStroke k, final Runnable r) {
        getInputMap().put(k, k.toString());
        getActionMap().put(k.toString(), new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
    }

    /** Runs r after every edit (not after re-colouring). */
    public void onEdit(final Runnable r) {
        getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { recolourLater(); r.run(); }
            @Override public void removeUpdate(DocumentEvent e) { recolourLater(); r.run(); }
            @Override public void changedUpdate(DocumentEvent e) { }
        });
    }

    private void recolourLater() {
        if (stylePending) return;
        stylePending = true;
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                stylePending = false;
                int at = 0;
                for (Syntax.Token t : Syntax.tokens(getText())) {
                    SimpleAttributeSet a = new SimpleAttributeSet();
                    Color c = Syntax.color(t.kind);
                    StyleConstants.setForeground(a, c);
                    getStyledDocument().setCharacterAttributes(at, t.text.length(), a, true);
                    at += t.text.length();
                }
            }
        });
    }

    /** Wraps the field in a scroll pane that moves sideways with the caret but shows no bars. */
    public JScrollPane inFrame() {
        JScrollPane sp = new JScrollPane(this, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override public Dimension getPreferredSize() {
                return new Dimension(300, CodeField.this.getPreferredSize().height + 2);
            }
            @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        };
        sp.setBorder(Theme.outline());
        return sp;
    }

    @Override public boolean getScrollableTracksViewportWidth() {
        return getParent() == null || getUI().getPreferredSize(this).width <= getParent().getWidth();
    }

    /** Pasted line breaks become spaces, except that a // comment would then swallow the rest, so it is cut. */
    private static class OneLine extends DocumentFilter {
        private static String flat(String s) {
            if (s == null || s.indexOf('\n') < 0 && s.indexOf('\r') < 0) return s;
            return s.replaceAll("//[^\\r\\n]*", "").replaceAll("[\\r\\n]+", " ").trim();
        }

        @Override public void insertString(FilterBypass fb, int offset, String s, AttributeSet a) throws BadLocationException {
            super.insertString(fb, offset, flat(s), a);
        }

        @Override public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet a) throws BadLocationException {
            super.replace(fb, offset, length, flat(s), a);
        }
    }
}
