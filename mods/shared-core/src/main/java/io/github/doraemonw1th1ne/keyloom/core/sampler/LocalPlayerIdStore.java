package io.github.doraemonw1th1ne.keyloom.core.sampler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Persists a random local-only UUID for playerId without calling Mojang auth/account services.
 */
public final class LocalPlayerIdStore {
    private LocalPlayerIdStore() {}

    public static String loadOrCreate(Path filePath) {
        try {
            if (Files.isRegularFile(filePath)) {
                String existing = Files.readString(filePath, StandardCharsets.UTF_8).trim();
                if (!existing.isEmpty()) {
                    return existing;
                }
            }
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String generated = UUID.randomUUID().toString();
            Files.writeString(filePath, generated + System.lineSeparator(), StandardCharsets.UTF_8);
            return generated;
        } catch (IOException ignored) {
            return "local-" + UUID.randomUUID();
        }
    }
}
