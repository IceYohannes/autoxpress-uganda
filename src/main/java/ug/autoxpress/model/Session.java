package ug.autoxpress.model;

/** Remembers who is logged in, so any screen can ask "who is the user?". */
public final class Session {

    private static Employee current;

    private Session() { }

    public static void login(Employee e) { current = e; }

    public static void logout() { current = null; }

    public static Employee user() { return current; }
}
