package tech.sharko.vpn.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tech.sharko.vpn.domain.model.VpnStatus

object VpnController {
    private val mutableStatus = MutableStateFlow(VpnStatus())

    val status: StateFlow<VpnStatus> = mutableStatus.asStateFlow()

    fun reset() {
        mutableStatus.value = VpnStatus()
    }

    fun publish(transform: (VpnStatus) -> VpnStatus) {
        mutableStatus.value = transform(mutableStatus.value)
    }

    fun set(status: VpnStatus) {
        mutableStatus.value = status
    }
}
