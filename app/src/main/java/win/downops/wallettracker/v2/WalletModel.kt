package win.downops.wallettracker.v2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.io.IOException

enum class SyncOutcome { SUCCESS, RETRYABLE, AUTHENTICATION_REQUIRED }

const val SESSION_EXPIRED_MESSAGE = "Your saved session expired. Sign in with your password. Wallet changes remain on this phone."

/**
 * Runs one sync attempt, forcing at most one refresh when a data transfer rejects the access token.
 * Retryable failures are reported unchanged so the model can retain its existing status behavior.
 */
internal suspend fun syncWithSessionRecovery(
    refreshRequired: Boolean,
    refresh: suspend () -> Unit,
    transfer: suspend () -> Unit,
    onRetryable: suspend (IOException) -> Unit = {}
): SyncOutcome {
    try {
        if (refreshRequired) {
            val refreshOutcome = refreshOrAuthRequired(refresh)
            if (refreshOutcome != null) return refreshOutcome
        }
        if (transferOrUnauthorized(transfer)) return SyncOutcome.SUCCESS
        val refreshOutcome = refreshOrAuthRequired(refresh)
        if (refreshOutcome != null) return refreshOutcome
        transfer()
        return SyncOutcome.SUCCESS
    } catch (error: ApiFailure) {
        if (error.status == 401) return SyncOutcome.AUTHENTICATION_REQUIRED
        onRetryable(error)
        return SyncOutcome.RETRYABLE
    } catch (error: IOException) {
        onRetryable(error)
        return SyncOutcome.RETRYABLE
    }
}

private suspend fun refreshOrAuthRequired(refresh: suspend () -> Unit): SyncOutcome? {
    try {
        refresh()
    } catch (error: ApiFailure) {
        if (error.status == 401) return SyncOutcome.AUTHENTICATION_REQUIRED
        throw error
    }
    return null
}

private suspend fun transferOrUnauthorized(transfer: suspend () -> Unit): Boolean {
    return try {
        transfer()
        true
    } catch (error: ApiFailure) {
        if (error.status != 401) throw error
        false
    }
}

class WalletModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("wallet-v2-auth", 0)
    private val api = FinanceApi()
    private val legacy = LegacyUpgrade(application)
    private val mutex = Mutex()
    private var access: String? = null
    private var refresh: String? = null
    private var expiry = 0L
    private var locked = true
    var account: String? = null; private set
    var store: FinanceStore? = null; private set
    val changes = MutableStateFlow(0)
    val status = MutableStateFlow("")
    /** Server-provided configuration so the UI never hardcodes server policy. */
    val currencies = MutableStateFlow(listOf("EUR", "USD", "GBP"))
    val savedAccount get() = prefs.getString("account", null)
    val savedName get() = prefs.getString("username", "") ?: ""
    val wrappedRefresh get() = prefs.getString("refresh", null)
    val unlocked get() = !locked && store != null

    init {
        viewModelScope.launch(Dispatchers.IO) { runCatching { legacy.scrubPlainSession() } }
        viewModelScope.launch {
            while (true) { delay(30000); sync() }
        }
    }

    suspend fun login(username: String, password: String, remember: Boolean) {
        val result = api.call("login", JSONObject().put("username", username).put("password", password))
        val id = result.getString("user_id")
        prefs.edit().putString("username", username).apply()
        mutex.withLock {
            // Password reauthentication replaces enrollment-invalidated wrapping keys.
            savedAccount?.let { DeviceVault(getApplication(), it).forgetLogin() }
            DeviceVault(getApplication(), id).forgetLogin()
            openAccount(id); acceptTokens(result, remember)
        }
        withContext(Dispatchers.IO) { legacy.retireCredentials() }
        sync()
    }

    suspend fun register(username: String, password: String) {
        api.call("register", JSONObject().put("username", username).put("password", password))
    }

    fun legacyCredentials(): LegacyUpgrade.Credentials? = legacy.credentials()

    suspend fun legacySnapshot(): LegacyUpgrade.Snapshot? = withContext(Dispatchers.IO) {
        if (unlocked) legacy.snapshot() else null
    }

    suspend fun migrateLegacy(snapshot: LegacyUpgrade.Snapshot) {
        mutex.withLock {
            check(unlocked)
            val destination = "${win.downops.wallettracker.BuildConfig.API_BASE_URL}:${account!!}"
            withContext(Dispatchers.IO) { legacy.migrate(snapshot, destination, store!!) }
        }
        changed()
    }

    private fun openAccount(id: String) {
        store?.close()
        account = id
        // Bind cached data to both the server environment and authenticated user ID.
        store = FinanceStore(getApplication(), "${win.downops.wallettracker.BuildConfig.API_BASE_URL}:$id")
        locked = false
        changes.value++
    }

    suspend fun unlock(id: String, rawRefresh: String): SyncOutcome {
        mutex.withLock { openAccount(id); refresh = rawRefresh; access = null }
        status.value = "Offline"
        return sync()
    }

    suspend fun localOnly() {
        mutex.withLock { openAccount("local"); refresh = null; access = null }
        status.value = "On this device"
    }

    private fun acceptTokens(result: JSONObject, remember: Boolean = wrappedRefresh != null) {
        access = result.getString("access_token")
        refresh = result.getString("refresh_token")
        expiry = System.currentTimeMillis() + result.getLong("expires_in") * 1000 - 30000
        if (remember) {
            val id = account!!
            val wrapped = DeviceVault(getApplication(), id).wrapRefresh(refresh!!)
            // Synchronous persistence before another refresh; an interrupted rotation must fail closed.
            check(prefs.edit().putString("account", id).putString("refresh", wrapped).commit())
        } else prefs.edit().remove("account").remove("refresh").apply()
    }

    fun changed() { changes.value++; viewModelScope.launch { sync() } }
    fun syncSoon(delayMillis: Long = 0) { viewModelScope.launch { delay(delayMillis); sync() } }
    fun retrySync() { viewModelScope.launch {
        mutex.withLock { if (unlocked) store?.retryItemizedBills() }
        sync()
    } }

    suspend fun sync(): SyncOutcome = mutex.withLock {
        val local = store ?: return@withLock SyncOutcome.RETRYABLE
        if (!unlocked) return@withLock SyncOutcome.RETRYABLE
        if (account == "local" || refresh == null) return@withLock SyncOutcome.SUCCESS
        syncAccount(local)
    }

    private suspend fun syncAccount(local: FinanceStore): SyncOutcome {
        status.value = "Syncing…"
        val outcome = syncWithSessionRecovery(
            refreshRequired = access == null || System.currentTimeMillis() >= expiry,
            refresh = { acceptTokens(api.call("refresh", JSONObject().put("refresh_token", refresh))) },
            transfer = { if (unlocked) transfer(local) },
            onRetryable = { error -> recordSyncFailure(local, error) }
        )
        when (outcome) {
            SyncOutcome.AUTHENTICATION_REQUIRED -> {
                status.value = SESSION_EXPIRED_MESSAGE
                // Forget only login capability. The encrypted account DB and its data key remain intact.
                forget()
            }
            SyncOutcome.SUCCESS -> updateSyncStatus(local)
            SyncOutcome.RETRYABLE -> Unit
        }
        return outcome
    }

    private suspend fun updateSyncStatus(local: FinanceStore) {
        if (!unlocked) return
        status.value = summarize(local)
        if (!unlocked) return
        changes.value++
    }

    private suspend fun recordSyncFailure(local: FinanceStore, error: IOException) {
        if (!unlocked) return
        if (error is ItemizedBillSyncUnavailable) withContext(Dispatchers.IO) { local.retainIncompatibleBill(error) }
        status.value = failureLabel(error)
        changes.value++
    }

    /** Push outbox operations, then pull pages, then refresh configuration. */
    private suspend fun transfer(local: FinanceStore) = withContext(Dispatchers.IO) {
        // Send first so our own acknowledged writes are not reported as conflicts.
        var operations = local.pending()
        while (operations.length() > 0 && unlocked) {
            val result = api.call("sync", JSONObject().put("operations", operations), access)
            local.acknowledge(operations, result.getJSONArray("results"))
            operations = local.pending()
        }
        if (!unlocked) return@withContext
        do {
            val page = api.call("sync?cursor=${local.cursor()}&limit=100", token=access)
            local.applyPage(page)
        } while (page.getBoolean("has_more") && unlocked)
        // Configuration is best-effort; failures keep the last known values.
        runCatching {
            val properties = api.call("properties", token = access)
            properties.optJSONArray("currencies")?.let { list ->
                val values = List(list.length()) { list.getString(it) }
                if (values.isNotEmpty()) currencies.value = values
            }
        }
    }

    private suspend fun summarize(local: FinanceStore): String = withContext(Dispatchers.IO) {
        val conflicts = local.rows(true).count { it.optBoolean("has_conflict") }
        when {
            local.blockedItemizedBills() > 0 -> "Itemized bills need a server update; saved on this phone"
            conflicts > 0 -> "Review ($conflicts)"
            local.pendingCount() > 0 -> "Pending"
            else -> "Synced"
        }
    }

    private fun failureLabel(error: IOException): String = when (error) {
        is ItemizedBillSyncUnavailable -> error.message.orEmpty()
        is ApiFailure -> if (error.status == 401) "Sign in again" else error.message ?: "Sync failed"
        else -> "Offline"
    }

    suspend fun logout() {
        mutex.withLock {
            try {
                if (refresh != null) {
                    if (access == null || System.currentTimeMillis() >= expiry) acceptTokens(api.call("refresh", JSONObject().put("refresh_token", refresh)))
                    api.call("logout", JSONObject(), access)
                }
            } finally { forget() }
        }
    }

    private fun forget() {
        try {
            savedAccount?.let { DeviceVault(getApplication(), it).forgetLogin() }
        } catch (_: Exception) {
            // Fail closed: an orphaned login alias is safer than retaining a usable session.
        }
        prefs.edit().remove("account").remove("refresh").apply()
        clearMemory()
    }

    fun lock() {
        locked = true
        changes.value++
        viewModelScope.launch { mutex.withLock { clearMemory() } }
    }

    private fun clearMemory() {
        locked = true
        access = null; refresh = null; expiry = 0
        store?.close(); store = null; account = null
        changes.value++
    }
}
