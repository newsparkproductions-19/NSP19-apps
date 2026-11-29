package com.nsp.linguaroots.content

import android.content.Context
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.ConfigParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Config and content come from the files bundled in the APK. A file that cannot be read gives safe defaults. */
class ContentRepository(context: Context) {
    private val app = context.applicationContext

    suspend fun loadConfig(): AppConfig = withContext(Dispatchers.IO) {
        ConfigParser.parse(readAsset("config/app_config.json"))
    }

    /** The small index: languages only. Course files are loaded per language with [loadCourses]. */
    suspend fun loadPack(): ContentPack = withContext(Dispatchers.IO) {
        ContentParser.parse(readAsset("content/content_pack.json"))
    }

    /** Courses of one language, read from content/courses/<code>.json. Empty if missing or broken. */
    suspend fun loadCourses(code: String): List<Course> = withContext(Dispatchers.IO) {
        if (!code.matches(Regex("[a-z0-9-]{2,16}"))) emptyList()
        else ContentParser.parseCourses(readAsset("content/courses/$code.json"))
    }

    private fun readAsset(path: String): String? = try {
        app.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: IOException) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}
