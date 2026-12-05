package com.wordtap.app.service

import android.app.Activity
import android.os.Bundle

/** Invisible. Started by the tile so the Quick Settings shade closes, then does the quick action and ends. */
class QuickLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QuickActions.toggle(this)
        finish()
    }
}
