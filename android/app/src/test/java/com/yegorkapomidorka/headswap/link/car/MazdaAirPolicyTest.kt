package com.yegorkapomidorka.headswap.link.car
import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class MazdaAirPolicyTest {
    @Test fun selectedBluetoothOnly() {
        assertTrue(MazdaAirPolicy.bluetoothAllowed("AA:BB:CC:DD:EE:FF", "aa:bb:cc:dd:ee:ff"))
        assertFalse(MazdaAirPolicy.bluetoothAllowed(null, "AA:BB:CC:DD:EE:FF"))
        assertFalse(MazdaAirPolicy.bluetoothAllowed("AA:BB:CC:DD:EE:FF", null))
        assertFalse(MazdaAirPolicy.bluetoothAllowed("AA:BB:CC:DD:EE:FF", "11:22:33:44:55:66"))
    }
    @Test fun negotiatedGroupOwnerOnly() {
        val owner = InetAddress.getByName("192.168.49.1")
        val local = InetAddress.getByName("192.168.49.2")
        assertTrue(MazdaAirPolicy.tcpAllowed(owner, local, owner, local))
        assertFalse(MazdaAirPolicy.tcpAllowed(owner, local, local, local))
        assertFalse(MazdaAirPolicy.tcpAllowed(null, local, owner, local))
        assertFalse(MazdaAirPolicy.tcpAllowed(owner, null, owner, local))
        assertFalse(MazdaAirPolicy.tcpAllowed(owner, local, owner, InetAddress.getByName("10.0.0.5")))
    }
}
