package com.lkovari.mobile.apps.trafficsignals.ui

import android.content.Context
import com.lkovari.mobile.apps.trafficsignals.R
import com.lkovari.mobile.apps.trafficsignals.data.TrafficSign
import com.lkovari.mobile.apps.trafficsignals.data.matchesSignQuery
import com.lkovari.mobile.apps.trafficsignals.data.signBody
import com.lkovari.mobile.apps.trafficsignals.data.signLead
import com.lkovari.mobile.apps.trafficsignals.data.signShareText

internal fun TrafficSign.matches(context: Context, query: String, inForceLabel: String): Boolean {
    val name = nameRes
    return matchesSignQuery(
        query = query,
        title = context.getString(titleRes),
        name = if (name == null) null else context.getString(name),
        paragraph = kreszParagraph,
        paragraphLabel = context.getString(R.string.kresz_paragraph, kreszParagraph),
        inForceFrom = if (inForceFrom2027) inForceLabel else null,
        code = kreszCode
    )
}

internal data class SignCopy(
    val lead: String,
    val body: String?,
    val shareText: String
)

internal fun TrafficSign.copy(context: Context, inForceLabel: String): SignCopy {
    val name = nameRes
    val resolvedName = if (name == null) null else context.getString(name)
    val title = context.getString(titleRes)
    val lead = signLead(resolvedName, title)
    val body = signBody(resolvedName, title)
    val inForce = if (inForceFrom2027) inForceLabel else null
    return SignCopy(
        lead = lead,
        body = body,
        shareText = signShareText(
            lead = lead,
            body = body,
            code = kreszCode,
            paragraphLabel = context.getString(R.string.kresz_paragraph, kreszParagraph),
            inForceFrom = inForce
        )
    )
}
