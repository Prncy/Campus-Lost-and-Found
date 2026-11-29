
package com.group10.lostandfound;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class UserCsvStorage {

    private static final String HEADER =
            "userId,fullName,email,role,salt,passwordHash,approved";

    private final Path usersFile;

    /**
     * Uses users.csv in the application's working directory.
     */
    public UserCsvStorage() {
        this(Paths.get("users.csv"));
    }

    /**
     * Allows a custom file path, useful for testing.
     */
    public UserCsvStorage(Path usersFile) {
        if (usersFile == null) {
            throw new IllegalArgumentException("File path cannot be null.");
        }

        this.usersFile = usersFile;
    }

    /**
     * Loads all saved users from users.csv.
     * Creates the file with a header if it does not exist.
     */
    public List<User> loadUsers() throws IOException {

        ensureFileExists();

        List<String> lines =
                Files.readAllLines(usersFile, StandardCharsets.UTF_8);

        List<User> users = new ArrayList<>();

        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Invalid users.csv header.");
        }

        for (int i = 1; i < lines.size(); i++) {

            String line = lines.get(i);

            if (line.trim().isEmpty()) {
                continue;
            }

            try {
                String[] fields = line.split(",", -1);

                if (fields.length != 7) {
                    throw new IllegalArgumentException(
                            "Expected exactly 7 fields."
                    );
                }

                String userId = decode(fields[0]);
                String fullName = decode(fields[1]);
                String email = decode(fields[2]);
                UserRole role = UserRole.valueOf(decode(fields[3]));
                String salt = decode(fields[4]);
                String passwordHash = decode(fields[5]);
                String approvedValue = decode(fields[6]);

                if (!"true".equalsIgnoreCase(approvedValue)
                        && !"false".equalsIgnoreCase(approvedValue)) {
                    throw new IllegalArgumentException(
                            "Invalid approval value."
                    );
                }

                boolean approved = Boolean.parseBoolean(approvedValue);

                User user = new User(
                        userId,
                        fullName,
                        email,
                        salt,
                        passwordHash,
                        role,
                        approved
                );

                users.add(user);

            } catch (IllegalArgumentException ex) {
                throw new IOException(
                        "Invalid data in users.csv at line " + (i + 1)
                                + ": " + ex.getMessage(),
                        ex
                );
            }
        }

        return users;
    }

    /**
     * Saves all users to users.csv.
     */
    public void saveUsers(List<User> users) throws IOException {

        if (users == null) {
            throw new IllegalArgumentException("Users list cannot be null.");
        }

        Path parent = usersFile.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        List<String> lines = new ArrayList<>();
        lines.add(HEADER);

        for (User user : users) {

            lines.add(
                    encode(user.getUserId()) + ","
                    + encode(user.getFullName()) + ","
                    + encode(user.getEmail()) + ","
                    + encode(user.getRole().name()) + ","
                    + encode(user.getSalt()) + ","
                    + encode(user.getPasswordHash()) + ","
                    + encode(Boolean.toString(user.isApproved()))
            );
        }

        Path temporaryFile =
                usersFile.resolveSibling(usersFile.getFileName() + ".tmp");

        try {
            Files.write(
                    temporaryFile,
                    lines,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );

            try {
                Files.move(
                        temporaryFile,
                        usersFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(
                        temporaryFile,
                        usersFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    /**
     * Creates users.csv and its parent directory when necessary.
     */
    private void ensureFileExists() throws IOException {

        Path parent = usersFile.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (Files.notExists(usersFile)) {
            Files.write(
                    usersFile,
                    List.of(HEADER),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW
            );
        } else if (Files.size(usersFile) == 0) {
            Files.write(
                    usersFile,
                    List.of(HEADER),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        }
    }

    /**
     * Encodes a field so commas and special characters
     * cannot break the CSV structure.
     */
    private String encode(String value) {
        return Base64.getEncoder().encodeToString(
                value.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Decodes a previously encoded CSV field.
     */
    private String decode(String value) {
        return new String(
                Base64.getDecoder().decode(value),
                StandardCharsets.UTF_8
        );
    }
}
