package com.noop.data

import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/**
 * The committed Room schema export must match what Room generates from the entities.
 *
 * This fork has no migration chain (its schema starts at version 1), so the export is not a release
 * input for upgrades; it is a review surface. An entity edit changes the export, so the diff shows up
 * in the PR instead of silently changing the on-disk shape.
 */
class WhoopDatabaseSchemaTest {

    @Test
    fun currentGeneratedSchemaIsCommitted() {
        val asset = "${WhoopDatabase::class.java.canonicalName}/${WhoopDatabase.SCHEMA_VERSION}.json"
        val committed = checkNotNull(javaClass.classLoader?.getResourceAsStream("roomSchemas/$asset")) {
            "committed Room schema missing: roomSchemas/$asset"
        }.use { it.readBytes() }
        val generatedRoot = checkNotNull(System.getProperty("room.schemaLocation")) {
            "room.schemaLocation is not configured by app/build.gradle.kts"
        }
        val generated = Files.readAllBytes(Path.of(generatedRoot).resolve(asset))

        assertArrayEquals(
            "The committed v${WhoopDatabase.SCHEMA_VERSION} schema must exactly match Room's export",
            generated,
            committed,
        )
    }

}
