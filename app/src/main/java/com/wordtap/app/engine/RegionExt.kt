package com.wordtap.app.engine

import android.graphics.Rect
import com.wordtap.app.model.Region

fun Region.toRect(): Rect = Rect(left, top, right, bottom)

fun Rect.toRegion(): Region = Region(left, top, right, bottom)
