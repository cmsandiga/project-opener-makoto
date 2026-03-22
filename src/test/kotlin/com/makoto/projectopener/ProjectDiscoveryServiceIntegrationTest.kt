package com.makoto.projectopener

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.io.File
import java.nio.file.Files

class ProjectDiscoveryServiceIntegrationTest : BasePlatformTestCase() {

    fun testServiceRegisteredCorrectly() {
        val service = ProjectDiscoveryService.getInstance()
        assertNotNull(service)
    }

    fun testEndToEndWithSettings() {
        val tempDir = Files.createTempDirectory("test-roots").toFile()
        try {
            File(tempDir, "project-alpha").mkdir()
            File(tempDir, "project-beta").mkdir()
            File(tempDir, "project-gamma").mkdir()

            val settings = ProjectOpenerSettings.getInstance()
            val originalPaths = settings.projectsRootPaths.toMutableList()
            try {
                settings.projectsRootPaths = mutableListOf(tempDir.absolutePath)

                val service = ProjectDiscoveryService.getInstance()
                val results = service.findProjects("")
                val names = results.map { it.name }

                assertEquals(3, results.size)
                assertTrue(names.contains("project-alpha"))
                assertTrue(names.contains("project-beta"))
                assertTrue(names.contains("project-gamma"))
            } finally {
                settings.projectsRootPaths = originalPaths
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
