package org.example.core;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class UserMapping {
    private static final int MAX_USER_LENGTH = 8;
    private static final int MAX_USER_COUNT = 4;

    private final String[] users = new String[MAX_USER_COUNT];
    private final byte[][] userBytes = new byte[MAX_USER_COUNT][MAX_USER_LENGTH];

    public UserMapping(List<String> users) {
        alignUsers(users);
    }

    private void alignUsers(List<String> users) {
        for (String user : users) {
            int usrIndex = Integer.parseInt(user.substring(3));
            this.users[usrIndex] = user;
            this.userBytes[usrIndex] = user.getBytes(StandardCharsets.UTF_8);
        }
    }

    public byte[] getUserBytes(final int userIndex) {
        return userBytes[userIndex];
    }

    public int getUserIndex(String user) {
        return Integer.parseInt(user.substring(3));
    }
}
