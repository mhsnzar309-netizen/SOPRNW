# Frostline • native preview

[Android APK](https://github.com/mhsnzar309-netizen/SOPRNW/releases/download/ice-1.1-preview/Frostline.apk) · [Windows builds](https://github.com/mhsnzar309-netizen/SOPRNW/actions/workflows/native.yml?query=branch%3Anative-release)

Paste a single profile or an HTTPS subscription and choose a compatible server.
Subscriptions accept plain or Base64 lines. The TCP timing control measures the server socket only.
Links stay in memory. No account, telemetry or bundled servers.

* Shadowsocks SIP002 with AES-128-GCM or AES-256-GCM, no plugins.
* VLESS TCP with security=tls and no flow, or Trojan TCP/TLS. Standard certificate checks, optional sni. Browser fingerprints are not emulated.
* Android 8+ VPN mode routes IPv4 TCP and translates DNS to TCP via the server (default resolver 1.1.1.1). Enter comma-separated package IDs for apps that should connect directly. The client itself is excluded. Other UDP and IPv6 are unavailable in VPN mode.
* Windows and Android proxy mode use SOCKS5 CONNECT on 127.0.0.1 port 10808. Configure the apps you want to use it, including remote DNS. Other apps on the device can also use this unauthenticated listener. Keep the app open.
* The VPN indicator means a local interface exists. Traffic received indicates the relay returned data. This is an experimental implementation without device or server interoperability validation. The Android TCP bridge uses a small window and one outstanding return segment. It does not implement a full TCP stack. No VMess, REALITY, WebSocket, gRPC, WireGuard, kill switch or Windows system VPN.

## Source and builds

The native-release branch contains the independent native project. core/Relay.java handles local SOCKS5 and Shadowsocks records. core/Pipe.java connects each stream. android/Tunnel.java handles IPv4 packets. Cryptographic primitives come from the platform.

For Android set ANDROID_HOME (platform 36 and build tools 36.0.0), ICE_KEY (private keystore path) and ICE_PASS (password), then run bash build.sh with a JDK and zip. Keep the signing key private and increment versionCode for updates.
Windows uses JDK 21 jpackage as shown in .github/workflows/native.yml. Extract the full artifact before launching Frostline.exe.
