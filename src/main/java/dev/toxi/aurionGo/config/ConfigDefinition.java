package dev.toxi.aurionGo.config;

import java.util.List;

public record ConfigDefinition(
    String id,
    String fileName,
    List<ConfigMigration> migrations
) {

    public ConfigDefinition(String id, String fileName) {
        this(id, fileName, List.of());
    }
}
