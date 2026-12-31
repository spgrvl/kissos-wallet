package com.spgrvl.kissos.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Stack
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Stable
@Singleton
class Navigation @Inject constructor() {
  /** A visit to a [screen]. Going back to it is the same visit; opening the screen again is a new one. */
  private class Visit(val screen: Screen, val id: UUID = UUID.randomUUID())

  private var current: Visit? by mutableStateOf(null)

  val currentScreen: Screen?
    get() = current?.screen

  /** Tells visits to the same screen apart. */
  val currentVisitId: UUID?
    get() = current?.id

  @Deprecated("Legacy code. Don't use it, please.")
  val modalBackHandling: Stack<ModalBackHandler> = Stack()

  @Deprecated("Legacy code. Use Compose `BackHandler {}` instead.")
  val onBackPressed: MutableMap<Screen, () -> Boolean> = mutableMapOf()

  private val backStack: Stack<Visit> = Stack()
  private var last: Visit? = null
  val lastScreen: Screen?
    get() = last?.screen

  @Deprecated("Legacy code. Don't use it, please.")
  data class ModalBackHandler(
    val id: UUID,
    val onBackPressed: () -> Boolean
  )

  @Deprecated("Legacy code. Don't use it, please.")
  fun lastModalBackHandlerId(): UUID? {
    return if (modalBackHandling.isEmpty()) {
      null
    } else {
      modalBackHandling.peek().id
    }
  }

  fun navigateTo(screen: Screen) {
    last?.let(backStack::push)
    switchTo(Visit(screen))
  }

  fun backStackEmpty() = backStack.empty()

  private fun popBackStack() {
    backStack.pop()
  }

  @Deprecated("Legacy code. Don't use it, please.")
  fun onBackPressed(): Boolean {
    if (modalBackHandling.isNotEmpty()) {
      return modalBackHandling.peek().onBackPressed()
    }
    val specialHandling = onBackPressed.getOrDefault(currentScreen) { false }.invoke()
    return specialHandling || back()
  }

  fun back(): Boolean {
    if (!backStack.empty()) {
      switchTo(backStack.pop())
      return true
    }
    return false
  }

  /** Whether the user can still go back to it. */
  fun isInBackStack(visitId: UUID): Boolean = backStack.any { it.id == visitId }

  private fun switchTo(visit: Visit) {
    current = visit
    last = visit
  }

  fun resetBackStack() {
    while (!backStackEmpty()) {
      popBackStack()
    }
    last = null
  }
}
