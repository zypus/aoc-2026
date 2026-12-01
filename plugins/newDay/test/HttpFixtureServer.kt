package newday

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.net.URI
import java.nio.charset.StandardCharsets

internal class HttpFixtureServer(handler: (HttpExchange) -> Unit) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    init {
        server.createContext("/") { exchange -> handler(exchange) }
        server.start()
    }

    val baseUri: URI
        get() = URI.create("http://127.0.0.1:${server.address.port}/")

    override fun close() {
        server.stop(0)
    }
}

internal fun HttpExchange.respond(
    body: String,
    status: Int = 200,
    contentType: String = "text/html; charset=utf-8",
) {
    val bytes = body.toByteArray(StandardCharsets.UTF_8)
    responseHeaders.add("Content-Type", contentType)
    try {
        sendResponseHeaders(status, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    } catch (_: IOException) {
        close()
    }
}
