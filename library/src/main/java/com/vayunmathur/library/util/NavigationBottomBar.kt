package com.vayunmathur.library.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One bottom-bar destination: label, route key and icon. */
data class BottomBarItem<Route: NavKey>(
    val name: String,
    val route: Route,
    val icon: @Composable () -> Unit
)

/**
 * Height of the bar's items, excluding the system navigation inset beneath it.
 *
 * Exposed so a screen that draws its own floating content above the bar can
 * reserve the right amount of room. Do not use it to build a second kind of
 * bottom bar - the point of [BottomNavBar] is that every app has exactly one
 * shape and one height.
 */
val BottomNavBarHeight = 64.dp

/**
 * The bottom navigation bar, shared by every app.
 *
 * Built on the short navigation bar so the height is the same everywhere; the
 * apps previously used a mix of `FlexibleBottomAppBar` (deliberately
 * variable), the 80dp `NavigationBar`, and this, so bars visibly changed
 * height from app to app.
 *
 * Rides above the keyboard, which is handled here rather than at each call
 * site because the bar has to work in both the places apps put it: some pass
 * it to [MainNavigation]'s `bottomBar` slot, which sits outside the content
 * and gets no inset handling of its own, and others render it inside a page.
 * That slot is why the app store's bar stayed behind the keyboard while the
 * contacts one, drawn inside the page, moved with it.
 *
 * The inset is the union of the bar's normal one and the keyboard rather than
 * the two added together. A visible keyboard already covers the navigation
 * bar, so padding for both would leave the bar floating a navigation bar's
 * height above the keyboard.
 *
 * Takes a content slot rather than a fixed item model because the apps
 * navigate in genuinely different ways - a route back stack, a tab enum, a
 * selected index. Use [BottomNavBarItem] for each entry; there is a
 * [BottomNavBar] overload below for the common back-stack case.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BottomNavBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    ShortNavigationBar(
        modifier = modifier,
        windowInsets = ShortNavigationBarDefaults.windowInsets.union(WindowInsets.ime),
        content = content,
    )
}

/** One entry in a [BottomNavBar]. Pass a null [label] for an icon-only item. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BottomNavBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String? = null,
    enabled: Boolean = true,
) {
    ShortNavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label?.let { { Text(it) } },
        enabled = enabled,
    )
}

/**
 * [BottomNavBar] for the common case: one item per destination in a back stack.
 *
 * [onSelect] defaults to resetting the stack to the tapped route, which is what
 * a tab bar usually wants. Apps that need different semantics - pushing rather
 * than replacing, or collapsing an intermediate screen first - pass their own.
 */
@Composable
fun <Route : NavKey> BottomNavBar(
    backStack: NavBackStack<Route>,
    pages: List<BottomBarItem<out Route>>,
    currentPage: Route,
    modifier: Modifier = Modifier,
    onSelect: (Route) -> Unit = { if (backStack.last() != it) backStack.reset(it) },
) {
    BottomNavBar(modifier) {
        pages.forEach { page ->
            BottomNavBarItem(
                selected = currentPage == page.route,
                onClick = { onSelect(page.route) },
                icon = page.icon,
                label = page.name,
            )
        }
    }
}

/**
 * Space a [FloatingBottomNavBar] keeps from the screen edges, so it reads as a pill resting
 * over the content instead of a bar docked to the window.
 */
val BottomNavBarFloatingMargin = 12.dp

/** Shape of a [FloatingBottomNavBar] and of its selected item: a pill at any height. */
private val FloatingBarShape = RoundedCornerShape(percent = 50)

/** How far the floating pill is lifted off the window's bottom edge. */
val FloatingBarBottomLift = 8.dp

/** The shadow under a pill that is being carried: the bar's own, a little louder. */
private val CarriedShadow = 10.dp

/** How far the pill rises off the bar when it is taken: its shadow does most of the work. */
private val LiftRise = 2.dp

/** How much smaller the trailing bubble is than the body, so it reads as a bead, not a copy. */
private const val TrailScale = 0.84f

/** How far apart the two can be before the thread between them gives up, in pill heights. */
private const val BridgeReach = 1.3f

/**
 * [BottomNavBar] as a floating pill: the same items at the same [BottomNavBarHeight], inset
 * from the window edges and lifted on a shadow instead of spanning the full width.
 *
 * Unlike the docked bar this one is meant to be drawn **over** the content rather than in a
 * scaffold's bottom-bar slot: the slot reserves a band of window the pages cannot scroll into,
 * which would stop a feed from running behind the bar.
 *
 * The system insets move outward here. A docked bar paints behind the navigation bar and pads
 * its own content for it; a floating one has to clear that inset entirely, so the padding is
 * applied outside the pill ([WindowInsets.navigationBars] united with the keyboard).
 *
 * The pill is the bar's own layer, drawn **behind** its items: pressing the selected one lifts
 * it off, and it travels under the icons to whichever tab it is let go over. What is being
 * carried is the light, not the furniture - no icon travels with it - but the row does make room
 * as it goes: the tab it came from gives its name back, and each tab the pill reaches spends
 * that room on its own name. The pill never leaves the bar either: against either end it stops
 * and stretches rather than running off.
 */
@Composable
fun FloatingBottomNavBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val bar = remember { FloatingBarState() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val shape = bar.pillTarget()
    // Before the bar has been laid out there is no pill to draw; once it has, the first value is
    // taken whole, so the bar does not open with a pill growing out of its corner.
    var placed by remember { mutableStateOf(shape.width > 0f) }
    LaunchedEffect(shape.width > 0f) { if (shape.width > 0f) placed = true }
    // Two of them, because liquid does not leave a place in one piece. The body is the light
    // itself: where the finger is, and over a tab, that tab's whole shape - icon and name. The
    // trail is the same shape a beat behind, on a much softer spring: it is still in the tab the
    // body has already left, and the thread between the two holds them together until the gap
    // outgrows it and they part company.
    val bodySpec = if (placed) {
        spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
    } else {
        snap()
    }
    val trailSpec = if (placed) {
        spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)
    } else {
        snap()
    }
    val bodyLeft = pillAxis(shape.left, bodySpec, "floating-bar-body-left")
    val bodyWidth = pillAxis(shape.width, bodySpec, "floating-bar-body-width")
    val trailLeft = pillAxis(shape.left, trailSpec, "floating-bar-trail-left")
    val trailWidth = pillAxis(shape.width, trailSpec, "floating-bar-trail-width")
    val lift by animateFloatAsState(
        targetValue = if (bar.dragging) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "floating-bar-pill-lift",
    )
    CompositionLocalProvider(LocalFloatingBarState provides bar) {
        Box(
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                // Air under the pill: sitting straight on the window's edge reads as glued to it,
                // and on gesture navigation the inset is barely there at all.
                .padding(bottom = FloatingBarBottomLift)
                .padding(horizontal = BottomNavBarFloatingMargin),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 6.dp, shape = FloatingBarShape, clip = false)
                    .clip(FloatingBarShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                if (shape.width > 0f) {
                    // Lifted, the pill is over the bar rather than in it: a couple of dp higher,
                    // casting the shadow the bar's own surface does not.
                    val rise = with(density) { (LiftRise * lift).toPx() }
                    val shadow = CarriedShadow * lift
                    val top = shape.top - rise
                    val trailHeight = shape.height * TrailScale
                    val trailTop = top + (shape.height - trailHeight) / 2f
                    // The thread is the last of the liquid holding on: it exists only while the
                    // two are apart, and it is gone before they are far apart.
                    val trailIsLeft = trailLeft + trailWidth <= bodyLeft
                    val gapStart = if (trailIsLeft) trailLeft + trailWidth else bodyLeft + bodyWidth
                    val gapEnd = if (trailIsLeft) bodyLeft else trailLeft
                    val gap = gapEnd - gapStart
                    val reach = shape.height * BridgeReach
                    val thread = if (gap > 0.5f && gap < reach) trailHeight * (1f - gap / reach) else 0f
                    if (thread > 0.5f) {
                        PillBlob(
                            left = gapStart,
                            top = top + (shape.height - thread) / 2f,
                            width = gap,
                            height = thread,
                            elevation = 0.dp,
                        )
                    }
                    PillBlob(trailLeft, trailTop, trailWidth, trailHeight, shadow)
                    PillBlob(bodyLeft, top, bodyWidth, shape.height, shadow)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BottomNavBarHeight)
                        // No inner padding: the items and the pill behind them must share one
                        // coordinate space, or the pill would sit a few dp to the left of the
                        // icon it is under.
                        .selectableGroup()
                        // The one gesture a tab bar did not have: press the selected pill and it
                        // comes off the row, carried under the finger, and lands on whichever tab
                        // it is let go over. Nothing is consumed until the long press fires, so a
                        // plain tap is still the item's own.
                        .pointerInput(bar) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { at ->
                                    // Only the pill itself can be picked up: a long press on an
                                    // unselected icon has nothing to carry and must do nothing.
                                    if (bar.grab(at.x)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, amount ->
                                    if (bar.dragging) {
                                        bar.move(
                                            by = amount.x,
                                            onTargetChanged = {
                                                haptics.performHapticFeedback(
                                                    HapticFeedbackType.SegmentFrequentTick,
                                                )
                                            },
                                        )
                                        change.consume()
                                    }
                                },
                                onDragEnd = { bar.release()?.invoke() },
                                onDragCancel = { bar.cancel() },
                            )
                        },
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/**
 * One entry in a [FloatingBottomNavBar].
 *
 * A selected item is the one the bar's pill sits under, with its [label] beside its icon; an
 * unselected one is its bare icon, with the label folded away. A null [label] means "no text" for
 * good. Only this item changes size - the bar's own height is fixed by [FloatingBottomNavBar] and
 * the label grows along the row, never down it, so no amount of clicking can make the bar taller.
 *
 * The item draws no container of its own any more: the pill belongs to the bar, which is what
 * lets it be taken away and carried. All the item does is say where it is, what it is called and
 * what to do when it is chosen, and light up when the pill is over it.
 */
@Composable
fun FloatingBottomNavBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val scheme = MaterialTheme.motionScheme
    val bar = LocalFloatingBarState.current
    // One key for the item's whole life: the bar's map of places is keyed by it, and a new name or
    // a new selection must move the same entry, not add another.
    val key = remember { Any() }
    if (bar != null) {
        SideEffect {
            bar.clicks[key] = onClick
            // Selection can change without the item changing size - an icon-only tab does not
            // grow a label - so the bar is told here as well as from the layout pass, or it would
            // refuse to pick up a pill it no longer believes is the selected one.
            bar.slots[key]?.let { here ->
                if (here.selected != selected) bar.slots[key] = here.copy(selected = selected)
            }
        }
        DisposableEffect(bar, key) {
            onDispose {
                bar.slots.remove(key)
                bar.clicks.remove(key)
            }
        }
    }
    // The tab the pill is over lights up while it is over it, before its name has finished
    // opening: the light arrives first, the word follows.
    val underPill = bar?.isTarget(key) == true
    val content by animateColorAsState(
        targetValue = if (selected || underPill) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = scheme.defaultEffectsSpec(),
    )
    // One name is open at a time, and it is the one the pill is on. The tab the pill came from
    // gives its name back to the row the moment it is lifted - that space is what the next tab
    // opens into - and every tab the pill reaches spends it on its own name, so the bar keeps its
    // width while the names travel through it.
    val revealed = bar?.isRevealed(key) == true
    val labelShown = label != null && (revealed || (selected && bar?.dragging != true))
    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier = Modifier
                .then(
                    if (bar == null) {
                        Modifier
                    } else {
                        // The layout position, not a drawn one: the bar has to know where the tab
                        // lives, and the tabs never move.
                        Modifier.onGloballyPositioned { coordinates ->
                            val at = coordinates.positionInParent()
                            val here = FloatingBarSlot(
                                left = at.x,
                                right = at.x + coordinates.size.width,
                                top = at.y,
                                height = coordinates.size.height.toFloat(),
                                selected = selected,
                            )
                            if (bar.slots[key] != here) bar.slots[key] = here
                        }
                    }
                )
                .clip(FloatingBarShape)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            // Clipped by the transition itself, so the label never spills out of the pill while
            // it is opening, and the gap in front of it opens with it.
            AnimatedVisibility(
                visible = labelShown,
                enter = expandHorizontally(scheme.defaultSpatialSpec()) + fadeIn(scheme.defaultEffectsSpec()),
                exit = shrinkHorizontally(scheme.defaultSpatialSpec()) + fadeOut(scheme.defaultEffectsSpec()),
            ) {
                Text(
                    text = label.orEmpty(),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * One blob of the pill: a stadium on the container's light, lifted by its shadow.
 *
 * Drawn as a layer of its own rather than as an item's background, because two of them exist at
 * once - a body and a bead that has not caught up yet - and that is the whole liquid effect.
 */
@Composable
private fun PillBlob(left: Float, top: Float, width: Float, height: Float, elevation: Dp) {
    if (width <= 0f || height <= 0f) return
    val density = LocalDensity.current
    Box(
        Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .size(
                width = with(density) { width.toDp() },
                height = with(density) { height.toDp() },
            )
            .graphicsLayer {
                shape = FloatingBarShape
                clip = true
                shadowElevation = elevation.toPx()
            }
            .background(MaterialTheme.colorScheme.secondaryContainer, FloatingBarShape),
    )
}

/** One axis of the pill, animated, so the body and the bead are drawn by the same rule. */
@Composable
private fun pillAxis(target: Float, spec: AnimationSpec<Float>, label: String): Float =
    animateFloatAsState(targetValue = target, animationSpec = spec, label = label).value
