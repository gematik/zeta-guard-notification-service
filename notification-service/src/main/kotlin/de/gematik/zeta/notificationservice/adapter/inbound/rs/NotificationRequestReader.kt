/*
 * #%L
 * ZETA Notification Service
 * %%
 * (C) EY Strategy & Transactions GmbH, 2026, licensed for gematik GmbH
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * ******
 *
 * For additional notes and disclaimer from gematik and in case of changes by gematik find details in the "Readme" file.
 * #L%
 */
package de.gematik.zeta.notificationservice.adapter.inbound.rs

import de.gematik.zeta.notificationservice.adapter.inbound.error.UnknownPropertiesException
import de.gematik.zeta.notificationservice.adapter.inbound.rs.generated.model.NotificationRequest
import io.quarkus.arc.properties.IfBuildProperty
import jakarta.ws.rs.ConstrainedTo
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.RuntimeType
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.MultivaluedMap
import jakarta.ws.rs.ext.MessageBodyReader
import jakarta.ws.rs.ext.Provider
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromStream
import java.io.InputStream
import java.lang.reflect.Type

/**
 * Reads a [NotificationRequest] while enforcing `additionalProperties: false` from the RS contract.
 *
 * The service-wide JSON configuration ignores unknown keys (`quarkus.kotlin-serialization.json.ignore-unknown-keys`),
 * which would silently drop, for example, an encryption instruction the Resource Server must not send (A_29968).
 * This reader is more specific than the generic kotlinx reader and so takes precedence for this one type only.
 * The check covers the top level alone: `payload` is declared `additionalProperties: true`, and the nested
 * schemas do not forbid extra keys.
 *
 * Server-only: otherwise the push gateway REST client registers it too and, in an FdV-only build where this
 * class is no bean, fails at startup for lack of a no-arg constructor.
 */
@IfBuildProperty(name = "notification.api.rs.enabled", stringValue = "true", enableIfMissing = true)
@Provider
@ConstrainedTo(RuntimeType.SERVER)
@Consumes(MediaType.APPLICATION_JSON)
class NotificationRequestReader(
    private val json: Json,
) : MessageBodyReader<NotificationRequest> {
    private val serializer = NotificationRequest.serializer()

    private val allowedKeys: Set<String> =
        (0 until serializer.descriptor.elementsCount).mapTo(linkedSetOf()) { serializer.descriptor.getElementName(it) }

    override fun isReadable(
        type: Class<*>,
        genericType: Type?,
        annotations: Array<out Annotation>?,
        mediaType: MediaType?,
    ): Boolean = type == NotificationRequest::class.java

    @OptIn(ExperimentalSerializationApi::class)
    override fun readFrom(
        type: Class<NotificationRequest>,
        genericType: Type?,
        annotations: Array<out Annotation>?,
        mediaType: MediaType?,
        httpHeaders: MultivaluedMap<String, String>?,
        entityStream: InputStream,
    ): NotificationRequest {
        val body =
            json.decodeFromStream<JsonElement>(entityStream) as? JsonObject
                ?: throw SerializationException("NotificationRequest must be a JSON object")
        // The offending key names are not echoed: they are client-controlled and errorDetail is logged.
        if (!allowedKeys.containsAll(body.keys)) {
            throw UnknownPropertiesException("NotificationRequest", allowedKeys)
        }
        return json.decodeFromJsonElement(serializer, body)
    }
}
