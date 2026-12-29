package com.gmail.nossr50.util.scoreboards;

/** Chat, sidebar and database queries must refer to the same leaderboard positions. */
public final class LeaderboardPage {
    public static final int SIZE = 10;
    private LeaderboardPage() {}

    public static long first(int page) {
        return (page - 1L) * SIZE + 1L;
    }
}
