package io.github.quoterg.ironnotes.next

import android.content.Context
import io.github.quoterg.ironnotes.core.IronCore

/**
 * The one open database for the app (the Rust core's SQLite file in the app's private storage, never
 * backed up to the cloud — see res/xml/data_extraction_rules.xml). Opened on first use, off the main
 * thread: callers are on Dispatchers.IO.
 */
object Core {
    @Volatile private var core: IronCore? = null

    /**
     * Where the app reads and writes: one call at a time, in the order they were made. (The core takes one at a
     * time anyway.) On the plain IO pool two quick writes could land in the wrong order, and a read started
     * after a write could run before it. Slow file work (backups to a cloud folder) stays on Dispatchers.IO.
     */
    val queue: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO.limitedParallelism(1)

    fun get(context: Context): IronCore =
        core ?: synchronized(this) {
            core ?: IronCore.open(context.applicationContext.getDatabasePath("iron-notes.db").apply { parentFile?.mkdirs() }.path)
                .also { core = it }
        }
}
