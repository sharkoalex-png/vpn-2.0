package tech.sharko.vpn.service

import android.content.Context
import tech.sharko.vpn.domain.port.ConnectionCommands

class ServiceConnectionCommands(private val context: Context) : ConnectionCommands {
    override fun connect() {
        SharkoVpnService.connect(context)
    }

    override fun disconnect() {
        SharkoVpnService.disconnect(context)
    }
}
