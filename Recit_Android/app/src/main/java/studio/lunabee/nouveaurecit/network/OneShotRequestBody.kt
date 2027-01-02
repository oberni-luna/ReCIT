package studio.lunabee.nouveaurecit.network

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink

/** [content], written to the wire once at most: OkHttp then never sends the request a second time by itself. */
class OneShotRequestBody(private val content: RequestBody) : RequestBody() {
    override fun contentType(): MediaType? = content.contentType()

    override fun contentLength(): Long = content.contentLength()

    override fun writeTo(sink: BufferedSink) = content.writeTo(sink)

    override fun isOneShot(): Boolean = true
}
