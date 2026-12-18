package com.yuukifst.orpheus.presentation.components

import android.content.Context
import android.widget.Toast

/** Shows one toast at a time: a new message replaces the previous one instead of queueing behind it. */
object OrpheusToast {
    private var current: Toast? = null

    fun show(context: Context, text: String, long: Boolean = false) {
        current?.cancel()
        current = Toast.makeText(
            context.applicationContext,
            text,
            if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        ).also { it.show() }
    }
}
