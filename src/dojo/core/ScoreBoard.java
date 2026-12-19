/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.core;

import java.util.ArrayList;
import java.util.List;

/** Shared score / streak counter used by every lab. The score is kept between runs; a streak lasts one session. */
public class ScoreBoard {
    public interface Listener {
        void scoreChanged(ScoreBoard board);
    }

    private final List<Listener> listeners = new ArrayList<Listener>();
    private final Progress progress;
    private int score, streak, bestStreak, solved;

    public ScoreBoard(Progress progress) {
        this.progress = progress;
        load();
    }

    private void load() {
        score = progress.get("score");
        bestStreak = progress.get("bestStreak");
        solved = progress.get("solved");
        streak = 0;
    }

    public Progress progress() { return progress; }

    /** Forgets everything the player has achieved. */
    public void reset() {
        progress.clear();
        load();
        fire();
    }

    public void addListener(Listener l) {
        listeners.add(l);
        l.scoreChanged(this);
    }

    /** Awards points plus a small streak bonus; returns the points actually added. */
    public int correct(int points) {
        streak++;
        solved++;
        bestStreak = Math.max(bestStreak, streak);
        int total = points + Math.min(streak - 1, 5) * 2;
        score += total;
        progress.saveScore(score, bestStreak, solved);
        fire();
        return total;
    }

    public void wrong() {
        streak = 0;
        fire();
    }

    public int getScore() { return score; }
    public int getStreak() { return streak; }

    public String summary() {
        return "Score " + score + "    Streak " + streak + " (best " + bestStreak + ")    Solved " + solved;
    }

    private void fire() {
        for (Listener l : listeners) l.scoreChanged(this);
    }
}
