package com.example.tasklauncher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class LauncherNotificationService : NotificationListenerService() {

    companion object {
        private val _currentTrack = MutableStateFlow<String?>(null)
        val currentTrack = _currentTrack.asStateFlow()

        private val _currentArtist = MutableStateFlow<String?>(null)
        val currentArtist = _currentArtist.asStateFlow()

        private val _currentPackage = MutableStateFlow<String?>(null)
        val currentPackage = _currentPackage.asStateFlow()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let { checkNotification(it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let {
            if (_currentPackage.value == sbn.packageName) {
                val hasOtherMediaNotifications = try {
                    activeNotifications?.any { active ->
                        active.id != sbn.id && (active.packageName == sbn.packageName || isMediaNotification(active))
                    } ?: false
                } catch (_: Exception) {
                    false
                }

                if (!hasOtherMediaNotifications) {
                    _currentPackage.value = null
                    _currentTrack.value = null
                    _currentArtist.value = null
                }
            }
        }
    }

    private fun checkNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras ?: return

        if (isMediaNotification(sbn)) {
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

            if (!title.isNullOrBlank()) {
                _currentPackage.value = sbn.packageName
                _currentTrack.value = title
                _currentArtist.value = text ?: ""
            }
        }
    }

    private fun isMediaNotification(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification
        val category = notification.category
        val hasMediaExtra = notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        return category == Notification.CATEGORY_TRANSPORT || hasMediaExtra
    }
}
