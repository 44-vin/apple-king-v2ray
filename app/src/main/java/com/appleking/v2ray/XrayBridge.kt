
package com.appleking.v2ray

import org.json.JSONObject
import org.json.JSONArray
import java.lang.reflect.Proxy
import android.net.VpnService

object XrayBridge {

    private const val API_CLASS = "libXray.LibXray"
    private const val CONTROLLER_CLASS = "libXray.DialerController"

    private fun api(): Class<*> {
        return Class.forName(API_CLASS)
    }

    fun invoke(
        method: String,
        payload: JSONObject = JSONObject()
    ): JSONObject {

        val request = JSONObject()
            .put("apiVersion", 3)
            .put("method", method)
            .put("payload", payload)

        val response = api()
            .getMethod("invoke", String::class.java)
            .invoke(null, request.toString()) as String

        val result = JSONObject(response)

        if (!result.optBoolean("success")) {
            throw Exception(result.optString("error"))
        }

        return result
    }

    fun registerProtection(service: VpnService) {

        val controller = Class.forName(CONTROLLER_CLASS)

        val proxy = Proxy.newProxyInstance(
            controller.classLoader,
            arrayOf(controller)
        ) { _, method, args ->

            when (method.name.lowercase()) {

                "protectfd" -> {
                    val fd = (args?.get(0) as Number).toInt()
                    service.protect(fd)
                }

                "tostring" -> "AppleKingSocketProtector"
                "hashcode" -> System.identityHashCode(service)
                "equals" -> false

                else -> false
            }
        }

        api()
            .getMethod("registerDialerController", controller)
            .invoke(null, proxy)

        api()
            .getMethod(
                "setDNS",
                controller,
                String::class.java
            )
            .invoke(null, proxy, "1.1.1.1:53")
    }

    fun resetDNS() {
        runCatching {
            api().getMethod("resetDNS").invoke(null)
        }
    }

    fun buildConfig(profile: String, fd: Int): String {

        val result = invoke(
            "convertShareLinksToXrayJson",
            JSONObject().put("text", profile)
        )

        val data = result.getJSONObject("data")
        val source = data.getJSONArray("outbounds")

        val outbounds = JSONArray()
        var proxyTag = ""

        for (i in 0 until source.length()) {
            val item = source.getJSONObject(i)

            if (proxyTag.isBlank()) {
                proxyTag = item.optString("tag")
            }

            outbounds.put(item)
        }

        if (outbounds.length() == 0) {
            throw Exception("No valid outbound configuration")
        }

        if (proxyTag.isBlank()) proxyTag = "proxy"

        outbounds.put(
            JSONObject()
                .put("tag", "direct")
                .put("protocol", "freedom")
        )

        val inbound = JSONObject()
            .put("tag", "appleking-tun")
            .put("protocol", "tun")
            .put(
                "settings",
                JSONObject()
                    .put("name", "appleking0")
                    .put("MTU", 1500)
                    .put("userLevel", 0)
            )

        val root = JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put(
                "dns",
                JSONObject().put(
                    "servers",
                    JSONArray()
                        .put("1.1.1.1")
                        .put("8.8.8.8")
                )
            )
            .put("inbounds", JSONArray().put(inbound))
            .put("outbounds", outbounds)
            .put(
                "routing",
                JSONObject()
                    .put("domainStrategy", "AsIs")
                    .put(
                        "rules",
                        JSONArray().put(
                            JSONObject()
                                .put("type", "field")
                                .put(
                                    "inboundTag",
                                    JSONArray().put("appleking-tun")
                                )
                                .put("outboundTag", proxyTag)
                        )
                    )
            )
            .put(
                "env",
                JSONObject().put("xray.tun.fd", fd.toString())
            )

        return root.toString()
    }
}
