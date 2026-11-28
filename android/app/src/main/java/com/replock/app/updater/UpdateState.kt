package com.replock.app.updater

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpdateAvailable(val updateInfo: AppUpdateInfo) : UpdateState
    data class Downloading(val progress: Int) : UpdateState
    data class ReadyToInstall(val apkUri: android.net.Uri) : UpdateState
    data class Error(val message: String) : UpdateState
}
