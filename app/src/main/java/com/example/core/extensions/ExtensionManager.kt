package com.example.core.extensions

import android.content.Context
import android.net.Uri
import com.example.data.local.ExtensionDao
import com.example.data.local.ExtensionEntity
import com.example.domain.model.ExtensionKind
import com.example.domain.model.ExtensionUiModel
import com.example.domain.model.SnippetDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ExtensionManager(
    private val context: Context,
    private val extensionDao: ExtensionDao,
) {
    val extensionsFlow: Flow<List<ExtensionUiModel>> = extensionDao.observeExtensions().map { list ->
        list.map { it.toUiModel() }
    }

    suspend fun seedBundledExtensionsIfNeeded() = withContext(Dispatchers.IO) {
        val existingIds = extensionDao.getAllExtensionIds().toSet()
        val now = System.currentTimeMillis()
        val bundled = listOf(
            ExtensionEntity(
                id = "mono.theme.void",
                name = "Mono Void Theme",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Ultra-dark obsidian canvas (#070709) with crisp monochrome syntax tokens.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "mono_void").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now,
            ),
            ExtensionEntity(
                id = "mono.theme.vs_dark_plus",
                name = "VS Dark+ Studio Theme",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Classic VS Code Dark+ inspired syntax colors (#1E1E1E) tuned for mobile readability.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "vs_dark_plus").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 5,
            ),
            ExtensionEntity(
                id = "mono.theme.nordic",
                name = "Nordic Frost Theme",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Cool arctic slate studio palette (#16181D) with crisp frost cyan accents.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "nordic_mono").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 8,
            ),
            ExtensionEntity(
                id = "mono.theme.carbon",
                name = "Mono Carbon Theme",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Balanced charcoal-slate studio surface (#0E0E11) for extended coding sessions.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "mono_carbon").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 10,
            ),
            ExtensionEntity(
                id = "mono.theme.graphite",
                name = "Mono Graphite Theme",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Soft graphite surface (#121316) optimized for daylight readability.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "mono_graphite").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 20,
            ),
            ExtensionEntity(
                id = "mono.theme.contrast",
                name = "Mono High Contrast",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Pure #000000 OLED black with maximum contrast borders and pure white identifiers.",
                kind = ExtensionKind.THEME.name,
                permissionsJson = JSONArray(listOf("THEME_OVERRIDE")).toString(),
                payloadJson = JSONObject().put("paletteId", "mono_contrast").toString(),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 30,
            ),
            ExtensionEntity(
                id = "mono.snippets.compose",
                name = "Kotlin & Compose Snippets",
                version = "1.2.0",
                author = "Mono Ecosystem",
                description = "Compose functions, ViewModel StateFlows, Coroutine launch blocks, and Sealed UI states.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("comp", "@Composable\nfun ComponentName(modifier: Modifier = Modifier) {\n    \n}", "Jetpack Compose function" to "KOTLIN"),
                    Triple("stflow", "private val _uiState = MutableStateFlow(UiState())\nval uiState: StateFlow<UiState> = _uiState.asStateFlow()", "MutableStateFlow + StateFlow" to "KOTLIN"),
                    Triple("sealedui", "sealed interface UiState {\n    data object Loading : UiState\n    data class Success(val data: String) : UiState\n    data class Error(val message: String) : UiState\n}", "Sealed UI State" to "KOTLIN"),
                    Triple("vml", "viewModelScope.launch {\n    \n}", "Coroutine launch in ViewModel" to "KOTLIN"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 40,
            ),
            ExtensionEntity(
                id = "mono.snippets.python",
                name = "Python 3 Productivity Pack",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Dataclasses, async functions, pytest tests, context managers, and argparse CLI templates.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("pydc", "from dataclasses import dataclass\n\n@dataclass\nclass Item:\n    id: str\n    name: str", "Python dataclass" to "PYTHON"),
                    Triple("adef", "async def fetch_data(url: str) -> dict:\n    return {}", "Async Python function" to "PYTHON"),
                    Triple("pytest", "def test_behavior() -> None:\n    assert True", "Pytest unit test" to "PYTHON"),
                    Triple("tryex", "try:\n    pass\nexcept Exception as exc:\n    print(f\"Error: {exc}\")", "Try/Except block" to "PYTHON"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 50,
            ),
            ExtensionEntity(
                id = "mono.snippets.web_ts",
                name = "TypeScript, JS & React Pack",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Async fetch helpers, TypeScript interfaces, ES module exports, and DOM event listeners.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("iface", "export interface Props {\n  id: string;\n  label: string;\n}", "TypeScript interface" to "TYPESCRIPT"),
                    Triple("afetch", "async function fetchJson<T>(url: string): Promise<T> {\n  const res = await fetch(url);\n  if (!res.ok) throw new Error(res.statusText);\n  return res.json() as Promise<T>;\n}", "Typed fetch helper" to "TYPESCRIPT"),
                    Triple("ael", "document.addEventListener(\"DOMContentLoaded\", () => {\n  \n});", "DOMContentLoaded listener" to "JAVASCRIPT"),
                    Triple("tryc", "try {\n  \n} catch (err) {\n  console.error(err);\n}", "Try/Catch error handler" to "JAVASCRIPT"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 60,
            ),
            ExtensionEntity(
                id = "mono.snippets.html_css",
                name = "HTML5 & Modern CSS Grid Pack",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Responsive CSS Grid/Flexbox rules, dark CSS variables, and semantic HTML5 sections.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("flexc", "display: flex;\nalign-items: center;\njustify-content: center;\ngap: 12px;", "Flexbox center layout" to "CSS"),
                    Triple("gridauto", "display: grid;\ngrid-template-columns: repeat(auto-fit, minmax(240px, 1fr));\ngap: 16px;", "Responsive CSS Grid" to "CSS"),
                    Triple("card", "<section class=\"card\">\n  <h2>Title</h2>\n  <p>Description</p>\n</section>", "Semantic HTML card" to "HTML"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 70,
            ),
            ExtensionEntity(
                id = "mono.snippets.rust_go",
                name = "Rust & Go Systems Pack",
                version = "1.1.0",
                author = "Mono Ecosystem",
                description = "Rust Result/match/test modules and Go HTTP handler & error-check boilerplate.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("rtest", "#[cfg(test)]\nmod tests {\n    use super::*;\n\n    #[test]\n    fn it_works() {\n        assert_eq!(2 + 2, 4);\n    }\n}", "Rust unit test module" to "RUST"),
                    Triple("rmatch", "match result {\n    Ok(val) => println!(\"{:?}\", val),\n    Err(e) => eprintln!(\"Error: {}\", e),\n}", "Rust Result match" to "RUST"),
                    Triple("gerr", "if err != nil {\n\treturn err\n}", "Go error check" to "GO"),
                    Triple("ghttp", "func handler(w http.ResponseWriter, r *http.Request) {\n\tfmt.Fprintln(w, \"ok\")\n}", "Go HTTP handler" to "GO"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 80,
            ),
            ExtensionEntity(
                id = "mono.snippets.c_cpp",
                name = "C & C++ Native Pack",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Header include guards, C++ RAII classes, and vector/iostream loops.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("guard", "#ifndef HEADER_H\n#define HEADER_H\n\n#endif", "C/C++ header guard" to "C"),
                    Triple("cppmain", "#include <iostream>\n\nint main() {\n    std::cout << \"MonoCodes\" << std::endl;\n    return 0;\n}", "C++ main entry" to "CPP"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 90,
            ),
            ExtensionEntity(
                id = "mono.snippets.git_shell",
                name = "Bash & Shell Scripting Pack",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Strict POSIX shell headers, argument loops, and file existence checks.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("shhead", "#!/system/bin/sh\nset -eu\n", "Android shell header" to "SHELL"),
                    Triple("shif", "if [ -f \"\$FILE\" ]; then\n  echo \"Found\"\nfi", "POSIX file check" to "SHELL"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 100,
            ),
            ExtensionEntity(
                id = "mono.snippets.json_md",
                name = "Markdown Docs & JSON Config Pack",
                version = "1.0.0",
                author = "Mono Ecosystem",
                description = "Markdown tables, task lists, collapsible details, and package/config JSON schemas.",
                kind = ExtensionKind.SNIPPETS.name,
                permissionsJson = JSONArray(listOf("EDITOR_SNIPPETS")).toString(),
                payloadJson = snippetsPayload(
                    Triple("mdtable", "| Column A | Column B |\n| -------- | -------- |\n| Value 1  | Value 2  |", "Markdown table" to "MARKDOWN"),
                    Triple("mdcheck", "- [ ] Task one\n- [x] Completed task", "Markdown checklist" to "MARKDOWN"),
                    Triple("jkv", "\"key\": \"value\"", "JSON key-value pair" to "JSON"),
                ),
                isEnabled = true,
                isBundled = true,
                installedAt = now - 110,
            ),
        )
        bundled.filter { it.id !in existingIds }.forEach { extensionDao.upsertExtension(it) }
    }

    private fun snippetsPayload(vararg items: Triple<String, String, Pair<String, String>>): String {
        val arr = JSONArray()
        items.forEach { (trigger, body, descLang) ->
            arr.put(
                JSONObject().apply {
                    put("trigger", trigger)
                    put("body", body)
                    put("description", descLang.first)
                    put("language", descLang.second)
                }
            )
        }
        return JSONObject().put("snippets", arr).toString()
    }

    suspend fun parseExtensionManifest(uri: Uri): Result<ExtensionEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                String(it.readBytes(), Charsets.UTF_8)
            } ?: error("Unable to read extension manifest file")
            val json = JSONObject(raw)
            val id = json.getString("id").trim()
            val name = json.getString("name").trim()
            val version = json.optString("version", "1.0.0")
            val author = json.optString("author", "Community Author")
            val description = json.optString("description", "Custom MonoCodes extension")
            val kindStr = json.optString("kind", "SNIPPETS").uppercase()
            val kind = ExtensionKind.entries.firstOrNull { it.name == kindStr } ?: ExtensionKind.SNIPPETS
            val permissions = json.optJSONArray("permissions") ?: JSONArray(listOf("EDITOR_SNIPPETS"))
            val payload = JSONObject().apply {
                if (json.has("paletteId")) put("paletteId", json.getString("paletteId"))
                if (json.has("snippets")) put("snippets", json.getJSONArray("snippets"))
            }
            ExtensionEntity(
                id = id,
                name = name,
                version = version,
                author = author,
                description = description,
                kind = kind.name,
                permissionsJson = permissions.toString(),
                payloadJson = payload.toString(),
                isEnabled = true,
                isBundled = false,
                installedAt = System.currentTimeMillis(),
            )
        }
    }

    suspend fun installExtension(entity: ExtensionEntity) = withContext(Dispatchers.IO) {
        extensionDao.upsertExtension(entity)
    }

    suspend fun setExtensionEnabled(id: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        extensionDao.setEnabled(id, enabled)
    }

    suspend fun removeCustomExtension(id: String) = withContext(Dispatchers.IO) {
        extensionDao.deleteCustomExtension(id)
    }

    private fun ExtensionEntity.toUiModel(): ExtensionUiModel {
        val perms = buildList {
            val arr = runCatching { JSONArray(permissionsJson) }.getOrNull()
            if (arr != null) {
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
        }
        val payload = runCatching { JSONObject(payloadJson) }.getOrNull()
        val paletteId = payload?.optString("paletteId")?.takeIf { it.isNotBlank() }
        val snippets = buildList {
            val arr = payload?.optJSONArray("snippets")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        SnippetDefinition(
                            trigger = obj.optString("trigger"),
                            body = obj.optString("body"),
                            description = obj.optString("description"),
                            language = obj.optString("language", "*"),
                        )
                    )
                }
            }
        }
        return ExtensionUiModel(
            id = id,
            name = name,
            version = version,
            author = author,
            description = description,
            kind = ExtensionKind.entries.firstOrNull { it.name == kind } ?: ExtensionKind.UTILITY,
            permissions = perms,
            isEnabled = isEnabled,
            isBundled = isBundled,
            paletteId = paletteId,
            snippets = snippets,
        )
    }
}
