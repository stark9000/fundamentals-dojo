/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JTextPane;
import javax.swing.UIManager;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Calm, low-glare colours and fonts for code and reading text, plus a small C highlighter
 * that renders either to HTML (tutorials, explanations, player lines) or into a JTextPane
 * (Code tab, helper code).
 *
 * The colours are muted on purpose: no saturated yellow, nothing near pure white, all text
 * around 7:1 contrast on the dark panels or less, so long reading doesn't strain the eyes.
 */
public final class Syntax {

    // ── reading text ────────────────────────────────────────────────────────
    /** Body text for tutorials and explanations: softer than the UI's TEXT. */
    public static final Color READ      = new Color(0xC4C7CC);
    public static final Color READ_DIM  = new Color(0x8E9199);
    public static final Color READ_HEAD = new Color(0xD6D8DC);
    public static final Color LINK      = new Color(0x7FA4E0);

    // ── code ────────────────────────────────────────────────────────────────
    public static final Color CODE_BG   = new Color(0x232427);
    public static final Color PLAIN     = new Color(0xB8BBC1);   // identifiers, operators
    public static final Color KEYWORD   = new Color(0xC99878);   // void, if, while, uint8_t, ISR
    public static final Color REGISTER  = new Color(0xA79CCB);   // DDRB, PORTB5, UDR0, CS10
    public static final Color NUMBER    = new Color(0x74A9B0);   // 103, 0x0F, (1 << ...)
    public static final Color STRING    = new Color(0x8DAF85);   // 'H', "Hi"
    public static final Color COMMENT   = new Color(0x767A82);   // // comments
    public static final Color FUNCTION  = new Color(0x93ABC8);   // delay(, setup(

    /** The monospaced family: Consolas on Windows, else a good installed one. */
    public static final String MONO_FAMILY = pickMono();

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "void", "int", "char", "long", "short", "unsigned", "signed", "bool", "boolean", "byte",
            "float", "double", "const", "volatile", "static", "struct", "sizeof",
            "uint8_t", "uint16_t", "uint32_t", "int8_t", "int16_t", "int32_t", "size_t",
            "if", "else", "while", "for", "do", "switch", "case", "default", "break", "continue",
            "return", "true", "false", "ISR", "sei", "cli", "HIGH", "LOW", "INPUT", "OUTPUT",
            "INPUT_PULLUP", "FALLING", "RISING", "CHANGE"));

    private Syntax() {
    }

    // ── text size (one setting for every reading/code area, remembered between runs) ──
    private static final float[] STEPS = {0.8f, 0.9f, 1.0f, 1.12f, 1.25f, 1.4f, 1.6f, 1.8f, 2.0f};
    private static final int NORMAL = 2;
    private static int step = clampStep(Settings.getInt("textSizeStep", NORMAL));
    private static final List<Runnable> SIZE_LISTENERS = new ArrayList<>();

    private static int clampStep(int s) {
        return Math.max(0, Math.min(STEPS.length - 1, s));
    }

    public static float scale() { return STEPS[step]; }

    /** A base pixel size scaled by the text-size setting. */
    public static int size(int base) { return Math.max(8, Math.round(base * STEPS[step])); }

    /** A base point size for HTML, scaled. */
    public static int pt(int base) { return Math.max(7, Math.round(base * STEPS[step])); }

    public static int percent() { return Math.round(STEPS[step] * 100); }

    /** +1 bigger, -1 smaller, 0 back to normal. Returns false if already at the limit. */
    public static boolean changeSize(int dir) {
        int next = dir == 0 ? NORMAL : clampStep(step + dir);
        if (next == step) {
            return false;
        }
        step = next;
        Settings.putInt("textSizeStep", step);
        for (Runnable r : new ArrayList<>(SIZE_LISTENERS)) {
            r.run();
        }
        return true;
    }

    /** Called (on the EDT) whenever the text size changes. */
    public static void onSizeChange(Runnable r) { SIZE_LISTENERS.add(r); }

    /**
     * Ctrl + mouse wheel over c changes the text size; a plain wheel still scrolls the
     * surrounding scroll pane.
     */
    public static void ctrlWheelZoom(javax.swing.JComponent c) {
        c.addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                changeSize(e.getWheelRotation() < 0 ? 1 : -1);
                e.consume();
                return;
            }
            java.awt.Container sp = javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane.class, c);
            if (sp != null) {
                sp.dispatchEvent(javax.swing.SwingUtilities.convertMouseEvent(c, e, sp));
            }
        });
    }

    private static String pickMono() {
        Set<String> have;
        try {
            have = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        } catch (Throwable t) {
            return Font.MONOSPACED;
        }
        for (String f : new String[]{"Consolas", "Cascadia Mono", "JetBrains Mono", "DejaVu Sans Mono",
                "Liberation Mono", "Menlo"}) {
            if (have.contains(f)) {
                return f;
            }
        }
        return Font.MONOSPACED;
    }

    /** The code font at a pixel size (Consolas reads best one step larger than Courier). */
    public static Font mono(int style, int size) {
        return new Font(MONO_FAMILY, style, size);
    }

    /** The UI's sans-serif family, for HTML pages. */
    public static String uiFamily() {
        Font f = UIManager.getFont("Label.font");
        return f != null ? f.getFamily() : "SansSerif";
    }

    public static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    // ── tokenizer ───────────────────────────────────────────────────────────
    public enum Kind { PLAIN, KEYWORD, REGISTER, NUMBER, STRING, COMMENT, FUNCTION }

    public static final class Token {
        public final Kind kind;
        public final String text;

        Token(Kind kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    public static Color color(Kind k) {
        switch (k) {
            case KEYWORD:  return KEYWORD;
            case REGISTER: return REGISTER;
            case NUMBER:   return NUMBER;
            case STRING:   return STRING;
            case COMMENT:  return COMMENT;
            case FUNCTION: return FUNCTION;
            default:       return PLAIN;
        }
    }

    /** Splits C source into coloured tokens (line comments, block comments, strings, numbers, words). */
    public static List<Token> tokens(String src) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        int n = src.length();
        StringBuilder plain = new StringBuilder();
        while (i < n) {
            char c = src.charAt(i);
            int start = i;
            Kind kind = null;
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                while (i < n && src.charAt(i) != '\n') i++;
                kind = Kind.COMMENT;
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int e = src.indexOf("*/", i + 2);
                i = e < 0 ? n : e + 2;
                kind = Kind.COMMENT;
            } else if (c == '"' || c == '\'') {
                i++;
                while (i < n && src.charAt(i) != c && src.charAt(i) != '\n') {
                    if (src.charAt(i) == '\\') i++;
                    i++;
                }
                if (i < n && src.charAt(i) == c) i++;
                kind = Kind.STRING;
            } else if (Character.isDigit(c) && (i == 0 || !isWord(src.charAt(i - 1)))) {
                while (i < n && (Character.isLetterOrDigit(src.charAt(i)) || src.charAt(i) == '.')) i++;
                kind = Kind.NUMBER;
            } else if (c == '#' && (i == 0 || src.charAt(i - 1) == '\n')) {
                i++;
                while (i < n && Character.isLetter(src.charAt(i))) i++;
                kind = Kind.KEYWORD;
            } else if (Character.isLetter(c) || c == '_') {
                while (i < n && isWord(src.charAt(i))) i++;
                String w = src.substring(start, i);
                int j = i;
                while (j < n && src.charAt(j) == ' ') j++;
                if (KEYWORDS.contains(w)) {
                    kind = Kind.KEYWORD;
                } else if (j < n && src.charAt(j) == '(') {
                    kind = isRegisterName(w) ? Kind.REGISTER : Kind.FUNCTION;
                } else if (isRegisterName(w)) {
                    kind = Kind.REGISTER;
                } else {
                    kind = Kind.PLAIN;
                }
            } else {
                plain.append(c);
                i++;
                continue;
            }
            if (plain.length() > 0) {
                out.add(new Token(Kind.PLAIN, plain.toString()));
                plain.setLength(0);
            }
            out.add(new Token(kind, src.substring(start, i)));
        }
        if (plain.length() > 0) {
            out.add(new Token(Kind.PLAIN, plain.toString()));
        }
        return out;
    }

    private static boolean isWord(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /** DDRB, PORTB5, UCSR0A, CS10, ADC, OCR1A: upper case letters with digits/underscores. */
    private static boolean isRegisterName(String w) {
        if (w.length() < 2 || !Character.isUpperCase(w.charAt(0))) return false;
        for (int k = 0; k < w.length(); k++) {
            char ch = w.charAt(k);
            if (!(Character.isUpperCase(ch) || Character.isDigit(ch) || ch == '_')) return false;
        }
        return true;
    }

    // ── renderers ───────────────────────────────────────────────────────────
    /** Highlighted HTML (escaped). With nbsp=true, spaces survive outside a pre block. */
    public static String html(String src, boolean nbsp) {
        StringBuilder h = new StringBuilder();
        for (Token t : tokens(src)) {
            String txt = t.text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            if (nbsp) txt = txt.replace(" ", "&nbsp;");
            if (t.kind == Kind.PLAIN) {
                h.append(txt);
            } else {
                h.append("<font color='").append(hex(color(t.kind))).append("'>").append(txt).append("</font>");
            }
        }
        return h.toString();
    }

    /** Replaces the pane's text with highlighted code. */
    public static void apply(JTextPane pane, String src) {
        StyledDocument doc = pane.getStyledDocument();
        try {
            doc.remove(0, doc.getLength());
            for (Token t : tokens(src)) {
                SimpleAttributeSet a = new SimpleAttributeSet();
                StyleConstants.setForeground(a, color(t.kind));
                doc.insertString(doc.getLength(), t.text, a);
            }
        } catch (BadLocationException e) {
            pane.setText(src);
        }
        pane.setCaretPosition(0);
    }

    /** A read-only, highlighted code pane that scrolls sideways instead of wrapping lines. */
    public static JTextPane codePane(int size) {
        JTextPane p = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() == null || getUI().getPreferredSize(this).width <= getParent().getSize().width;
            }
        };
        styleCodePane(p, size);
        return p;
    }

    /** Sets up a read-only code pane: font, background, no line wrapping is up to the caller. */
    public static void styleCodePane(JTextPane pane, int size) {
        pane.setEditable(false);
        pane.setFont(mono(Font.PLAIN, size));
        pane.setBackground(new Color(0x1E1F22));
        pane.setForeground(PLAIN);
        pane.setCaretColor(PLAIN);
    }
}
