package com.example.core.terminal

import com.example.domain.model.RuntimeToolInfo
import com.example.domain.model.TerminalLine
import com.example.domain.model.TerminalSessionUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TerminalManager(
    private val defaultWorkingDir: File,
    private val scope: CoroutineScope,
) {
    private val _sessions = MutableStateFlow<List<TerminalSessionUi>>(emptyList())
    val sessions: StateFlow<List<TerminalSessionUi>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private data class ProcessHandle(
        val process: Process,
        val writer: BufferedWriter,
        val readerJob: Job,
    )

    private val handles = ConcurrentHashMap<String, ProcessHandle>()
    private val customEnv = ConcurrentHashMap<String, String>()

    fun setEnvironmentVariable(key: String, value: String) {
        if (key.isNotBlank()) customEnv[key.trim()] = value
    }

    fun getEnvironmentVariables(): Map<String, String> {
        val merged = linkedMapOf<String, String>()
        merged.putAll(System.getenv())
        merged["TERM"] = "xterm-256color"
        merged["HOME"] = defaultWorkingDir.absolutePath
        merged.putAll(customEnv)
        return merged
    }

    fun createSession(workingDirPath: String?, title: String? = null): String {
        val id = UUID.randomUUID().toString()
        val resolvedDir = workingDirPath
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.isDirectory }
            ?: defaultWorkingDir.apply { if (!exists()) mkdirs() }

        val sessionNumber = _sessions.value.size + 1
        val sessionTitle = title ?: "sh #$sessionNumber"
        val initialLines = listOf(
            TerminalLine(
                text = "MonoCodes Android Shell (/system/bin/sh) · cwd=${resolvedDir.absolutePath}",
                isSystem = true,
            ),
            TerminalLine(
                text = "Note: Running native Android POSIX shell. Uninstalled desktop compilers/runtimes are not emulated.",
                isSystem = true,
            ),
        )

        _sessions.update { list ->
            list + TerminalSessionUi(
                id = id,
                title = sessionTitle,
                workingDir = resolvedDir.absolutePath,
                isRunning = false,
                lines = initialLines,
                history = emptyList(),
            )
        }
        _activeSessionId.value = id
        startShellProcess(id, resolvedDir)
        return id
    }

    private fun startShellProcess(sessionId: String, dir: File) {
        scope.launch(Dispatchers.IO) {
            try {
                val pb = ProcessBuilder("/system/bin/sh")
                    .directory(dir)
                    .redirectErrorStream(false)
                val env = pb.environment()
                env["HOME"] = dir.absolutePath
                env["PWD"] = dir.absolutePath
                env["TERM"] = "xterm-256color"
                env.putAll(customEnv)

                val process = pb.start()
                val writer = BufferedWriter(OutputStreamWriter(process.outputStream))

                val stdoutReader = BufferedReader(InputStreamReader(process.inputStream))
                val stderrReader = BufferedReader(InputStreamReader(process.errorStream))

                val readerJob = scope.launch(Dispatchers.IO) {
                    val errJob = launch {
                        try {
                            var line: String?
                            while (stderrReader.readLine().also { line = it } != null) {
                                appendLine(sessionId, TerminalLine(line ?: "", isError = true))
                            }
                        } catch (_: Exception) {
                        }
                    }
                    try {
                        var line: String?
                        while (stdoutReader.readLine().also { line = it } != null) {
                            appendLine(sessionId, TerminalLine(line ?: "", isError = false))
                        }
                    } catch (_: Exception) {
                    }
                    errJob.join()
                    val code = runCatching { process.waitFor() }.getOrDefault(-1)
                    appendLine(sessionId, TerminalLine("[shell exited with status $code]", isSystem = true))
                    updateRunning(sessionId, false)
                }

                handles[sessionId] = ProcessHandle(process, writer, readerJob)
                updateRunning(sessionId, true)
            } catch (e: Exception) {
                appendLine(
                    sessionId,
                    TerminalLine("Failed to launch /system/bin/sh: ${e.message}", isError = true),
                )
                updateRunning(sessionId, false)
            }
        }
    }

    fun sendCommand(sessionId: String, command: String) {
        val trimmed = command.trimEnd()
        if (trimmed.isEmpty()) return
        appendLine(sessionId, TerminalLine("$ $trimmed", isSystem = true))
        _sessions.update { list ->
            list.map { session ->
                if (session.id == sessionId) {
                    val updatedHistory = (session.history + trimmed).takeLast(100)
                    session.copy(history = updatedHistory)
                } else session
            }
        }

        scope.launch(Dispatchers.IO) {
            val handle = handles[sessionId]
            if (handle == null || !handle.process.isAlive) {
                val dir = _sessions.value.firstOrNull { it.id == sessionId }?.workingDir?.let { File(it) }
                    ?: defaultWorkingDir
                startShellProcess(sessionId, dir)
                appendLine(sessionId, TerminalLine("Restarting /system/bin/sh...", isSystem = true))
                return@launch
            }
            try {
                handle.writer.write(trimmed)
                handle.writer.newLine()
                handle.writer.flush()
            } catch (e: Exception) {
                appendLine(sessionId, TerminalLine("Write error: ${e.message}", isError = true))
            }
        }
    }

    fun interruptAndRestart(sessionId: String) {
        scope.launch(Dispatchers.IO) {
            handles.remove(sessionId)?.let { handle ->
                runCatching { handle.process.destroyForcibly() }
                handle.readerJob.cancel()
            }
            appendLine(sessionId, TerminalLine("^C (process interrupted)", isSystem = true))
            val dir = _sessions.value.firstOrNull { it.id == sessionId }?.workingDir?.let { File(it) }
                ?: defaultWorkingDir
            startShellProcess(sessionId, dir)
        }
    }

    fun clearSession(sessionId: String) {
        _sessions.update { list ->
            list.map { if (it.id == sessionId) it.copy(lines = emptyList()) else it }
        }
    }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
    }

    fun closeSession(sessionId: String) {
        handles.remove(sessionId)?.let { handle ->
            runCatching { handle.process.destroyForcibly() }
            handle.readerJob.cancel()
        }
        _sessions.update { list ->
            val remaining = list.filterNot { it.id == sessionId }
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = remaining.lastOrNull()?.id
            }
            remaining
        }
    }

    fun disposeAll() {
        handles.values.forEach {
            runCatching { it.process.destroyForcibly() }
            it.readerJob.cancel()
        }
        handles.clear()
    }

    private fun appendLine(sessionId: String, line: TerminalLine) {
        _sessions.update { list ->
            list.map { session ->
                if (session.id == sessionId) {
                    session.copy(lines = (session.lines + line).takeLast(600))
                } else session
            }
        }
    }

    private fun updateRunning(sessionId: String, running: Boolean) {
        _sessions.update { list ->
            list.map { session ->
                if (session.id == sessionId) session.copy(isRunning = running) else session
            }
        }
    }

    suspend fun inspectInstalledRuntimes(): List<RuntimeToolInfo> = withContext(Dispatchers.IO) {
        val searchDirs = buildList {
            System.getenv("PATH")?.split(':')?.filter { it.isNotBlank() }?.forEach { add(File(it)) }
            add(File("/system/bin"))
            add(File("/system/xbin"))
            add(File(defaultWorkingDir, ".bin"))
        }.distinctBy { it.absolutePath }

        fun findBinary(name: String): String? {
            for (dir in searchDirs) {
                val candidate = File(dir, name)
                if (candidate.exists() && candidate.canExecute()) return candidate.absolutePath
            }
            return null
        }

        val specs = listOf(
            Triple("POSIX Shell", "sh", "System Shell"),
            Triple("Toybox Utilities", "toybox", "Coreutils"),
            Triple("Eclipse JGit", "jgit-embedded", "Version Control (Bundled)"),
            Triple("Python 3", "python3", "Language Runtime"),
            Triple("Node.js", "node", "Language Runtime"),
            Triple("Clang C/C++", "clang", "Compiler Toolchain"),
            Triple("GCC", "gcc", "Compiler Toolchain"),
            Triple("Rust Compiler", "rustc", "Compiler Toolchain"),
            Triple("Go Toolchain", "go", "Compiler Toolchain"),
            Triple("PHP CLI", "php", "Language Runtime"),
            Triple("Kotlin Compiler", "kotlinc", "Compiler Toolchain"),
            Triple("Dalvik VM", "dalvikvm", "Android Runtime"),
        )

        specs.map { (name, bin, category) ->
            if (bin == "jgit-embedded") {
                RuntimeToolInfo(
                    name = name,
                    binaryName = "org.eclipse.jgit",
                    category = category,
                    isInstalled = true,
                    resolvedPath = "Embedded in MonoCodes APK",
                    notes = "Provides native git init/status/commit/branch/merge/diff/clone/pull/push.",
                )
            } else {
                val found = findBinary(bin)
                RuntimeToolInfo(
                    name = name,
                    binaryName = bin,
                    category = category,
                    isInstalled = found != null,
                    resolvedPath = found,
                    notes = if (found != null) {
                        "Detected executable at $found"
                    } else {
                        "Not installed on this Android device environment. MonoCodes does not simulate execution."
                    },
                )
            }
        }
    }
}
