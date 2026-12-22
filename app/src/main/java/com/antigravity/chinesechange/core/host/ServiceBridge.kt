package com.antigravity.chinesechange.core.host

import com.antigravity.chinesechange.core.model.ServiceRuntimeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object ServiceBridge {

    private val _state = MutableStateFlow(ServiceRuntimeState())
    val state: StateFlow<ServiceRuntimeState> = _state.asStateFlow()

    @Volatile
    var onConfigChanged: (() -> Unit)? = null

    fun updateState(transform: (ServiceRuntimeState) -> ServiceRuntimeState) {
        _state.update(transform)
    }

    fun notifyConfigChanged() {
        onConfigChanged?.invoke()
    }
}
