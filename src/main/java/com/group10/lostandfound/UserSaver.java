package com.group10.lostandfound;

import java.io.IOException;
import java.util.List;

/** Persistence callback used by AuthenticationService without coupling it to CSV. */
@FunctionalInterface
public interface UserSaver {
    void save(List<User> users) throws IOException;
}
