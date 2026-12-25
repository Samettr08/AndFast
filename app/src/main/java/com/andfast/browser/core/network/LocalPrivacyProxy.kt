package com.andfast.browser.core.network

import com.andfast.browser.core.model.DohProvider
import com.andfast.browser.core.model.NetworkMode
import com.andfast.browser.core.privacy.BlocklistEngine
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Embedded localhost HTTP/HTTPS CONNECT proxy server used in FAST_DOH and CUSTOM_PROXY modes.
 * - In FAST_DOH mode: resolves ALL hostnames via DNS-over-HTTPS (never leaking plain UDP-53 DNS),
 *   enforces tracker blocking and optional HTTPS-Only policy.
 * - In CUSTOM_PROXY mode: relays requests over SOCKS5 with ATYP=0x03 (remote hostname resolution),
 *   preserving .onion resolution and preventing local DNS leaks.
 */
class LocalPrivacyProxy(
    private val blocklistEngine: BlocklistEngine
) {
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private val running = AtomicBoolean(false)
    private var executor: ExecutorService? = null

    @Volatile
    var port: Int = -1
        private set

    @Volatile
    private var mode: NetworkMode = NetworkMode.FAST_DOH

    @Volatile
    private var dohProvider: DohProvider = DohProvider.QUAD9

    @Volatile
    private var httpsOnly: Boolean = true

    @Volatile
    private var adBlockEnabled: Boolean = true

    @Volatile
    private var customHost: String = "127.0.0.1"

    @Volatile
    private var customPort: Int = 9050

    @Volatile
    private var dohClient: DnsOverHttps = buildDoh(DohProvider.QUAD9)

    fun configure(
        mode: NetworkMode,
        dohProvider: DohProvider,
        httpsOnly: Boolean,
        adBlockEnabled: Boolean,
        customHost: String,
        customPort: Int
    ) {
        this.mode = mode
        if (this.dohProvider != dohProvider) {
            this.dohProvider = dohProvider
            this.dohClient = buildDoh(dohProvider)
        }
        this.httpsOnly = httpsOnly
        this.adBlockEnabled = adBlockEnabled
        this.customHost = customHost.trim().ifEmpty { "127.0.0.1" }
        this.customPort = customPort.coerceIn(1, 65535)
    }

    @Synchronized
    fun start(): Int {
        if (running.get() && port > 0) return port
        val server = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
        serverSocket = server
        port = server.localPort
        executor = Executors.newCachedThreadPool()
        running.set(true)

        acceptThread = Thread({
            while (running.get() && !server.isClosed) {
                try {
                    val client = server.accept()
                    executor?.execute { handleClient(client) }
                } catch (_: IOException) {
                    if (!running.get()) break
                }
            }
        }, "AndFast-LocalProxy").apply {
            isDaemon = true
            start()
        }
        return port
    }

    @Synchronized
    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        port = -1
        executor?.shutdownNow()
        executor = null
    }

    private fun buildDoh(provider: DohProvider): DnsOverHttps {
        val bootstrapClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val ips = provider.bootstrapIps.mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }
        return DnsOverHttps.Builder()
            .client(bootstrapClient)
            .url(provider.url.toHttpUrl())
            .bootstrapDnsHosts(ips)
            .resolvePrivateAddresses(false)
            .resolvePublicAddresses(true)
            .build()
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            socket.soTimeout = 30_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val headerBytes = readHttpHeaderBlock(input) ?: return
            val headerText = headerBytes.toString(StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 3) return

            val method = parts[0].uppercase()
            val target = parts[1]

            if (method == "CONNECT") {
                val hostPort = parseHostPort(target, 443) ?: return
                val host = hostPort.first
                val targetPort = hostPort.second

                if (adBlockEnabled && blocklistEngine.isBlockedHost(host)) {
                    writeSimpleResponse(output, 403, "Blocked by AndFast Shield")
                    return
                }

                val upstream = openUpstreamSocket(host, targetPort)
                if (upstream == null) {
                    writeSimpleResponse(output, 502, "Upstream Connection Failed")
                    return
                }

                upstream.use { remote ->
                    output.write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: AndFast\r\n\r\n".toByteArray())
                    output.flush()
                    relayBidirectional(input, output, remote.getInputStream(), remote.getOutputStream())
                }
            } else {
                // Plain HTTP request
                val hostPort = parseUrlHostPort(target, lines) ?: return
                val host = hostPort.first
                val targetPort = hostPort.second
                val isOnionOrLocal = host.endsWith(".onion") || host == "localhost" || host == "127.0.0.1"

                if (adBlockEnabled && blocklistEngine.isBlockedHost(host)) {
                    writeSimpleResponse(output, 403, "Blocked by AndFast Shield")
                    return
                }

                if (httpsOnly && !isOnionOrLocal) {
                    val upgraded = if (target.startsWith("http://", ignoreCase = true)) {
                        "https://" + target.substring(7)
                    } else null
                    if (upgraded != null) {
                        val redirect = "HTTP/1.1 307 Temporary Redirect\r\nLocation: $upgraded\r\nConnection: close\r\n\r\n"
                        output.write(redirect.toByteArray())
                        output.flush()
                    } else {
                        writeSimpleResponse(output, 426, "HTTPS Required by AndFast")
                    }
                    return
                }

                val upstream = openUpstreamSocket(host, targetPort)
                if (upstream == null) {
                    writeSimpleResponse(output, 502, "Upstream Connection Failed")
                    return
                }

                upstream.use { remote ->
                    val remoteOut = remote.getOutputStream()
                    val rewrittenHeaders = rewriteAbsoluteRequestToRelative(headerText)
                    remoteOut.write(rewrittenHeaders.toByteArray(StandardCharsets.ISO_8859_1))
                    remoteOut.flush()
                    relayBidirectional(input, output, remote.getInputStream(), remoteOut)
                }
            }
        }
    }

    private fun openUpstreamSocket(host: String, targetPort: Int): Socket? {
        return when (mode) {
            NetworkMode.CUSTOM_PROXY -> openViaSocks5(host, targetPort)
            else -> openViaDoh(host, targetPort)
        }
    }

    private fun openViaDoh(host: String, targetPort: Int): Socket? {
        if (host.endsWith(".onion", ignoreCase = true)) {
            // Never leak .onion DNS lookups to clearnet DoH
            return null
        }
        val addresses = runCatching { dohClient.lookup(host) }.getOrNull()
            ?: runCatching { dohClient.lookup(host) }.getOrNull()
            ?: return null
        for (addr in addresses) {
            val s = Socket()
            try {
                s.connect(InetSocketAddress(addr, targetPort), 12_000)
                s.soTimeout = 30_000
                return s
            } catch (_: IOException) {
                runCatching { s.close() }
            }
        }
        return null
    }

    private fun openViaSocks5(host: String, targetPort: Int): Socket? {
        val sock = Socket()
        return try {
            sock.connect(InetSocketAddress(customHost, customPort), 12_000)
            sock.soTimeout = 30_000
            val out = sock.getOutputStream()
            val inp = sock.getInputStream()

            // SOCKS5 no-auth greeting
            out.write(byteArrayOf(0x05, 0x01, 0x00))
            out.flush()
            val greetingResp = ByteArray(2)
            if (readExact(inp, greetingResp) != 2 || greetingResp[0] != 0x05.toByte() || greetingResp[1] != 0x00.toByte()) {
                sock.close()
                return null
            }

            // SOCKS5 CONNECT with ATYP=0x03 (domain name -> remote DNS resolution)
            val hostBytes = host.toByteArray(StandardCharsets.UTF_8)
            if (hostBytes.size > 255) {
                sock.close()
                return null
            }
            val req = ByteArray(7 + hostBytes.size)
            req[0] = 0x05
            req[1] = 0x01 // CONNECT
            req[2] = 0x00 // RSV
            req[3] = 0x03 // DOMAINNAME
            req[4] = hostBytes.size.toByte()
            System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
            req[5 + hostBytes.size] = ((targetPort ushr 8) and 0xFF).toByte()
            req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
            out.write(req)
            out.flush()

            val replyHeader = ByteArray(4)
            if (readExact(inp, replyHeader) != 4 || replyHeader[1] != 0x00.toByte()) {
                sock.close()
                return null
            }
            val addrLen = when (replyHeader[3].toInt() and 0xFF) {
                0x01 -> 4
                0x04 -> 16
                0x03 -> inp.read().coerceAtLeast(0)
                else -> 0
            }
            if (addrLen > 0) readExact(inp, ByteArray(addrLen))
            readExact(inp, ByteArray(2)) // bound port
            sock
        } catch (_: Exception) {
            runCatching { sock.close() }
            null
        }
    }

    private fun relayBidirectional(
        clientIn: InputStream,
        clientOut: OutputStream,
        remoteIn: InputStream,
        remoteOut: OutputStream
    ) {
        val t1 = Thread {
            copyStream(clientIn, remoteOut)
            runCatching { remoteOut.flush() }
        }.apply { isDaemon = true; start() }

        copyStream(remoteIn, clientOut)
        runCatching { clientOut.flush() }
        runCatching { t1.join(500) }
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buf = ByteArray(16 * 1024)
        try {
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                output.write(buf, 0, read)
                output.flush()
            }
        } catch (_: IOException) {
            // Stream closed normally
        }
    }

    private fun readHttpHeaderBlock(input: BufferedInputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var prev3 = 0
        var prev2 = 0
        var prev1 = 0
        var count = 0
        while (count < 32 * 1024) {
            val b = input.read()
            if (b == -1) return if (baos.size() > 0) baos.toByteArray() else null
            baos.write(b)
            count++
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                return baos.toByteArray()
            }
            prev3 = prev2
            prev2 = prev1
            prev1 = b
        }
        return null
    }

    private fun readExact(input: InputStream, dest: ByteArray): Int {
        var offset = 0
        while (offset < dest.size) {
            val n = input.read(dest, offset, dest.size - offset)
            if (n <= 0) break
            offset += n
        }
        return offset
    }

    private fun parseHostPort(target: String, defaultPort: Int): Pair<String, Int>? {
        val clean = target.trim()
        val idx = clean.lastIndexOf(':')
        if (idx > 0 && !clean.startsWith("[")) {
            val host = clean.substring(0, idx)
            val p = clean.substring(idx + 1).toIntOrNull() ?: defaultPort
            return host to p
        }
        return clean to defaultPort
    }

    private fun parseUrlHostPort(target: String, headers: List<String>): Pair<String, Int>? {
        if (target.startsWith("http://", ignoreCase = true)) {
            val withoutScheme = target.substring(7)
            val authority = withoutScheme.substringBefore('/')
            return parseHostPort(authority, 80)
        }
        val hostHeader = headers.firstOrNull { it.startsWith("Host:", ignoreCase = true) }
            ?.substringAfter(":")?.trim() ?: return null
        return parseHostPort(hostHeader, 80)
    }

    private fun rewriteAbsoluteRequestToRelative(headerText: String): String {
        val firstLineEnd = headerText.indexOf("\r\n")
        if (firstLineEnd == -1) return headerText
        val firstLine = headerText.substring(0, firstLineEnd)
        val parts = firstLine.split(" ")
        if (parts.size < 3) return headerText
        val target = parts[1]
        val newTarget = if (target.startsWith("http://", ignoreCase = true)) {
            val idx = target.indexOf('/', 7)
            if (idx >= 0) target.substring(idx) else "/"
        } else target
        val rest = headerText.substring(firstLineEnd)
        return "${parts[0]} $newTarget ${parts[2]}$rest"
            .replace(Regex("Proxy-Connection:.*?\r\n", RegexOption.IGNORE_CASE), "")
    }

    private fun writeSimpleResponse(output: OutputStream, code: Int, message: String) {
        val body = message.toByteArray()
        val resp = "HTTP/1.1 $code $message\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        runCatching {
            output.write(resp.toByteArray())
            output.write(body)
            output.flush()
        }
    }
}
