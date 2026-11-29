package com.group10.lostandfound;

import java.io.IOException;
import java.util.List;

/**
 * Defines how registered users are saved.
 */
@FunctionalInterface
public interface UserSaver {

    /**
     * Saves the supplied user records.
     *
     * @param users users to save
     * @throws IOException if saving fails
     */
    void save(List<User> users) throws IOException;
}