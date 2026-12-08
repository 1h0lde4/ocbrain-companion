package ai.ocbrain.companion.connection

data class PairedPc(
    val deviceId: String,
    val deviceName: String,
    val pcName: String,
    val endpoint: String,
    val spkiSha256: String,
    val permissions: List<String>,
    val connected: Boolean
)
