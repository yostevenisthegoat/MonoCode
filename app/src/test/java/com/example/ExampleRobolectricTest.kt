package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.extensions.ExtensionManager
import com.example.core.filesystem.WorkspaceManager
import com.example.core.git.GitEngine
import com.example.core.plugins.PluginEngine
import com.example.data.local.MonoDatabase
import com.example.domain.model.ProjectTemplateId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name is MonoCodes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MonoCodes", appName)
    }

    @Test
    fun `workspace manager creates template project, searches, and jgit commits`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wsManager = WorkspaceManager(context)
        val ws = wsManager.createLocalProject("demo_kt", ProjectTemplateId.KOTLIN).getOrThrow()
        val tree = wsManager.loadFileTree(ws).getOrThrow()
        assertTrue(tree.any { it.name == "src" })

        val hits = wsManager.searchInWorkspace(tree, "MonoCodes", caseSensitive = true, useRegex = false)
        assertTrue(hits.isNotEmpty())

        val db = MonoDatabase.getInstance(context)
        val git = GitEngine(db.gitCredentialDao())
        git.initRepository(ws.pathOrUri).getOrThrow()
        git.stageAll(ws.pathOrUri).getOrThrow()
        git.commit(ws.pathOrUri, "Initial MonoCodes commit", "Tester", "test@monocodes.local").getOrThrow()

        val state = git.inspectRepository(ws.pathOrUri, isSafTree = false)
        assertTrue(state.isInitialized)
        assertEquals(1, state.commits.size)
        assertEquals("Initial MonoCodes commit", state.commits.first().message)
    }

    @Test
    fun `database seeds 10 bundled plugins and expanded extensions`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MonoDatabase.getInstance(context)
        val pluginEngine = PluginEngine(db.pluginDao())
        pluginEngine.seedBundledPlugins()
        val plugins = db.pluginDao().observePlugins().first()
        assertEquals(10, plugins.size)

        val extManager = ExtensionManager(context, db.extensionDao())
        extManager.seedBundledExtensionsIfNeeded()
        val extensions = extManager.extensionsFlow.first()
        assertTrue(extensions.size >= 14)

        val rawJson = "{\n  \"z\": 1,\n  \"a\": 2\n}"
        val minified = PluginEngine.minifyJson(rawJson).getOrThrow()
        assertEquals("{\"z\":1,\"a\":2}", minified)

        val sorted = PluginEngine.sortJsonKeys(rawJson, 2).getOrThrow()
        assertTrue(sorted.indexOf("\"a\"") < sorted.indexOf("\"z\""))
    }
}
