package studio.sniffa.hideandseek.client.cinema.video

import java.util.zip.ZipFile

class VideoClip(
    val sha: String,
    val zip: ZipFile,
    val fps: Int,
    val frames: Int,
    val width: Int,
    val height: Int,
    val lengthMillis: Int,
    val audio: ByteArray?,
)
