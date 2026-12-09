package com.pirachest.android.core.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pirachest.android.core.preferences.AppPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** What the startup update banner is showing. */
sealed interface UpdateUi {
    data object Hidden : UpdateUi
    data class Available(val info: UpdateInfo) : UpdateUi
    data class NeedsPermission(val info: UpdateInfo) : UpdateUi
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateUi
    data class ReadyToInstall(val info: UpdateInfo, val apk: File) : UpdateUi
    data class Failed(val info: UpdateInfo, val message: String) : UpdateUi
}

/**
 * Checks GitHub for a newer release once each time the app starts and drives the banner.
 * Check failures (offline, rate-limited, no release yet) are silent: the banner just never appears.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<UpdateUi>(UpdateUi.Hidden)
    val state: StateFlow<UpdateUi> = _state.asStateFlow()

    private var checked = false
    private var downloadJob: Job? = null
    private val app get() = getApplication<Application>()

    fun checkOnLaunch() {
        if (checked) return
        checked = true
        viewModelScope.launch {
            try {
                val result = AppUpdater.check()
                if (result is UpdateCheck.Available && !AppPreferences.isUpdateSnoozed(app, result.info.versionName)) {
                    _state.value = UpdateUi.Available(result.info)
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                // Silent on purpose; Settings has a manual check that reports errors.
            }
        }
    }

    /** "Later": hide the banner now and don't show this version again for a day. */
    fun later() {
        val info = currentInfo() ?: return
        downloadJob?.cancel()
        AppPreferences.snoozeUpdate(app, info.versionName)
        _state.value = UpdateUi.Hidden
    }

    fun updateNow() {
        val info = currentInfo() ?: return
        val cur = _state.value
        if (cur is UpdateUi.ReadyToInstall) { AppUpdater.install(app, cur.apk); return }
        if (!AppUpdater.canInstall(app)) {
            _state.value = UpdateUi.NeedsPermission(info)
            AppUpdater.openInstallPermissionSettings(app)
            return
        }
        startDownload(info)
    }

    /** Called when the app returns to the foreground, e.g. after the "install unknown apps" screen. */
    fun onResume() {
        val cur = _state.value
        if (cur is UpdateUi.NeedsPermission && AppUpdater.canInstall(app)) startDownload(cur.info)
    }

    private fun startDownload(info: UpdateInfo) {
        downloadJob?.cancel()
        _state.value = UpdateUi.Downloading(info, 0f)
        downloadJob = viewModelScope.launch {
            try {
                var last = 0f
                val apk = AppUpdater.download(app, info) { p ->
                    if (p - last >= 0.01f || p >= 1f) { last = p; _state.value = UpdateUi.Downloading(info, p) }
                }
                _state.value = UpdateUi.ReadyToInstall(info, apk)
                AppUpdater.install(app, apk)
            } catch (c: CancellationException) {
                throw c
            } catch (e: Throwable) {
                _state.value = UpdateUi.Failed(info, e.message ?: "Download failed")
            }
        }
    }

    private fun currentInfo(): UpdateInfo? = when (val s = _state.value) {
        is UpdateUi.Available -> s.info
        is UpdateUi.NeedsPermission -> s.info
        is UpdateUi.Downloading -> s.info
        is UpdateUi.ReadyToInstall -> s.info
        is UpdateUi.Failed -> s.info
        UpdateUi.Hidden -> null
    }
}
