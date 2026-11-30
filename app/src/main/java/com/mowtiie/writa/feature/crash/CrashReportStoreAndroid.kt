package com.mowtiie.writa.feature.crash

import android.content.Context
import java.io.File

/** The app's crash report file, in its private files folder. */
fun CrashReportStore.Companion.forApp(context: Context) =
    CrashReportStore(File(context.filesDir, CrashReportStore.FILE_NAME))
