package com.projectblueprint.storage;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Room Data Access Object for saved Blueprint projects.
 */
@Dao
public interface ProjectDao {
    @Query("SELECT * FROM blueprint_projects ORDER BY updatedAt DESC")
    List<BlueprintProject> getAllProjects();

    @Query("SELECT * FROM blueprint_projects WHERE projectUuid = :uuid LIMIT 1")
    BlueprintProject getByUuid(String uuid);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(BlueprintProject project);

    @Delete
    void delete(BlueprintProject project);
}
