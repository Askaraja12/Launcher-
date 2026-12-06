package com.example.bridge

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

data class HostProbeResult(
    val reachable: Boolean,
    val latencyMs: Long?,
    val detail: String
)

data class AcServerInfo(
    val name: String,
    val track: String,
    val clients: Int,
    val maxClients: Int,
    val cars: List<String>,
    val timeLeftSeconds: Int,
    val hasPassword: Boolean
)

class NetworkBridgeClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    suspend fun sendWakeOnLan(
        macAddress: String,
        broadcastIp: String = "255.255.255.255",
        port: Int = 9
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val macBytes = parseMacBytes(macAddress)
            val packetBytes = ByteArray(6 + 16 * macBytes.size)
            for (i in 0 until 6) {
                packetBytes[i] = 0xFF.toByte()
            }
            for (i in 6 until packetBytes.size step macBytes.size) {
                System.arraycopy(macBytes, 0, packetBytes, i, macBytes.size)
            }

            val address = InetAddress.getByName(broadcastIp.ifBlank { "255.255.255.255" })
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val packet = DatagramPacket(packetBytes, packetBytes.size, address, port)
                socket.send(packet)
            }
            "Magic Packet WoL dikirim ke $macAddress ($broadcastIp:$port)"
        }
    }

    suspend fun probeHostTcp(
        ip: String,
        port: Int,
        timeoutMs: Int = 1500
    ): HostProbeResult = withContext(Dispatchers.IO) {
        if (ip.isBlank()) {
            return@withContext HostProbeResult(false, null, "IP host kosong")
        }
        val start = System.currentTimeMillis()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip.trim(), port), timeoutMs)
            }
            val elapsed = System.currentTimeMillis() - start
            HostProbeResult(true, elapsed, "Port $port aktif (${elapsed} ms)")
        } catch (e: Exception) {
            HostProbeResult(false, null, "Port $port tidak merespons: ${e.javaClass.simpleName}")
        }
    }

    suspend fun queryAcServerInfo(ip: String, httpPort: Int): Result<AcServerInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanIp = ip.trim()
                require(cleanIp.isNotEmpty()) { "IP server kosong" }
                val request = Request.Builder()
                    .url("http://$cleanIp:$httpPort/INFO")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code} dari server AC")
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val carsJson = json.optJSONArray("cars")
                    val cars = buildList {
                        if (carsJson != null) {
                            for (i in 0 until carsJson.length()) {
                                add(carsJson.optString(i))
                            }
                        }
                    }
                    AcServerInfo(
                        name = json.optString("name", "Assetto Corsa Server"),
                        track = json.optString("track", "-"),
                        clients = json.optInt("clients", 0),
                        maxClients = json.optInt("maxclients", 0),
                        cars = cars,
                        timeLeftSeconds = json.optInt("timeleft", 0),
                        hasPassword = json.optBoolean("pass", false)
                    )
                }
            }
        }

    private fun parseMacBytes(mac: String): ByteArray {
        val hexParts = mac.trim().split(":", "-")
        require(hexParts.size == 6) {
            "Format MAC harus AA:BB:CC:DD:EE:FF"
        }
        return ByteArray(6) { idx ->
            hexParts[idx].toInt(16).toByte()
        }
    }
}
