/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.core;

/** Everything the player has achieved, saved in FundamentalsDojo-progress.properties in the app folder. */
public class Progress {
    /** Level states. */
    public static final int OPEN = 0, WITH_HINT = 1, CLEAN = 2;

    private final PropsFile file = new PropsFile("FundamentalsDojo-progress.properties", "Fundamentals Dojo progress");

    /** True the very first time the app runs (or after the progress file was deleted). */
    public boolean isNew() { return !file.exists(); }

    public int get(String key) { return Math.max(0, file.getInt(key, 0)); }

    public int level(String id) { return Math.min(CLEAN, get("level." + id)); }

    /** Remembers the best result for a level. */
    public void levelSolved(String id, boolean withHint) {
        file.set("level." + id, Math.max(level(id), withHint ? WITH_HINT : CLEAN));
        file.save();
    }

    public int levelsSolved(String[] ids) {
        int n = 0;
        for (String id : ids) if (level(id) != OPEN) n++;
        return n;
    }

    public void count(String key) {
        file.set(key, get(key) + 1);
        file.save();
    }

    void saveScore(int score, int best, int solved) {
        file.set("score", score);
        file.set("bestStreak", best);
        file.set("solved", solved);
        file.save();
    }

    void clear() {
        file.removeAll("");
        file.save();
    }

    public String path() { return file.path(); }
    public boolean saveFailed() { return file.saveFailed(); }
}
