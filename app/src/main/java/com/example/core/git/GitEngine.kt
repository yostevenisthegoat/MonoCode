package com.example.core.git

import com.example.data.local.GitCredentialDao
import com.example.data.local.GitCredentialEntity
import com.example.data.local.SecureVault
import com.example.domain.model.GitBranchInfo
import com.example.domain.model.GitChangeType
import com.example.domain.model.GitCommitInfo
import com.example.domain.model.GitDiffLine
import com.example.domain.model.GitRepoState
import com.example.domain.model.GitStatusEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.treewalk.CanonicalTreeParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.util.UUID

class GitEngine(private val credentialDao: GitCredentialDao) {

    suspend fun inspectRepository(repoPath: String, isSafTree: Boolean): GitRepoState = withContext(Dispatchers.IO) {
        if (isSafTree) {
            return@withContext GitRepoState(
                isSupported = false,
                unavailableReason = "Android Storage Access Framework (SAF) folders do not expose a POSIX path for JGit. Create or import a local MonoCodes workspace to use Git.",
            )
        }
        val dir = File(repoPath)
        val gitDir = File(dir, ".git")
        if (!gitDir.exists()) {
            return@withContext GitRepoState(
                isSupported = true,
                isInitialized = false,
            )
        }

        runCatching {
            Git.open(dir).use { git ->
                val status = git.status().call()
                val entries = mutableListOf<GitStatusEntry>()
                status.added.forEach { entries.add(GitStatusEntry(it, GitChangeType.STAGED, "A")) }
                status.changed.forEach { entries.add(GitStatusEntry(it, GitChangeType.STAGED, "M")) }
                status.removed.forEach { entries.add(GitStatusEntry(it, GitChangeType.STAGED, "D")) }
                status.modified.forEach { entries.add(GitStatusEntry(it, GitChangeType.MODIFIED, "M")) }
                status.missing.forEach { entries.add(GitStatusEntry(it, GitChangeType.MODIFIED, "D")) }
                status.untracked.forEach { entries.add(GitStatusEntry(it, GitChangeType.UNTRACKED, "?")) }
                status.conflicting.forEach { entries.add(GitStatusEntry(it, GitChangeType.CONFLICTED, "U")) }

                val currentBranch = runCatching { git.repository.branch ?: "HEAD" }.getOrDefault("HEAD")
                val branches = runCatching {
                    git.branchList().call().map { ref ->
                        val short = ref.name.removePrefix("refs/heads/")
                        GitBranchInfo(name = short, isCurrent = short == currentBranch)
                    }
                }.getOrDefault(emptyList())

                val commits = runCatching {
                    git.log().setMaxCount(30).call().map { commit ->
                        GitCommitInfo(
                            shortHash = commit.id.abbreviate(7).name(),
                            message = commit.shortMessage,
                            author = commit.authorIdent.name,
                            timestampMs = commit.commitTime.toLong() * 1000L,
                        )
                    }
                }.getOrDefault(emptyList())

                val remoteUrl = runCatching {
                    git.repository.config.getString("remote", "origin", "url") ?: ""
                }.getOrDefault("")

                GitRepoState(
                    isSupported = true,
                    isInitialized = true,
                    currentBranch = currentBranch,
                    branches = branches,
                    statusEntries = entries.sortedBy { it.path },
                    commits = commits,
                    remoteUrl = remoteUrl,
                )
            }
        }.getOrElse { err ->
            GitRepoState(
                isSupported = true,
                isInitialized = true,
                lastError = err.message ?: "Failed to read Git repository",
            )
        }
    }

    suspend fun initRepository(repoPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.init().setDirectory(File(repoPath)).call().close()
        }
    }

    suspend fun stageFile(repoPath: String, filePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                git.add().addFilepattern(filePath).call()
            }
            Unit
        }
    }

    suspend fun stageAll(repoPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                git.add().addFilepattern(".").call()
                git.add().setUpdate(true).addFilepattern(".").call()
            }
            Unit
        }
    }

    suspend fun unstageFile(repoPath: String, filePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                git.reset().addPath(filePath).call()
            }
            Unit
        }
    }

    suspend fun commit(
        repoPath: String,
        message: String,
        authorName: String,
        authorEmail: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(message.isNotBlank()) { "Commit message cannot be empty" }
            Git.open(File(repoPath)).use { git ->
                val ident = PersonIdent(authorName.ifBlank { "MonoCodes" }, authorEmail.ifBlank { "dev@monocodes.local" })
                git.commit()
                    .setMessage(message.trim())
                    .setAuthor(ident)
                    .setCommitter(ident)
                    .call()
            }
            Unit
        }
    }

    suspend fun createAndCheckoutBranch(repoPath: String, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = branchName.trim()
            require(clean.isNotEmpty()) { "Branch name cannot be empty" }
            Git.open(File(repoPath)).use { git ->
                git.checkout().setCreateBranch(true).setName(clean).call()
            }
            Unit
        }
    }

    suspend fun checkoutBranch(repoPath: String, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                git.checkout().setName(branchName).call()
            }
            Unit
        }
    }

    suspend fun mergeBranch(repoPath: String, branchName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                val ref = git.repository.findRef(branchName) ?: error("Branch not found: $branchName")
                val res = git.merge().include(ref).call()
                "Merge status: ${res.mergeStatus}"
            }
        }
    }

    suspend fun getDiffLines(repoPath: String, targetPath: String? = null): Result<List<GitDiffLine>> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                val out = ByteArrayOutputStream()
                DiffFormatter(out).use { formatter ->
                    formatter.setRepository(git.repository)
                    val headId = git.repository.resolve("HEAD^{tree}")
                    val cmd = git.diff().setOutputStream(out)
                    if (headId != null) {
                        val reader = git.repository.newObjectReader()
                        val oldTree = CanonicalTreeParser().apply { reset(reader, headId) }
                        cmd.setOldTree(oldTree)
                    }
                    if (!targetPath.isNullOrBlank()) {
                        cmd.setPathFilter(org.eclipse.jgit.treewalk.filter.PathFilter.create(targetPath))
                    }
                    cmd.call()
                }
                val raw = out.toString(Charsets.UTF_8.name())
                if (raw.isBlank()) {
                    listOf(GitDiffLine(' ', "(No unstaged working-tree diff for this file)"))
                } else {
                    raw.lines().map { line ->
                        val prefix = line.firstOrNull() ?: ' '
                        GitDiffLine(prefix = prefix, text = line)
                    }
                }
            }
        }
    }

    suspend fun saveCredential(host: String, username: String, tokenOrPassword: String) = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().lowercase()
        val (cipher, iv) = SecureVault.encrypt(tokenOrPassword)
        credentialDao.upsertCredential(
            GitCredentialEntity(
                id = UUID.randomUUID().toString(),
                host = cleanHost,
                username = username.trim(),
                encryptedSecretBase64 = cipher,
                ivBase64 = iv,
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun resolveCredentialsProvider(url: String): UsernamePasswordCredentialsProvider? {
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull() ?: return null
        val entity = credentialDao.getCredentialForHost(host) ?: return null
        val secret = runCatching { SecureVault.decrypt(entity.encryptedSecretBase64, entity.ivBase64) }.getOrNull()
            ?: return null
        return UsernamePasswordCredentialsProvider(entity.username, secret)
    }

    suspend fun cloneRepository(remoteUrl: String, targetDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val provider = resolveCredentialsProvider(remoteUrl)
            Git.cloneRepository()
                .setURI(remoteUrl.trim())
                .setDirectory(targetDir)
                .apply { if (provider != null) setCredentialsProvider(provider) }
                .call()
                .close()
        }
    }

    suspend fun pull(repoPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                val remote = git.repository.config.getString("remote", "origin", "url")
                    ?: error("No 'origin' remote configured")
                val provider = resolveCredentialsProvider(remote)
                val result = git.pull()
                    .apply { if (provider != null) setCredentialsProvider(provider) }
                    .call()
                if (result.isSuccessful) "Pull completed (${result.mergeResult?.mergeStatus ?: "OK"})"
                else "Pull finished with issues"
            }
        }
    }

    suspend fun push(repoPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(File(repoPath)).use { git ->
                val remote = git.repository.config.getString("remote", "origin", "url")
                    ?: error("No 'origin' remote configured")
                val provider = resolveCredentialsProvider(remote)
                git.push()
                    .apply { if (provider != null) setCredentialsProvider(provider) }
                    .call()
                "Push completed to $remote"
            }
        }
    }
}
