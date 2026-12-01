package dev.androidx.ci.devicerun

import com.google.auth.oauth2.AccessToken
import com.google.auth.oauth2.OAuth2Credentials
import com.google.common.truth.Truth.assertThat
import dev.androidx.ci.config.Config
import dev.androidx.ci.generated.ddp.Status
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4
import java.time.Instant
import java.util.Date

@RunWith(JUnit4::class)
internal class DeviceRunApiTest {
    private val mockWebServer = MockWebServer()
    private val fakeCreds = OAuth2Credentials.newBuilder()
        .setAccessToken(
            AccessToken(
                "no value",
                Date.from(Instant.now().plusSeconds(600))
            )
        ).build()
    private val api = DeviceRunApi.build(
        config = Config.DeviceRun(
            endPoint = mockWebServer.url("/").toString(),
            gcp = Config.Gcp(
                credentials = fakeCreds,
                projectId = "test-project",
            )
        )
    )

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun getSession_pendingSessionReportWithoutId(): Unit = runBlocking {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "name": "projects/test-project/locations/global/sessions/session-12345678",
                      "sessionConfig": {
                        "jobConfigs": [],
                        "outputDirectoryConfig": {
                            "gcsOutputDirectory": {
                            "path": "gs://test-bucket/output"
                          }
                        }
                      },
                      "sessionReport": {
                        "status": {
                          "statusType": "PENDING",
                          "progressMessages": ["Transferring input files"]
                        }
                      }
                    }
                    """.trimIndent()
                )
        )

        val session = api.getSession(
            projectId = "test-project",
            sessionId = "session-12345678"
        )

        assertThat(session.name)
            .isEqualTo("projects/test-project/locations/global/sessions/session-12345678")
        assertThat(session.sessionReport?.id).isNull()
        assertThat(session.sessionReport?.status?.statusType)
            .isEqualTo(Status.StatusType.PENDING)
        assertThat(session.sessionReport?.status?.progressMessages)
            .containsExactly("Transferring input files")
        assertThat(mockWebServer.requestCount).isEqualTo(1)
    }
}
