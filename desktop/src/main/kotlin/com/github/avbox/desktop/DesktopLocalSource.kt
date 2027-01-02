package com.github.avbox.desktop

import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.MD5
import com.github.avbox.osc.util.PySourcePack
import com.github.avbox.shared.core.PlatformEnv
import java.io.File
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively

internal object DesktopLocalSource {

    private const val TAG = "DesktopLocalSource"

    fun packPyTarget(origin: String): String? {
        val file = localFile(origin) ?: return null
        if (!file.isFile || !file.name.lowercase().endsWith(".py")) return null
        val digest = MD5.encode(file.absolutePath) ?: return null
        val dir = File(rootDir(), digest)
        if (!dir.isDirectory && !dir.mkdirs()) return null
        val pyFile = File(dir, "spider_" + digest.take(8) + ".py")
        return try {
            if (pyFile.absolutePath != file.absolutePath) file.copyTo(pyFile, overwrite = true)
            val api = "file://" + pyFile.absolutePath.replace('\\', '/')
            val name = file.name.substringBeforeLast('.').ifBlank { file.name }
            val json = PySourcePack.packLocalFile(api, name, "py_" + digest.take(8))
            val configFile = File(dir, "spider_" + digest.take(8) + ".json")
            configFile.writeText(json, StandardCharsets.UTF_8)
            AppLog.i("$TAG packed py source: " + configFile.absolutePath + " api=" + api)
            configFile.absolutePath
        } catch (th: Throwable) {
            AppLog.e(TAG, th)
            null
        }
    }

    fun existingPyPack(origin: String): String? {
        val file = localFile(origin) ?: return null
        if (!file.name.lowercase().endsWith(".py")) return null
        val digest = MD5.encode(file.absolutePath) ?: return null
        val configFile = File(File(rootDir(), digest), "spider_" + digest.take(8) + ".json")
        if (!configFile.isFile) return null
        AppLog.i("$TAG reuse py pack: " + configFile.absolutePath)
        return configFile.absolutePath
    }

    fun removeForOrigin(origin: String): Boolean {
        val file = localFile(origin) ?: return false
        if (!file.name.lowercase().endsWith(".py")) return false
        val digest = MD5.encode(file.absolutePath) ?: return false
        return deletePack(File(rootDir(), digest))
    }

    fun removeForApi(api: String?): Boolean {
        val text = api?.trim().orEmpty()
        val file = fileFromFileUrl(text) ?: return false
        val dir = file.parentFile ?: return false
        if (file.name != "spider_${dir.name.take(8)}.py") return false
        return deletePack(dir)
    }

    @OptIn(ExperimentalPathApi::class)
    private fun deletePack(dir: File): Boolean {
        val root = rootDir().absoluteFile
        val target = dir.absoluteFile
        if (target.parentFile != root) return false
        if (!isPackName(target.name)) return false
        if (Files.isSymbolicLink(root.toPath()) || Files.isSymbolicLink(target.toPath())) return false
        if (!target.isDirectory) return false
        val hasSpider = target.listFiles()?.any { it.isFile && it.name.startsWith("spider_") } == true
        if (!hasSpider) return false
        val removed = runCatching { target.toPath().deleteRecursively() }.isSuccess
        AppLog.i("$TAG remove pack: " + target.absolutePath + " ok=" + removed)
        return removed
    }

    private fun rootDir(): File = File(PlatformEnv.current().files.filesDir, "local-config")

    private fun isPackName(name: String): Boolean =
        name.length == 32 && name.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }

    private fun localFile(origin: String): File? {
        val text = origin.trim()
        if (text.isEmpty()) return null
        return when {
            text.startsWith("file:", ignoreCase = true) -> fileFromFileUrl(text)
            text.contains("://") -> null
            else -> File(text)
        }
    }

    private val legacyDrive = Regex("^file://(?=[a-z]:/)", RegexOption.IGNORE_CASE)

    private val encodedSeparator = Regex("%2f|%5c|%00", RegexOption.IGNORE_CASE)

    private fun fileFromFileUrl(text: String): File? {
        if (!text.startsWith("file:/", ignoreCase = true)) return null
        val url = text.replaceFirst(legacyDrive, "file:///")
        return runCatching {
            val uri = URI(url.replace(" ", "%20"))
            if (uri.rawAuthority != null || uri.rawPath.startsWith("//")) return null
            if (encodedSeparator.containsMatchIn(uri.rawPath)) return null
            File(uri).takeIf { it.isAbsolute }
        }.getOrNull()
    }
}
