package com.vayunmathur.youpipe.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * A subscription group, whether or not it holds any channel yet.
 *
 * Groups used to exist only as rows of [SubscriptionCategory] - one row per channel in the group -
 * which made "a group with nothing in it" unrepresentable: naming one and adding channels were the
 * same act, so the create form had to insist on at least one checkbox. Creating a group by name
 * alone needs somewhere for the name to live, so it lives here, and the membership rows stay where
 * they were. A group is therefore its name plus however many [SubscriptionCategory] rows happen to
 * carry it.
 */
@Entity
data class SubscriptionGroup(
    @PrimaryKey val category: String,
)
