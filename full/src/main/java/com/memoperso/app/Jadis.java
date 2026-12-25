package com.memoperso.app;

/** Même interface native que le moteur de l’édition Compose. */
public final class Jadis {
    static { System.loadLibrary("jadis"); }
    public static native int age(int year, int now, int before);
    public static native int firstStory(int month, int day, int size);
    public static native int streak(int days, int previous);
    public static native int widget(int requested, int count, int minutes, int details);
    public static native int turn(int current, int step, int count);
    public static native int reminder(int hour, int now);
}
