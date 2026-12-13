package com.vayunmathur.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What an app paints behind every page, over the scaffold's own container colour.
 *
 * A page's ground is one flat tone, and on a phone that is a lot of flat tone: the feed's cards
 * float on nothing, and a settings page is a stack of tiles on the same void. This is where an app
 * says what belongs on that ground — a few shapes, a wash, a texture — once, instead of every
 * screen deciding for itself.
 *
 * Read by [ScaffoldRefreshBox], which draws it under the content of every [AppScaffold]; a screen
 * that must stay clear of it provides `null` locally (the video screen does, so nothing decorative
 * ever ends up under a picture). Null by default, and null is correct for a library: an app that
 * says nothing gets the plain ground it had before.
 */
val LocalPageBackdrop = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
