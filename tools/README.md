# Tooling notes

## 1. Xray core artifact

`app/build.gradle.kts` registers the task `fetchXrayCore`, which downloads the
official gomobile bindings and verifies their checksum:

| Item      | Value |
|-----------|-------|
| Project   | [2dust/AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite) (MPL-2.0) |
| Release   | `v26.12.11` |
| Artifact  | `libv2ray.aar` (61,990,203 bytes) |
| SHA-256   | `228e169a49c44a7f49474c8eff900201c035f2e1abe16088dfeeaee491544d20` |
| Target    | `app/libs/libv2ray.aar` (git-ignored) |

`preBuild` depends on that task, so a normal build fetches the file on first
run. To build without network access, place a verified `libv2ray.aar` in
`app/libs/` manually.

The AAR min SDK is 24 and it ships `libgojni.so` for `arm64-v8a`,
`armeabi-v7a`, `x86` and `x86_64`. This project packages `arm64-v8a` and
`x86_64`.

Core entry points used by `tech.sharko.vpn.service.XrayCore`:

```java
Libv2ray.initCoreEnv(envPath, cachePath);
CoreController controller = Libv2ray.newCoreController(callbackHandler);
controller.startLoop(configJson, socksPort);   // core adds the loopback SOCKS inbound
controller.stopLoop();
Libv2ray.checkVersionX();
```

## 2. Optional native TUN bridge

`SharkoVpnService` establishes a real `VpnService` tunnel (address
`198.18.0.1/30`, route `0.0.0.0/0`, configured DNS, optional IPv6) and then
hands the TUN file descriptor to a native bridge. The bridge is declared but
not compiled into this repository:

```kotlin
internal object NativeTun2Socks {
    external fun startSession(tunFd: Int, socksPort: Int, dns: String, mtu: Int): Boolean
    external fun stopSession()
}
```

Contract for an implementation:

* library name `sharko_tun2socks` (packaged as
  `jniLibs/<abi>/libsharko_tun2socks.so`);
* `startSession` forwards IP packets from `tunFd` to the loopback SOCKS5 port
  used by Xray-core and returns `true` only when the pump is running;
* `stopSession` releases every thread and file descriptor.

Without that library, `System.loadLibrary` fails, `Tun2SocksBridge` reports
`isAvailable == false`, and the service releases the tunnel and continues in
the honest fallback mode: Xray-core keeps running with a SOCKS5 inbound on
`127.0.0.1:10808`, the UI states `LOCAL PROXY`, and a `WARN` entry
(`TUN_BRIDGE_UNAVAILABLE`) is written to the journal. The app never reports a
protected tunnel while no packets flow.

A typical implementation wraps [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)
(GPL-3.0) with a small JNI shim. Linking it makes the resulting binary subject
to GPL-3.0, which is why it is not part of this MIT-licensed repository.
