package com.taskplanner.security;

/**
 * Holds the authenticated SQLite user_id for the current HTTP request thread.
 */
public final class CurrentUserContext {

    private static final ThreadLocal<Integer> CURRENT_USER_ID = new ThreadLocal<>();

    private CurrentUserContext() {}

    public static void setUserId(Integer userId) {
        if (userId == null) {
            CURRENT_USER_ID.remove();
        } else {
            CURRENT_USER_ID.set(userId);
        }
    }

    public static Integer getUserId() {
        return CURRENT_USER_ID.get();
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
    }
}
