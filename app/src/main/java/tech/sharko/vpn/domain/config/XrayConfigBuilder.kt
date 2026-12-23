package tech.sharko.vpn.domain.config

import tech.sharko.vpn.domain.model.AppSettings
import tech.sharko.vpn.domain.model.RoutingOutbound
import tech.sharko.vpn.domain.model.Security
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.domain.model.Transport

object XrayConfigBuilder {
    const val SOCKS_INBOUND_TAG = "sharko-socks-in"
    const val TUN_INBOUND_TAG = "sharko-tun-in"
    const val TUN_INTERFACE_NAME = "tun0"
    const val PROXY_OUTBOUND_TAG = "sharko-proxy"

    fun build(
        profile: ServerProfile,
        settings: AppSettings,
        socksPort: Int = settings.socksPort,
        tunMtu: Int? = null,
        extraRules: List<tech.sharko.vpn.domain.model.RoutingRule> = emptyList()
    ): String {
        val builder = JsonBuilder()
        builder.obj {
            key("log").obj {
                key("loglevel").value("warning")
                key("error").value("")
            }
            key("inbounds").array {
                obj {
                    key("tag").value(SOCKS_INBOUND_TAG)
                    key("protocol").value("socks")
                    key("listen").value("127.0.0.1")
                    key("port").value(socksPort)
                    key("settings").obj {
                        key("auth").value("noauth")
                        key("udp").value(true)
                    }
                }
                if (tunMtu != null) {
                    obj {
                        key("tag").value(TUN_INBOUND_TAG)
                        key("protocol").value("tun")
                        key("settings").obj {
                            key("name").value(TUN_INTERFACE_NAME)
                            key("mtu").value(tunMtu)
                        }
                        key("sniffing").obj {
                            key("enabled").value(true)
                            key("destOverride").array {
                                value("http")
                                value("tls")
                                value("quic")
                            }
                        }
                    }
                }
            }
            key("dns").obj {
                key("servers").array {
                    value(settings.dnsPrimary)
                    value(settings.dnsSecondary)
                }
                if (!settings.ipv6Enabled) {
                    key("queryStrategy").value("UseIPv4")
                }
            }
            key("outbounds").array {
                if (profile.protocol == tech.sharko.vpn.domain.model.Protocol.HYSTERIA2) {
                    obj {
                        key("tag").value(PROXY_OUTBOUND_TAG)
                        key("protocol").value("hysteria")
                        key("settings").obj {
                            key("version").value(2)
                            key("address").value(profile.address)
                            key("port").value(profile.port)
                        }
                        key("streamSettings").obj {
                            key("network").value("hysteria")
                            key("security").value("tls")
                            key("tlsSettings").obj {
                                key("serverName").value(profile.sni ?: profile.address)
                                if (profile.alpn.isNotEmpty()) {
                                    key("alpn").array { profile.alpn.forEach { value(it) } }
                                }
                                key("allowInsecure").value(profile.allowInsecure)
                            }
                            key("hysteriaSettings").obj {
                                key("version").value(2)
                                key("auth").value(profile.password.orEmpty())
                            }
                        }
                    }
                } else obj {
                    key("tag").value(PROXY_OUTBOUND_TAG)
                    key("protocol").value("vless")
                    key("settings").obj {
                        key("vnext").array {
                            obj {
                                key("address").value(profile.address)
                                key("port").value(profile.port)
                                key("users").array {
                                    obj {
                                        key("id").value(profile.identifier.orEmpty())
                                        key("encryption").value(profile.encryption?.takeIf { it.isNotBlank() } ?: "none")
                                        profile.flow?.takeIf { it.isNotBlank() }?.let { key("flow").value(it) }
                                    }
                                }
                            }
                        }
                    }
                    key("streamSettings").obj {
                        key("network").value(profile.transport.id)
                        key("security").value(profile.security.id)
                        when (profile.security) {
                            Security.REALITY -> {
                                key("realitySettings").obj {
                                    key("serverName").value(profile.sni ?: profile.address)
                                    key("fingerprint").value(profile.fingerprint ?: "chrome")
                                    key("publicKey").value(profile.publicKey.orEmpty())
                                    key("shortId").value(profile.shortId.orEmpty())
                                    key("spiderX").value(profile.spiderX ?: "/")
                                    key("show").value(false)
                                }
                            }
                            Security.TLS -> {
                                key("tlsSettings").obj {
                                    key("serverName").value(profile.sni ?: profile.address)
                                    profile.fingerprint?.takeIf { it.isNotBlank() }?.let { key("fingerprint").value(it) }
                                    profile.alpn.takeIf { it.isNotEmpty() }?.let { protocols ->
                                        key("alpn").array { protocols.forEach(::value) }
                                    }
                                    profile.allowInsecure.let { key("allowInsecure").value(it) }
                                }
                            }
                            Security.NONE -> Unit
                        }
                        when (profile.transport) {
                            Transport.WS -> {
                                key("wsSettings").obj {
                                    key("path").value(profile.path ?: "/")
                                    profile.host?.takeIf { it.isNotBlank() }?.let {
                                        key("headers").obj {
                                            key("Host").value(it)
                                        }
                                    }
                                }
                            }
                            Transport.GRPC -> {
                                key("grpcSettings").obj {
                                    key("serviceName").value(profile.serviceName ?: "")
                                    key("multiMode").value(false)
                                }
                            }
                            Transport.XHTTP -> {
                                key("xhttpSettings").obj {
                                    key("path").value(profile.path ?: "/")
                                    profile.host?.takeIf { it.isNotBlank() }?.let { key("host").value(it) }
                                }
                            }
                            Transport.HTTP_UPGRADE -> {
                                key("httpupgradeSettings").obj {
                                    key("path").value(profile.path ?: "/")
                                    profile.host?.takeIf { it.isNotBlank() }?.let { key("host").value(it) }
                                }
                            }
                            Transport.HYSTERIA -> Unit
                            Transport.H2 -> {
                                key("httpSettings").obj {
                                    key("path").value(profile.path ?: "/")
                                    profile.host?.takeIf { it.isNotBlank() }?.let {
                                        key("host").array { value(it) }
                                    }
                                }
                            }
                            Transport.TCP -> {
                                key("tcpSettings").obj {
                                    key("header").obj {
                                        key("type").value(profile.headerType?.takeIf { it.isNotBlank() } ?: "none")
                                    }
                                }
                            }
                        }
                    }
                }
                obj {
                    key("tag").value("direct")
                    key("protocol").value("freedom")
                }
                obj {
                    key("tag").value("block")
                    key("protocol").value("blackhole")
                    key("settings").obj { key("response").obj { key("type").value("http") } }
                }
            }
            key("routing").obj {
                key("domainStrategy").value(settings.domainStrategy.id)
                key("rules").array {
                    (settings.routingRules + extraRules).forEach { rule ->
                        obj {
                            key("type").value("field")
                            key("outboundTag").value(
                                when (rule.outbound) {
                                    RoutingOutbound.PROXY -> PROXY_OUTBOUND_TAG
                                    RoutingOutbound.DIRECT -> "direct"
                                    RoutingOutbound.BLOCK -> "block"
                                }
                            )
                            if (rule.matcher.startsWith("geoip:")) {
                                key("ip").array { value(rule.matcher) }
                            } else {
                                key("domain").array { value(rule.matcher) }
                            }
                        }
                    }
                    obj {
                        key("type").value("field")
                        key("outboundTag").value("block")
                        key("domain").array { value("geosite:category-ads-all") }
                    }
                }
            }
        }
        return builder.toString()
    }
}

class JsonBuilder {
    private val builder = StringBuilder()
    private val states = ArrayDeque<Boolean>()
    private var pendingKey = false

    fun obj(block: JsonBuilder.() -> Unit) = container('{', '}', block)

    fun array(block: JsonBuilder.() -> Unit) = container('[', ']', block)

    fun key(name: String): JsonBuilder {
        separate()
        builder.append('"').append(escape(name)).append('"').append(':')
        pendingKey = true
        return this
    }

    fun value(text: String): JsonBuilder {
        separate()
        builder.append('"').append(escape(text)).append('"')
        return this
    }

    fun value(number: Int): JsonBuilder {
        separate()
        builder.append(number)
        return this
    }

    fun value(flag: Boolean): JsonBuilder {
        separate()
        builder.append(flag)
        return this
    }

    private fun container(open: Char, close: Char, block: JsonBuilder.() -> Unit) {
        separate()
        builder.append(open)
        states.addLast(true)
        block()
        states.removeLast()
        builder.append(close)
    }

    private fun separate() {
        if (pendingKey) {
            pendingKey = false
            return
        }
        val isFirst = states.lastOrNull()
        if (isFirst == null) return
        if (isFirst) {
            states.removeLast()
            states.addLast(false)
        } else {
            builder.append(',')
        }
    }

    private fun escape(text: String): String {
        val out = StringBuilder(text.length + 8)
        for (char in text) {
            when (char) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (char < ' ') out.append("\\u%04x".format(char.code)) else out.append(char)
            }
        }
        return out.toString()
    }

    override fun toString(): String = builder.toString()
}
