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
package de.gematik.zeta.notificationservice

import de.gematik.zeta.notificationservice.integration.quarkusResources.WithDatabase
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured
import org.junit.jupiter.api.Test

/**
 * Boots the application and nothing else. CI runs it once per single-API build variant (RS-only, FdV-only),
 * which the other tests never start because they need both APIs.
 */
@QuarkusTest
@WithDatabase
class ApplicationStartTest {
    @Test
    fun applicationStarts() {
        RestAssured
            .given()
            .`when`()
            .get("/q/health/live")
            .then()
            .statusCode(200)
    }
}
