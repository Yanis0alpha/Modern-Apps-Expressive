package com.vayunmathur.library.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlin.math.abs
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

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
 * Items are [FloatingBottomNavBarItem]s, laid out as a row: a selected item grows into a pill
 * with its label **beside** its icon, not stacked under it.
 */

@Composable
fun FloatingBottomNavBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val bar = remember { FloatingBarState() }
    val haptics = LocalHapticFeedback.current
    CompositionLocalProvider(LocalFloatingBarState provides bar) {
        Box(
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                // Air under the pill: sitting straight on the window's edge reads as glued to it,
                // and on gesture navigation the inset is barely there at all.
                .padding(bottom = FloatingBarBottomLift)
                .padding(horizontal = BottomNavBarFloatingMargin)
                .shadow(elevation = 6.dp, shape = FloatingBarShape, clip = false)
                .clip(FloatingBarShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BottomNavBarHeight)
                    .padding(horizontal = 6.dp)
                    .selectableGroup()
                    // The one gesture a tab bar did not have: press the selected pill and it comes
                    // off the row, carried under the finger, and lands on whichever tab it is let
                    // go over. Nothing is consumed until the long press fires, so a plain tap is
                    // still the item's own.
                    .pointerInput(bar) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { at ->
                                // Only the pill in the bar can be picked up: a long press on an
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

/**
 * One entry in a [FloatingBottomNavBar].
 *
 * A selected item is a filled pill holding its icon and its [label] side by side; an unselected
 * one is its bare icon, with the label folded away. A null [label] means "no text" for good.
 *
 * Selecting one moves two things, both on the motion scheme: the tint fills in, and the label
 * opens out sideways from behind the icon. Only this item changes size - the bar's own height
 * is fixed by [FloatingBottomNavBar] and the label grows along the row, never down it, so no
 * amount of clicking can make the pill taller than the bar.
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
            bar.slots[key]?.let { here -> if (here.selected != selected) bar.slots[key] = here.copy(selected = selected) }
        }
        DisposableEffect(bar, key) {
            onDispose {
                bar.slots.remove(key)
                bar.clicks.remove(key)
            }
        }
    }
    // The pill in the hand. While it is held it follows the finger with no easing at all - a pill
    // that lags behind the thumb does not read as held - and the moment it is let go the target
    // becomes home, so the spring carries it back from wherever it was left.
    val carriedOffset = bar?.let { state ->
        if (state.grabbed == key && state.dragging) state.centre - state.grabCentre else null
    }
    val carried = carriedOffset != null
    val offset by animateFloatAsState(
        targetValue = carriedOffset ?: 0f,
        animationSpec = if (carried) {
            snap()
        } else {
            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "floating-bar-carried-offset",
    )
    // The tab the pill is over says so while it is over it, so where it will land is never a
    // guess: the same container, faint, waiting to be filled.
    val overTarget = bar != null && bar.dragging && bar.target == key && !carried
    val container by animateColorAsState(
        targetValue = when {
            selected -> colors.secondaryContainer
            overTarget -> colors.secondaryContainer.copy(alpha = 0.4f)
            else -> Color.Transparent
        },
        animationSpec = scheme.defaultEffectsSpec(),
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = scheme.defaultEffectsSpec(),
    )
    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier = Modifier
                // Over its neighbours while carried: a pill passing under an icon would read as
                // the icon on top of the thing the finger is holding.
                .zIndex(if (carried) 1f else 0f)
                .graphicsLayer {
                    translationX = offset
                    // Pushed past either end, the pill gives instead of stopping dead: it grows
                    // away from the end it is pressed against, so the bar ends in an elastic.
                    val over = if (carried) bar?.overStretch ?: 0f else 0f
                    // And carried, it is over the bar rather than in it: a little larger, and
                    // casting a shadow the bar's own surface does not.
                    val lift = if (carried) PillLift else 1f
                    scaleX = lift * (1f + abs(over) * PillOverStretch)
                    scaleY = lift
                    transformOrigin = TransformOrigin(if (over > 0f) 0f else 1f, 0.5f)
                    shape = FloatingBarShape
                    clip = true
                    shadowElevation = if (carried) CarriedShadow.toPx() else 0f
                }
                .then(
                    if (bar == null) {
                        Modifier
                    } else {
                        // The layout position, not the drawn one: the bar has to know where the
                        // tab lives, not where the finger has taken it.
                        Modifier.onGloballyPositioned { coordinates ->
                            val left = coordinates.positionInParent().x
                            val here = FloatingBarSlot(
                                left = left,
                                right = left + coordinates.size.width,
                                selected = selected,
                            )
                            if (bar.slots[key] != here) bar.slots[key] = here
                        }
                    }
                )
                .clip(FloatingBarShape)
                .background(container)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            // Clipped by the transition itself, so the label never spills out of the pill while
            // it is opening, and the gap in front of it opens with it.
            AnimatedVisibility(
                visible = selected && label != null,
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
