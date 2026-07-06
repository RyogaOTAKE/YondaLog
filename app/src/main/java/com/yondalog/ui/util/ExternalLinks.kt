package com.yondalog.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * 外部 URL をブラウザまたは指定アプリで開く。
 *
 * `preferredPackage` を指定すると、まずそのアプリで開くことを試みます。
 * アプリが未インストールなどで開けない場合は、通常のブラウザ起動へフォールバックします。
 *
 * @param url 開く対象の URL
 * @param preferredPackage 優先的に起動したいアプリのパッケージ名。ブラウザ優先なら null
 */
fun Context.openExternalUrl(url: String, preferredPackage: String? = null) {
    val uri = Uri.parse(url)
    if (preferredPackage != null) {
        val appIntent = Intent(Intent.ACTION_VIEW, uri)
            .setPackage(preferredPackage)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(appIntent)
            return
        } catch (e: ActivityNotFoundException) {
            // 対象アプリが未インストールの場合は、通常のブラウザ起動へフォールバックします。
        }
    }
    val browserIntent = Intent(Intent.ACTION_VIEW, uri)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(browserIntent)
    } catch (e: ActivityNotFoundException) {
        // URL を開けるアプリが存在しない場合は、何もしません。
    }
}
