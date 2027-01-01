package com.shilapi.xcertplay

import android.content.Context
import android.content.Intent
import com.`val`.carlauncher.platform.ProjectionProtocol

/**
 * "Open CarPlay" from the receiver process. The projection page lives in the
 * launcher's MainActivity, so this is the package launch intent with the
 * CarPlay tab extra — the replacement for the retired CarPlayScreen intent.
 */
internal fun carPlayLaunchIntent(context: Context): Intent? =
    context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?.putExtra(ProjectionProtocol.EXTRA_TAB, ProjectionProtocol.TAB_CARPLAY)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
