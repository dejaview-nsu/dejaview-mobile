package ru.dejaview.testing

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import java.io.Closeable
import java.net.InetAddress
import java.net.Proxy

class HttpsBackendFixture : Closeable {
    val server = MockWebServer()
    val http: OkHttpClient
    val origin: String

    init {
        val host = "127.0.0.1"
        val certificate = HeldCertificate.Builder().addSubjectAlternativeName(host).build()
        val tls = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        val trust = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
        http =
            OkHttpClient
                .Builder()
                .proxy(Proxy.NO_PROXY)
                .sslSocketFactory(trust.sslSocketFactory(), trust.trustManager)
                .build()
        server.useHttps(tls.sslSocketFactory(), false)
        server.start(InetAddress.getByName(host), 0)
        origin = "https://$host:${server.port}"
    }

    override fun close() {
        server.shutdown()
        http.connectionPool.evictAll()
    }
}
