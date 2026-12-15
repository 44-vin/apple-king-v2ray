
package com.appleking.v2ray

import android.util.Base64
import org.json.JSONObject
import java.net.URI

data class ParsedConfig(
    val name: String,
    val protocol: String,
    val server: String,
    val port: Int,
    val originalConfig: String
)

object ConfigParser {

    fun parse(input: String): ParsedConfig {
        val value = input.trim()

        require(value.isNotEmpty()) {
            "Configuration is empty"
        }

        return when {
            value.startsWith("vless://", true) ->
                parseUri(value, "VLESS")

            value.startsWith("vmess://", true) ->
                parseVmess(value)

            value.startsWith("trojan://", true) ->
                parseUri(value, "TROJAN")

            value.startsWith("ss://", true) ->
                parseShadowsocks(value)

            value.startsWith("{") ->
                parseJson(value)

            else -> throw IllegalArgumentException(
                "Unsupported configuration format"
            )
        }
    }

    private fun parseUri(
        value: String,
        protocol: String
    ): ParsedConfig {
        val uri = URI(value)

        val server = uri.host
            ?: throw IllegalArgumentException("Server address missing")

        val port = uri.port

        require(port in 1..65535) {
            "Invalid server port"
        }

        return ParsedConfig(
            name = uri.rawFragment?.let {
                java.net.URLDecoder.decode(it, "UTF-8")
            } ?: "$protocol Profile",
            protocol = protocol,
            server = server,
            port = port,
            originalConfig = value
        )
    }

    private fun parseVmess(value: String): ParsedConfig {
        val encoded = value.removePrefix("vmess://")

        val decoded = String(
            Base64.decode(
                encoded,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            ),
            Charsets.UTF_8
        )

        val json = JSONObject(decoded)

        val server = json.optString("add")
        val port = json.optInt("port")

        require(server.isNotBlank()) {
            "VMess server missing"
        }

        require(port in 1..65535) {
            "Invalid VMess port"
        }

        return ParsedConfig(
            name = json.optString("ps", "VMess Profile"),
            protocol = "VMESS",
            server = server,
            port = port,
            originalConfig = value
        )
    }

    private fun parseShadowsocks(value: String): ParsedConfig {
        val body = value.removePrefix("ss://")
            .substringBefore("#")

        val decoded = try {
            String(
                Base64.decode(
                    body,
                    Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
                ),
                Charsets.UTF_8
            )
        } catch (_: Exception) {
            body
        }

        val serverPart = decoded.substringAfterLast("@")
        val server = serverPart.substringBeforeLast(":")
        val port = serverPart.substringAfterLast(":").toIntOrNull() ?: -1

        require(server.isNotBlank() && port in 1..65535) {
            "Invalid Shadowsocks server details"
        }

        return ParsedConfig(
            name = "Shadowsocks Profile",
            protocol = "SHADOWSOCKS",
            server = server,
            port = port,
            originalConfig = value
        )
    }

    private fun parseJson(value: String): ParsedConfig {
        val json = JSONObject(value)

        val outbounds = json.optJSONArray("outbounds")
            ?: throw IllegalArgumentException("No outbounds found")

        require(outbounds.length() > 0) {
            "No outbound configuration found"
        }

        val outbound = outbounds.getJSONObject(0)
        val settings = outbound.optJSONObject("settings")
            ?: throw IllegalArgumentException("Outbound settings missing")

        val servers = settings.optJSONArray("servers")
        val server = if (servers != null && servers.length() > 0) {
            servers.getJSONObject(0)
        } else {
            settings
        }

        val address = server.optString("address")
        val port = server.optInt("port")
        val protocol = outbound.optString("protocol", "UNKNOWN")

        require(address.isNotBlank()) {
            "Server address missing in JSON"
        }

        require(port in 1..65535) {
            "Server port missing or invalid in JSON"
        }

        return ParsedConfig(
            name = outbound.optString("tag", "Xray JSON Profile"),
            protocol = protocol.uppercase(),
            server = address,
            port = port,
            originalConfig = value
        )
    }
}
