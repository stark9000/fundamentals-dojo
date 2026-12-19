/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.learn;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The short lessons: UTF-8 Markdown files in resources/lessons, listed in index.txt in reading order.
 * The first line of each file is its title ("# Title").
 */
public final class Lessons {
    private static final String DIR = "/dojo/resources/lessons/";

    public static final class Lesson {
        public final String id, title, html;

        Lesson(String id, String title, String html) {
            this.id = id;
            this.title = title;
            this.html = html;
        }

        @Override public String toString() { return title; }
    }

    private Lessons() {}

    public static List<Lesson> loadAll() {
        List<Lesson> out = new ArrayList<Lesson>();
        for (String line : read("index.txt").split("\n")) {
            String id = line.trim();
            if (id.isEmpty() || id.startsWith("#")) continue;
            String text = read(id + ".md");
            int nl = text.indexOf('\n');
            if (nl < 0) continue;       // missing file: skip it rather than stop the app
            out.add(new Lesson(id, text.substring(0, nl).replaceFirst("^#\\s*", "").trim(), Markdown.toHtml(text.substring(nl + 1))));
        }
        return Collections.unmodifiableList(out);
    }

    private static String read(String name) {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = Lessons.class.getResourceAsStream(DIR + name)) {
            if (in == null) return "";
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) sb.append(l).append('\n');
        } catch (IOException e) {
            return "";
        }
        return sb.toString();
    }
}
