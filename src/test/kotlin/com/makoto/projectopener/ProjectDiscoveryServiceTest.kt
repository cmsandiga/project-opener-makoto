package com.makoto.projectopener

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProjectDiscoveryServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val service = ProjectDiscoveryService()

    private fun scan(vararg roots: File, pattern: String = ""): List<ProjectInfo> {
        return service.findProjectsInRoots(roots.toList(), pattern)
    }

    @Test
    fun rootWithIdeaDoesNotBlockScanning() {
        val root = tempFolder.newFolder("root")
        File(root, ".idea").mkdir()
        File(root, "proj-a").mkdir()
        File(root, "proj-b").mkdir()
        File(root, "proj-c").mkdir()

        val results = scan(root)
        val names = results.map { it.name }.sorted()

        assertEquals(3, results.size)
        assertEquals(listOf("proj-a", "proj-b", "proj-c"), names)
    }

    @Test
    fun directChildrenAlwaysAppear() {
        val root = tempFolder.newFolder("root")
        File(root, "app-one").mkdir()
        File(root, "app-two").mkdir()
        File(root, "app-three").mkdir()

        val results = scan(root)

        assertEquals(3, results.size)
    }

    @Test
    fun hiddenDirsFilteredAtDepth1() {
        val root = tempFolder.newFolder("root")
        File(root, ".git").mkdir()
        File(root, ".idea").mkdir()
        File(root, ".hidden").mkdir()
        File(root, "real-project").mkdir()

        val results = scan(root)

        assertEquals(1, results.size)
        assertEquals("real-project", results[0].name)
    }

    @Test
    fun buildDirsFilteredAtDepth1() {
        val root = tempFolder.newFolder("root")
        File(root, "node_modules").mkdir()
        File(root, "build").mkdir()
        File(root, "target").mkdir()
        File(root, "real-project").mkdir()

        val results = scan(root)

        assertEquals(1, results.size)
        assertEquals("real-project", results[0].name)
    }

    @Test
    fun filesInRootNotReturnedAsProjects() {
        val root = tempFolder.newFolder("root")
        File(root, "README.md").createNewFile()
        File(root, "notes.txt").createNewFile()
        File(root, "my-project").mkdir()

        val results = scan(root)

        assertEquals(1, results.size)
        assertEquals("my-project", results[0].name)
    }
}
