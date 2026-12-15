package com.mowtiie.writa.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 1 → 2: notebooks and tags become tables of their own, and a note can be filed in a notebook. Notes keep their
 * rows; every note starts in no notebook. The SQL is the one in `schemas/…/2.json`.
 */
val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE `notes` ADD COLUMN `notebook_id` TEXT")
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `notebooks` (`id` TEXT NOT NULL, `parent_id` TEXT, " +
                    "`created_at` TEXT NOT NULL, `updated_at` TEXT, `deleted_at` TEXT, `payload` TEXT NOT NULL, " +
                    "`dirty` INTEGER NOT NULL DEFAULT 0, `version` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))",
            )
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `tags` (`id` TEXT NOT NULL, `created_at` TEXT NOT NULL, " +
                    "`updated_at` TEXT, `deleted_at` TEXT, `payload` TEXT NOT NULL, " +
                    "`dirty` INTEGER NOT NULL DEFAULT 0, `version` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))",
            )
        }
    }
