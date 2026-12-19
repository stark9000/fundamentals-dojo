/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.learn;

import dojo.theme.Syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Markdown subset the lessons use (from BitBench), rendered to Swing's HTML 3.2:
 * paragraphs, ### headings, - and 1. lists, pipe tables (with \| escapes), ``` code fences,
 * **bold**, *italic*, `code`, and "@@GO target|text" lines that become links to a lab.
 */
public final class Markdown {

    static final String TEXT = Syntax.hex(Syntax.READ);
    static final String DIM = Syntax.hex(Syntax.READ_DIM);
    static final String CODE = Syntax.hex(Syntax.PLAIN);
    static final String CODE_BG = Syntax.hex(Syntax.CODE_BG);
    static final String LINK = Syntax.hex(Syntax.LINK);
    static final String HEAD = Syntax.hex(Syntax.READ_HEAD);

    private static final Pattern OL = Pattern.compile("^(\\d+)\\.\\s+(.*)$");

    private Markdown() { }

    public static String toHtml(String md) {
        String[] lines = md.split("\n", -1);
        StringBuilder h = new StringBuilder();
        int i = 0;
        while (i < lines.length) {
            String l = lines[i];
            String t = l.trim();
            if (t.isEmpty()) {
                i++;
                continue;
            }
            if (t.startsWith("@@GO ")) {
                String[] go = t.substring(5).split("\\|", 2);
                h.append("<p><a href='go:").append(esc(go[0].trim())).append("'><font color='").append(LINK).append("'><b>").append(esc(go[1].trim())).append("</b></font></a></p>");
                i++;
                continue;
            }
            if (t.startsWith("```")) {
                StringBuilder code = new StringBuilder();
                i++;
                while (i < lines.length && !lines[i].trim().startsWith("```")) {
                    code.append(lines[i]).append('\n');
                    i++;
                }
                i++;
                // not <pre>: Swing's pre adds blank lines around inline colour tags
                String src = code.toString().replaceAll("\\n+$", "");
                h.append("<div style='font-family:").append(Syntax.MONO_FAMILY).append("; font-size:10pt; color:").append(CODE)
                 .append("; background-color:").append(CODE_BG).append("; margin-top:4px; margin-bottom:4px; padding:6px'>")
                 .append(Syntax.html(src, true).replace("\n", "<br>")).append("</div>");
                continue;
            }
            if (t.startsWith("#")) {
                String txt = t.replaceFirst("^#+\\s*", "");
                h.append("<p style='margin-top:18px; color:").append(HEAD).append("'><b>").append(inline(txt)).append("</b></p>");
                i++;
                continue;
            }
            if (t.startsWith("|")) {
                List<String> rows = new ArrayList<>();
                while (i < lines.length && lines[i].trim().startsWith("|")) {
                    rows.add(lines[i].trim());
                    i++;
                }
                h.append(table(rows));
                continue;
            }
            if (t.startsWith("- ") || OL.matcher(t).matches()) {
                boolean ordered = !t.startsWith("- ");
                h.append(ordered ? "<ol style='margin-top:2px'>" : "<ul style='margin-top:2px'>");
                while (i < lines.length) {
                    String lt = lines[i].trim();
                    Matcher m = OL.matcher(lt);
                    String item;
                    if (!ordered && lt.startsWith("- ")) item = lt.substring(2);
                    else if (ordered && m.matches()) item = m.group(2);
                    else break;
                    i++;
                    while (i < lines.length && lines[i].startsWith("   ") && !lines[i].trim().isEmpty()
                            && !lines[i].trim().startsWith("- ") && !OL.matcher(lines[i].trim()).matches()) {
                        item += " " + lines[i].trim();
                        i++;
                    }
                    h.append("<li>").append(inline(item)).append("</li>");
                }
                h.append(ordered ? "</ol>" : "</ul>");
                continue;
            }
            StringBuilder p = new StringBuilder(t);
            i++;
            while (i < lines.length && !lines[i].trim().isEmpty() && !lines[i].trim().startsWith("|")
                    && !lines[i].trim().startsWith("```") && !lines[i].trim().startsWith("- ")
                    && !lines[i].trim().startsWith("#") && !lines[i].trim().startsWith("@@")
                    && !OL.matcher(lines[i].trim()).matches()) {
                p.append(' ').append(lines[i].trim());
                i++;
            }
            h.append("<p style='margin-top:7px'>").append(inline(p.toString())).append("</p>");
        }
        return h.toString();
    }

    private static String table(List<String> rows) {
        StringBuilder h = new StringBuilder("<table cellpadding='3' cellspacing='0' border='0' style='margin:4px 0'>");
        boolean header = true;
        for (String r : rows) {
            if (r.matches("^\\|[\\s\\-:|]+\\|?$")) {
                continue;                               // the --- separator row
            }
            List<String> cells = splitRow(r);
            h.append("<tr>");
            for (String c : cells) {
                if (header) {
                    h.append("<td style='color:").append(DIM).append("; border-bottom:1px solid #43454a'><b>")
                     .append(inline(c)).append("</b></td>");
                } else {
                    h.append("<td valign='top' style='border-bottom:1px solid #2b2d30'>").append(inline(c)).append("</td>");
                }
            }
            h.append("</tr>");
            header = false;
        }
        return h.append("</table>").toString();
    }

    private static List<String> splitRow(String r) {
        String s = r.trim();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|") && !s.endsWith("\\|")) s = s.substring(0, s.length() - 1);
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int k = 0; k < s.length(); k++) {
            char ch = s.charAt(k);
            if (ch == '\\' && k + 1 < s.length() && s.charAt(k + 1) == '|') {
                cur.append('|');
                k++;
            } else if (ch == '|') {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        out.add(cur.toString().trim());
        return out;
    }

    /** **bold**, *italic*, `code` on escaped text. */
    static String inline(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '`') {
                int j = s.indexOf('`', i + 1);
                if (j > i) {
                    out.append("<code style='font-family:").append(Syntax.MONO_FAMILY).append("; font-size:10pt; color:").append(CODE).append("'>")
                       .append(Syntax.html(s.substring(i + 1, j), false)).append("</code>");
                    i = j + 1;
                    continue;
                }
            }
            if (s.startsWith("**", i)) {
                int j = s.indexOf("**", i + 2);
                if (j > i) {
                    out.append("<b>").append(inline(s.substring(i + 2, j))).append("</b>");
                    i = j + 2;
                    continue;
                }
            }
            if (c == '*' && i + 1 < s.length() && s.charAt(i + 1) != ' ') {
                int j = s.indexOf('*', i + 1);
                if (j > i + 1) {
                    out.append("<i>").append(inline(s.substring(i + 1, j))).append("</i>");
                    i = j + 1;
                    continue;
                }
            }
            if (c == '\\' && i + 1 < s.length() && "|*`".indexOf(s.charAt(i + 1)) >= 0) {
                out.append(s.charAt(i + 1));
                i += 2;
                continue;
            }
            out.append(esc(String.valueOf(c)));
            i++;
        }
        return out.toString();
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static String page(String body) {
        return "<html><body style='font-family:" + Syntax.uiFamily() + "; font-size:" + Syntax.pt(13) + "pt; color:" + TEXT + "'>"
                + body.replace("font-size:10pt;", "font-size:" + Syntax.pt(13) + "pt;") + "</body></html>";
    }
}
