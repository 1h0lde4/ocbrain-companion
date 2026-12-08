package ai.ocbrain.companion.connection

import android.content.Context
import android.net.Uri
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.InetAddress
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.time.Instant
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

class CompanionPairingException(message: String, cause: Throwable? = null) :
    IOException(message, cause)

/**
 * Connects only to HTTPS endpoints encoded in the PC-generated QR.
 *
 * The TLS trust anchor is the PC SubjectPublicKeyInfo SHA-256 pin carried by
 * that QR. OkHttp's normal hostname verifier remains enabled, so the pinned
 * certificate must also contain a SAN matching the IP literal in the endpoint.
 */
class PairingClient(private val context: Context) {

    suspend fun pair(qrContents: String): PairedPc {
        val code = parseAndValidateQr(qrContents)
        val pinBytes = try {
            Base64.getDecoder().decode(code.spkiPin)
        } catch (error: IllegalArgumentException) {
            throw CompanionPairingException("The scanned OCBrain QR has an invalid PC identity pin.", error)
        }
        if (pinBytes.size != 32) {
            throw CompanionPairingException("The scanned OCBrain QR has an invalid PC identity pin.")
        }

        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}"
            .replace(Regex("[\\p{Cntrl}]"), " ")
            .trim()
            .take(64)
            .ifBlank { "Android Companion" }

        var lastError: Exception? = null
        for (endpoint in code.endpoints) {
            try {
                val client = pinnedClient(pinBytes)
                val claimBody = JSONObject()
                    .put("pairing_id", code.pairingId)
                    .put("pairing_secret", code.pairingSecret)
                    .put("device_name", deviceName)
                    .toString()
                    .toRequestBody(JSON_MEDIA_TYPE)

                val claimRequest = Request.Builder()
                    .url(endpoint.trimEnd('/') + "/v1/pairing/claim")
                    .post(claimBody)
                    .header("Accept", "application/json")
                    .build()

                val paired = client.newCall(claimRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw CompanionPairingException(
                            "OCBrain rejected the pairing code. It may have expired or already been used."
                        )
                    }
                    JSONObject(response.body?.string().orEmpty())
                }

                val deviceId = paired.getString("device_id")
                val credential = paired.getString("device_credential")
                val pcName = paired.optString("pc_name", "OCBrain PC")
                val permissions = paired.optJSONArray("permissions").toStringList()

                val connection = PairedPc(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    pcName = pcName,
                    endpoint = endpoint,
                    spkiSha256 = code.spkiPin,
                    permissions = permissions,
                    connected = true
                )
                // Persist the returned credential with an AES key that never
                // leaves Android Keystore before performing the follow-up check.
                SecureCredentialStore.save(context, connection, credential)

                val checkRequest = Request.Builder()
                    .url(endpoint.trimEnd('/') + "/v1/connection")
                    .get()
                    .header("Authorization", "Bearer $credential")
                    .header("Accept", "application/json")
                    .build()
                val check = client.newCall(checkRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw CompanionPairingException(
                            "The phone was paired, but the PC connection check failed. Reopen the app to retry."
                        )
                    }
                    JSONObject(response.body?.string().orEmpty())
                }
                if (check.optString("device_id") != deviceId ||
                    check.optString("status") != "connected"
                ) {
                    throw CompanionPairingException("OCBrain returned an unexpected device identity.")
                }

                return connection.copy(
                    pcName = check.optString("pc_name", pcName),
                    permissions = check.optJSONArray("permissions").toStringList()
                )
            } catch (error: CompanionPairingException) {
                throw error
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw CompanionPairingException(
            "Could not reach the OCBrain PC. Check that both devices are on the same local network and that the PC firewall allows OCBrain Companion.",
            lastError
        )
    }

    private fun parseAndValidateQr(raw: String): PairingCode {
        if (raw.length !in 50..12_000) {
            throw CompanionPairingException("The scanned code is not an OCBrain Companion pairing code.")
        }
        val json = try {
            JSONObject(raw)
        } catch (error: Exception) {
            throw CompanionPairingException("The scanned code is not a valid OCBrain pairing QR.", error)
        }
        if (json.optString("type") != "ocbrain-companion-pairing" ||
            json.optInt("version", -1) != 1
        ) {
            throw CompanionPairingException("The scanned code uses an unsupported pairing protocol.")
        }
        val pairingId = json.optString("pairing_id")
        val secret = json.optString("pairing_secret")
        val pin = json.optString("spki_sha256")
        if (pairingId.length != 36 || secret.length !in 40..64 || pin.isBlank()) {
            throw CompanionPairingException("The scanned pairing code is incomplete.")
        }

        val expiry = try {
            Instant.parse(json.getString("expires_at"))
        } catch (error: Exception) {
            throw CompanionPairingException("The scanned pairing code has an invalid expiry.", error)
        }
        if (!expiry.isAfter(Instant.now())) {
            throw CompanionPairingException("This OCBrain pairing QR has expired. Generate a new code on the PC.")
        }

        val endpointsJson = json.optJSONArray("endpoints")
            ?: throw CompanionPairingException("The pairing QR contains no PC endpoint.")
        val endpoints = mutableListOf<String>()
        for (index in 0 until endpointsJson.length()) {
            val candidate = endpointsJson.optString(index)
            validateEndpoint(candidate)?.let { endpoints.add(it) }
        }
        if (endpoints.isEmpty()) {
            throw CompanionPairingException("The pairing QR does not contain a valid private PC endpoint.")
        }
        return PairingCode(pairingId, secret, pin, endpoints)
    }

    private fun validateEndpoint(raw: String): String? {
        return try {
            val uri = Uri.parse(raw)
            val host = uri.host ?: return null
            if (uri.scheme != "https" || uri.userInfo != null ||
                uri.query != null || uri.fragment != null ||
                uri.port !in 1024..65535 || ((uri.path ?: "").isNotEmpty() && uri.path != "/")
            ) return null

            // The PC currently advertises IP-literal LAN addresses only. Reject
            // hostnames so the QR cannot redirect enrollment through DNS.
            val looksLikeIp = host.contains(':') || host.matches(Regex("[0-9.]+"))
            if (!looksLikeIp) return null
            val address = InetAddress.getByName(host)
            if (address.isLoopbackAddress || address.isLinkLocalAddress ||
                address.isAnyLocalAddress || address.isMulticastAddress ||
                !address.isSiteLocalAddress
            ) return null
            uri.toString().trimEnd('/')
        } catch (_: Exception) {
            null
        }
    }

    private fun pinnedClient(pin: ByteArray): OkHttpClient {
        val trustManager = PinnedPcTrustManager(pin)
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustManager), java.security.SecureRandom())
        }
        val tlsSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(
                okhttp3.TlsVersion.TLS_1_3,
                okhttp3.TlsVersion.TLS_1_2
            )
            .build()
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustManager)
            .connectionSpecs(listOf(tlsSpec))
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private data class PairingCode(
        val pairingId: String,
        val pairingSecret: String,
        val spkiPin: String,
        val endpoints: List<String>
    )

    private class PinnedPcTrustManager(
        private val expectedSpkiHash: ByteArray
    ) : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            throw CertificateException("Client certificates are not used by the Companion PC listener.")
        }

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            val certificate = chain?.firstOrNull()
                ?: throw CertificateException("OCBrain did not present a TLS certificate.")
            certificate.checkValidity()
            val actual = MessageDigest.getInstance("SHA-256").digest(certificate.publicKey.encoded)
            if (!MessageDigest.isEqual(expectedSpkiHash, actual)) {
                throw CertificateException("The OCBrain PC identity does not match the scanned QR.")
            }
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { index ->
                optString(index).takeIf { it.isNotBlank() }
            }
        }
    }
}
