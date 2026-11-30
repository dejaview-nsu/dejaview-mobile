package ru.dejaview.network

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dejaview.contracts.AppError
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class TransportFailureTest {
    @Test
    fun distinguishesOfflineFromReadAndTotalCallTimeout() =
        runBlocking {
            val cases =
                listOf(
                    UnknownHostException() to AppError.Offline(),
                    SocketTimeoutException() to AppError.Timeout(),
                    InterruptedIOException("timeout") to AppError.Timeout(),
                )
            for ((exception, expected) in cases) {
                val http = OkHttpClient.Builder().addInterceptor { throw exception }.build()
                val reply = BackendClient("https://api.example.test", http).send("search/image")
                assertEquals(0, reply.status)
                assertEquals(expected, reply.error)
            }
        }
}
