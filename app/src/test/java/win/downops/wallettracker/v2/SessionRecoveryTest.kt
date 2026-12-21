package win.downops.wallettracker.v2

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.IOException

class SessionRecoveryTest {
    private fun unauthorized() = ApiFailure(401, "Unauthorized")

    @Test fun initialRefreshUnauthorizedRequiresAuthenticationWithoutTransfer() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val outcome = syncWithSessionRecovery(
            refreshRequired = true,
            refresh = { refreshes++; throw unauthorized() },
            transfer = { transfers++ }
        )
        assertEquals(SyncOutcome.AUTHENTICATION_REQUIRED, outcome)
        assertEquals(1, refreshes)
        assertEquals(0, transfers)
    }

    @Test fun firstTransferUnauthorizedRefreshesAndRetriesOnce() = runBlocking {
        var refreshes = 0
        var transfers = 0
        var accessToken = "stale-token"
        val tokensPresented = mutableListOf<String>()
        val outcome = syncWithSessionRecovery(
            refreshRequired = false,
            refresh = {
                refreshes++
                accessToken = "rotated-token"
            },
            transfer = {
                transfers++
                tokensPresented += accessToken
                if (transfers == 1) throw unauthorized()
            }
        )
        assertEquals(SyncOutcome.SUCCESS, outcome)
        assertEquals(1, refreshes)
        assertEquals(2, transfers)
        assertEquals(listOf("stale-token", "rotated-token"), tokensPresented)
    }

    @Test fun refreshUnauthorizedDuringRecoveryIsTerminalWithoutRetryingTransfer() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val outcome = syncWithSessionRecovery(
            refreshRequired = false,
            refresh = { refreshes++; throw unauthorized() },
            transfer = { transfers++; throw unauthorized() }
        )
        assertEquals(SyncOutcome.AUTHENTICATION_REQUIRED, outcome)
        assertEquals(1, refreshes)
        assertEquals(1, transfers)
    }

    @Test fun retriedTransferUnauthorizedIsTerminalWithoutAnotherRefresh() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val outcome = syncWithSessionRecovery(
            refreshRequired = false,
            refresh = { refreshes++ },
            transfer = { transfers++; throw unauthorized() }
        )
        assertEquals(SyncOutcome.AUTHENTICATION_REQUIRED, outcome)
        assertEquals(1, refreshes)
        assertEquals(2, transfers)
    }

    @Test fun networkFailureDuringForcedRefreshIsRetryableWithoutTransferRetry() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val timeout = IOException("timeout")
        var reported: IOException? = null
        val outcome = syncWithSessionRecovery(
            refreshRequired = false,
            refresh = { refreshes++; throw timeout },
            transfer = { transfers++; throw unauthorized() },
            onRetryable = { reported = it }
        )
        assertEquals(SyncOutcome.RETRYABLE, outcome)
        assertEquals(1, refreshes)
        assertEquals(1, transfers)
        assertSame(timeout, reported)
    }

    @Test fun nonUnauthorizedTransferFailureDoesNotRefreshOrRetry() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val unavailable = ApiFailure(503, "Unavailable")
        var reported: IOException? = null
        val outcome = syncWithSessionRecovery(
            refreshRequired = false,
            refresh = { refreshes++ },
            transfer = { transfers++; throw unavailable },
            onRetryable = { reported = it }
        )
        assertEquals(SyncOutcome.RETRYABLE, outcome)
        assertEquals(0, refreshes)
        assertEquals(1, transfers)
        assertSame(unavailable, reported)
    }

    @Test fun initialNetworkFailureIsRetryableWithoutTransfer() = runBlocking {
        var refreshes = 0
        var transfers = 0
        val outcome = syncWithSessionRecovery(
            refreshRequired = true,
            refresh = { refreshes++; throw IOException("offline") },
            transfer = { transfers++ }
        )
        assertEquals(SyncOutcome.RETRYABLE, outcome)
        assertEquals(1, refreshes)
        assertEquals(0, transfers)
    }
}
