package com.example.iris.shared.ui_kit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base ViewModel implementing the **MVI (Model-View-Intent)** pattern
 * with three type parameters:
 *
 * - [State]  — immutable UI state emitted via [uiState] as a [StateFlow].
 * - [Event]  — user intentions dispatched through [onEvent].
 * - [Effect] — one-shot side-effects (toasts, navigation) emitted via [effect].
 *
 * Subclasses override [onEvent] and call [updateState] / [emitEffect] to
 * drive the unidirectional data flow.
 *
 * @param initialState the default state emitted before any events are processed.
 */
abstract class BaseViewModel<State, Event, Effect>(
    initialState: State
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)

    /** Observable UI state. Collectors always receive the latest state immediately. */
    val uiState: StateFlow<State> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<Effect>()

    /** One-shot side-effects. Each emission is delivered to exactly one collector. */
    val effect: SharedFlow<Effect> = _effect.asSharedFlow()

    /** Snapshot of the current state — handy inside event handlers. */
    protected val currentState: State get() = _uiState.value

    /**
     * Override to handle incoming UI [event]s.
     * Call [updateState] and/or [emitEffect] as needed.
     */
    abstract fun onEvent(event: Event)

    /**
     * Atomically transforms the current state using [update].
     *
     * ```kotlin
     * updateState { it.copy(isLoading = true) }
     * ```
     */
    protected fun updateState(update: (State) -> State) {
        _uiState.update(update)
    }

    /**
     * Emits a one-shot [effect] (e.g. navigation, toast).
     * Launched in [viewModelScope] so it survives brief config changes.
     */
    protected fun emitEffect(effect: Effect) {
        viewModelScope.launch {
            _effect.emit(effect)
        }
    }
}