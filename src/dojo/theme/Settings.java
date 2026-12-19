/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import dojo.core.PropsFile;

/** Look-and-feel settings (text size, divider positions), kept in FundamentalsDojo.properties in the app folder. */
public final class Settings {
    private static final PropsFile FILE = new PropsFile("FundamentalsDojo.properties", "Fundamentals Dojo settings");

    private Settings() {}

    public static int getInt(String key, int def) { return FILE.getInt(key, def); }

    public static double getDouble(String key, double def) { return FILE.getDouble(key, def); }

    public static void putInt(String key, int v) {
        FILE.set(key, v);
        FILE.save();
    }

    public static void putDouble(String key, double v) {
        FILE.set(key, v);
        FILE.save();
    }

    public static void removeAll(String prefix) {
        FILE.removeAll(prefix);
        FILE.save();
    }
}
