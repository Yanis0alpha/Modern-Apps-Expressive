package com.vayunmathur.library.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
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

/** The air between a carried pill and the name that rides above it. */
private val NameGap = 6.dp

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
 * it off, and it travels under the icons to whichever tab it is let go over, revealing that
 * tab's name as it goes. The icons never move - what is being carried is the light, not the
 * furniture - and the pill never leaves the bar: against either end it stops and stretches
 * rather than running off.
 */
@Composable
fun FloatingBottomNavBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val bar = remember { FloatingBarState() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pill = bar.pill()
    // The pill trails the finger a little on a stiff spring instead of being welded to it: that
    // resistance is what makes it read as something pulled through liquid rather than dragged, and
    // the same spring is what carries it home when it is let go.
    val travel = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)
    // Before the bar has been laid out there is no pill to draw; once it has, the first value is
    // taken whole, so the bar does not open with a pill growing out of its corner.
    var placed by remember { mutableStateOf(pill.width > 0f) }
    LaunchedEffect(pill.width > 0f) { if (pill.width > 0f) placed = true }
    val left by animateFloatAsState(
        targetValue = pill.left,
        animationSpec = if (placed) travel else snap(),
        label = "floating-bar-pill-left",
    )
    val width by animateFloatAsState(
        targetValue = pill.width,
        animationSpec = if (placed) travel else snap(),
        label = "floating-bar-pill-width",
    )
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
                if (pill.width > 0f) {
                    Box(
                        Modifier
                            .offset { IntOffset(left.roundToInt(), pill.top.roundToInt()) }
                            .size(
                                width = with(density) { width.toDp() },
                                height = with(density) { pill.height.toDp() },
                            )
                            .graphicsLayer {
                                // Lifted, the pill is over the bar rather than in it: a little
                                // larger, and casting the shadow the bar's surface does not.
                                val grown = 1f + lift * PillLift
                                scaleX = grown
                                scaleY = grown
                                shape = FloatingBarShape
                                clip = true
                                shadowElevation = lift * CarriedShadow.toPx()
                            }
                            .background(MaterialTheme.colorScheme.secondaryContainer, FloatingBarShape),
                    )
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
            // The name of the tab the pill is over, above the bar and following it: the names
            // cannot open inside the row without moving the icons, and the icons are the thing
            // that must not move.
            PillName(
                name = bar.captionName(),
                centre = left + width / 2f,
                visible = bar.dragging,
            )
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
            if (label != null) bar.names[key] = label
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
                bar.names.remove(key)
            }
        }
    }
    // The tab the pill is over lights up while it is over it: the reveal that stands in for the
    // name, in the one place a moving light can leave a mark without moving anything.
    val underPill = bar?.isTarget(key) == true
    val content by animateColorAsState(
        targetValue = if (selected || underPill) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = scheme.defaultEffectsSpec(),
    )
    // The name leaves the bar the moment the pill is lifted - it would be one more thing moving
    // with a light that is meant to pass under the icons - but its room stays, so nothing shifts
    // while the finger is down. Put the pill down and the name comes back.
    val labelAlpha by animateFloatAsState(
        targetValue = if (bar?.dragging == true) 0f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "floating-bar-label-alpha",
    )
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
                visible = selected && label != null,
                enter = expandHorizontally(scheme.defaultSpatialSpec()) + fadeIn(scheme.defaultEffectsSpec()),
                exit = shrinkHorizontally(scheme.defaultSpatialSpec()) + fadeOut(scheme.defaultEffectsSpec()),
            ) {
                Text(
                    text = label.orEmpty(),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .graphicsLayer { alpha = labelAlpha },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The name of the tab under the pill, floating just above the bar.
 *
 * It sits outside the bar's own surface - drawn above it, over whatever the page is - because a
 * name that opened inside the row would have to make room, and making room moves the icons the
 * whole gesture exists to keep still. It follows the pill's middle and swaps with a crossfade, so
 * crossing a tab reads as one name becoming another rather than as a cut.
 */
@Composable
private fun PillName(name: String?, centre: Float, visible: Boolean) {
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(name) { if (!name.isNullOrEmpty()) shown = name }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "floating-bar-name-alpha",
    )
    if (alpha <= 0.01f || shown.isEmpty()) return
    Surface(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints())
                val span = constraints.maxWidth
                // Height nought: the caption is above the bar, not part of it.
                layout(span, 0) {
                    val room = (span - placeable.width).coerceAtLeast(0)
                    val x = (centre - placeable.width / 2f).roundToInt().coerceIn(0, room)
                    placeable.place(x, -placeable.height - NameGap.roundToPx())
                }
            }
            .graphicsLayer { this.alpha = alpha },
        shape = FloatingBarShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Crossfade(
            targetState = shown,
            animationSpec = tween(durationMillis = 120),
            label = "floating-bar-name",
        ) { value ->
            Text(
                text = value,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}
