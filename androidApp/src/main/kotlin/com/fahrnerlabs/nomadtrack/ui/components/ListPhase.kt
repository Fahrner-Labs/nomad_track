package com.fahrnerlabs.nomadtrack.ui.components

/**
 * The three states a list screen crossfades between: a loading skeleton, an
 * empty state, or real content. Lets screens animate the skeleton→content swap
 * (content fades in on load) instead of snapping.
 */
enum class ListPhase { LOADING, EMPTY, CONTENT }
