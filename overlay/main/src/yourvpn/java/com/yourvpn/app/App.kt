package com.yourvpn.app

import de.blinkt.openvpn.core.ICSOpenVPNApplication

// Sky VPN ki Application: OpenVPN engine ki bunyaad wahi, bas apni settings shuru karte hain.
class App : ICSOpenVPNApplication() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
    }
}
