package com.yegorkapomidorka.headswap.link.car

import java.net.InetAddress

/** Only the selected Bluetooth device and negotiated Wi-Fi Direct endpoints. */
object MazdaAirPolicy {
    fun bluetoothAllowed(selected: String?, remote: String?): Boolean = CarMac.same(selected, remote)
    fun tcpAllowed(owner: InetAddress?, localGroupIp: InetAddress?, peer: InetAddress, local: InetAddress): Boolean =
        owner != null && localGroupIp != null && owner == peer && localGroupIp == local
}
