package com.bioskop.service;

import com.bioskop.model.User;

/** Menyimpan user yang sedang login (satu sesi per aplikasi desktop). */
public final class SessionManager {
    private static User current;

    private SessionManager() {}

    public static User getCurrent() { return current; }
    public static boolean isLoggedIn() { return current != null; }
    static void set(User user) { current = user; }
    public static void clear() { current = null; }
}
