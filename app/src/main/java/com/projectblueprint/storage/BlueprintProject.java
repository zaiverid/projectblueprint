package com.projectblueprint.storage;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Room Entity storing metadata for locally saved Blueprint projects.
 * The full graph payload is stored as a JSON file referenced by filePath.
 */
@Entity(
        tableName = "blueprint_projects",
        indices = {@Index(value = {"projectUuid"}, unique = true)}
)
public class BlueprintProject {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String projectUuid;

    @NonNull
    public String name;

    @NonNull
    public String filePath;

    public int nodeCount;
    public int connectorCount;
    public long updatedAt;

    public BlueprintProject(
            @NonNull String projectUuid,
            @NonNull String name,
            @NonNull String filePath,
            int nodeCount,
            int connectorCount,
            long updatedAt
    ) {
        this.projectUuid = projectUuid;
        this.name = name;
        this.filePath = filePath;
        this.nodeCount = nodeCount;
        this.connectorCount = connectorCount;
        this.updatedAt = updatedAt;
    }
}
