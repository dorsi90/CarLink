package com.carlink.app.ui.diagnostics

import android.content.Context
import com.carlink.app.R
import com.carlink.app.diagnostics.AppInfo
import com.carlink.app.diagnostics.CarLinkFileProvider
import com.carlink.app.diagnostics.ConnectionLog
import com.carlink.core.settings.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun logHeader(context: Context) = AppLanguage.english(context).getString(R.string.carlink_diag_log_report_header, AppInfo.versionName,
    AppInfo.versionCode, AppInfo.carPlayEngineVersion, AppInfo.androidAutoEngineVersion, AppInfo.manufacturer, AppInfo.model,
    AppInfo.androidRelease)

internal suspend fun shareConnectionLog(context: Context) {
    val file = withContext(Dispatchers.IO) { runCatching { ConnectionLog.export(context, logHeader(context)) }.getOrNull() }
    if (file != null) {
        CarLinkFileProvider.shareText(context, file, context.getString(R.string.carlink_diag_log_share_subject),
            context.getString(R.string.carlink_diag_log_share_chooser))
    }
}

/** Keep the log below Android's clipboard transaction limit. */
internal suspend fun copyConnectionLog(context: Context) {
    val text = withContext(Dispatchers.IO) {
        runCatching { ConnectionLog.export(context, logHeader(context)).readText() }.getOrNull()
    } ?: return
    val clip = if (text.length <= CLIP_MAX_CHARS) text
    else text.take(4_000) + "\n…\n" + text.takeLast(CLIP_MAX_CHARS - 4_000)
    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java) ?: return
    runCatching { clipboard.setPrimaryClip(android.content.ClipData.newPlainText(context.getString(R.string.carlink_diag_log_share_subject), clip)) }
        .onSuccess {
            if (android.os.Build.VERSION.SDK_INT < 33) {
                android.widget.Toast.makeText(context, R.string.carlink_diag_log_copied, android.widget.Toast.LENGTH_LONG).show()
            }
        }
}

private const val CLIP_MAX_CHARS = 300_000
