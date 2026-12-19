/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Properties;

/**
 * A small key/value file in the folder the app runs from. Nothing goes to the registry or the user
 * profile. If the folder is read-only the app still works, but forgets the values when it closes.
 */
public class PropsFile {
    private static boolean memoryOnly;

    private final File file;
    private final String comment;
    private final Properties p = new Properties();
    private boolean saveFailed;

    public PropsFile(String name, String comment) {
        this.file = new File(System.getProperty("user.dir", "."), name);
        this.comment = comment;
        if (!memoryOnly && file.isFile()) {
            try (InputStream in = new FileInputStream(file)) {
                p.load(in);
            } catch (IOException | IllegalArgumentException ignored) {
                // unreadable or damaged file: start with the defaults
            }
        }
    }

    public int getInt(String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public double getDouble(String key, double def) {
        try {
            return Double.parseDouble(p.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Sets a value in memory; call {@link #save()} afterwards. */
    public void set(String key, Object value) { p.setProperty(key, String.valueOf(value)); }

    public void removeAll(String prefix) {
        for (String k : new ArrayList<String>(p.stringPropertyNames())) {
            if (k.startsWith(prefix)) p.remove(k);
        }
    }

    public String getString(String key, String def) { return p.getProperty(key, def); }

    /** From now on nothing is read from or written to disk: for demo recordings, which must not touch real progress. */
    public static void useMemoryOnly() { memoryOnly = true; }

    public boolean exists() { return !memoryOnly && file.isFile(); }
    public String path() { return file.getAbsolutePath(); }
    public boolean saveFailed() { return saveFailed; }

    /** Writes a temporary file next to the real one and swaps it in, so a crash can't leave half a file. */
    public void save() {
        if (memoryOnly) return;
        File tmp = new File(file.getPath() + ".new");
        try {
            try (OutputStream out = new FileOutputStream(tmp)) {
                p.store(out, comment);
            }
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            saveFailed = false;
        } catch (IOException e) {
            saveFailed = true;
            tmp.delete();
        }
    }
}
