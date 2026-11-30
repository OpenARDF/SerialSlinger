package com.openardf.serialslinger.transport

import com.openardf.serialslinger.protocol.SignalSlingerFirmwareSupport

interface DeviceTransport {
    // Only a direct USB link configured for the SignalSlinger application may change mesh mode.
    val isSignalSlingerApplicationUsb: Boolean get() = false

    fun connect()

    fun disconnect()

    fun sendCommands(commands: List<String>)

    fun readAvailableLines(): List<String>
}

object SignalSlingerReadPlan {
    val defaultLoadCommands: List<String> = SignalSlingerFirmwareSupport.resolve(null).fullLoadCommands
}
