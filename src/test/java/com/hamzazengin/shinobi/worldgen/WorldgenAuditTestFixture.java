package com.hamzazengin.shinobi.worldgen;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Shared resource directory constants for worldgen structure audit tests.
 */
final class WorldgenAuditTestFixture {

    static final Path TEMPLATE_POOL_DIR = Paths.get("src/main/resources/data/shinobi/worldgen/template_pool");
    static final Path DATA_DIR = Paths.get("src/main/resources/data");

    private WorldgenAuditTestFixture() {
    }
}
