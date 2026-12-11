package com.nothing.glassdock.widgets.music

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService

/**
 * Optional NotificationListenerService allowing live Track Title, Artist, and Playback State updates
 * for the DotSuite Music Bar widget. Transport buttons still work without this permission.
 */
class DotMediaListenerService : NotificationListenerService() {

    private var currentController: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromController(currentController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            syncFromController(currentController)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        bindActiveSession()
    }

    override fun onDestroy() {
        currentController?.unregisterCallback(callback)
        currentController = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification?) {
        bindActiveSession()
    }

    override fun onNotificationRemoved(sbn: android.service.notification.StatusBarNotification?) {
        bindActiveSession()
    }

    private fun bindActiveSession() {
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val component = ComponentName(this, DotMediaListenerService::class.java)
        val sessions = runCatching { msm.getActiveSessions(component) }.getOrNull().orEmpty()
        val preferred = sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull()

        if (preferred?.sessionToken != currentController?.sessionToken) {
            currentController?.unregisterCallback(callback)
            currentController = preferred
            preferred?.registerCallback(callback)
        }
        syncFromController(preferred)
    }

    private fun syncFromController(controller: MediaController?) {
        val meta = controller?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val isPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
        val pkg = controller?.packageName.orEmpty()

        MusicPrefs.saveTrack(
            this,
            TrackSnapshot(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                packageName = pkg,
                updatedEpochMs = System.currentTimeMillis()
            )
        )
        MusicWidgetProvider.updateAllWidgets(this)
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val target = ComponentName(context, DotMediaListenerService::class.java).flattenToString()
            val shortTarget = ComponentName(context, DotMediaListenerService::class.java).flattenToShortString()
            return flat.contains(target) || flat.contains(shortTarget)
        }
    }
}
