package com.example.myapplication

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.DeviceInfo
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.player.pip.PipActionReceiver
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import javax.inject.Inject

class MainActivity : FragmentActivity() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerListener: Player.Listener? = null
    private var isInPipMode by mutableStateOf(false)
    private var isPlayerDestination = false
    private var replacePreviousWithQuickSeek = false
    private val supportsPip by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (this.applicationContext as VideoApplication).component.inject(this)
        isInPipMode = isInPictureInPictureMode
        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            DisposableEffect(navController) {
                val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
                    isPlayerDestination = destination.route == AnimeDestinations.PLAYER_SCREEN_ROUTE
                    if (!isPlayerDestination) replacePreviousWithQuickSeek = false
                    updatePipParams()
                }
                navController.addOnDestinationChangedListener(listener)
                onDispose { navController.removeOnDestinationChangedListener(listener) }
            }
            MyApplicationTheme {
                AnimeAppNavGraph(
                    navController = navController,
                    viewModelFactory = viewModelFactory,
                    isInPipMode = isInPipMode,
                    PipCallBack = {
                        enterPip()
                    },
                    onPipQuickSeekChanged = ::updatePipQuickSeek,
                    ConnectController = { onReady ->
                        connectController(onReady)
                    })
            }
        }
    }

    private fun connectController(onReady: (MediaController) -> Unit) {
        controller?.let {
            onReady(it)
            return
        }

        val token = SessionToken(this, ComponentName(this, com.example.myapplication.player.pip.PlayerService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            if (future.isCancelled || isDestroyed) return@addListener
            val ctrl = try {
                future.get()
            } catch (exception: Exception) {
                if (exception is InterruptedException) Thread.currentThread().interrupt()
                Log.w(TAG, "Could not connect to the playback session", exception)
                return@addListener
            }
            if (isDestroyed) {
                ctrl.release()
                return@addListener
            }
            controller = ctrl
            installControllerListener(ctrl)
            updatePipParams()
            onReady(ctrl)
        }, MoreExecutors.directExecutor())
    }

    private fun installControllerListener(mediaController: MediaController) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_DEVICE_INFO_CHANGED
                    )
                ) {
                    updatePipParams()
                }
            }
        }
        controllerListener = listener
        mediaController.addListener(listener)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        updatePipParams()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && canAutoEnterPip()) {
            enterPip()
        }
    }

    private fun enterPip(): Boolean {
        val mediaController = controller ?: return false
        if (!supportsPip || isInPictureInPictureMode || isFinishing || isDestroyed ||
            mediaController.currentMediaItem == null
        ) {
            return false
        }
        return enterPictureInPictureMode(createPipParams(mediaController.isPlaying))
    }

    private fun canAutoEnterPip(): Boolean {
        val mediaController = controller ?: return false
        return isPlayerDestination && mediaController.currentMediaItem != null &&
            mediaController.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_LOCAL
    }

    private fun updatePipParams() {
        if (supportsPip && !isFinishing && !isDestroyed &&
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || isInPipMode)
        ) {
            setPictureInPictureParams(createPipParams(controller?.isPlaying == true))
        }
    }

    private fun updatePipQuickSeek(replacePrevious: Boolean) {
        if (!isPlayerDestination || replacePreviousWithQuickSeek == replacePrevious) return
        replacePreviousWithQuickSeek = replacePrevious
        updatePipParams()
    }

    private fun createPipParams(isPlaying: Boolean): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(buildPipActions(isPlaying))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(canAutoEnterPip())
        }
        return builder.build()
    }

    private fun buildPipActions(isPlaying: Boolean): List<RemoteAction> {
        val title = if (isPlaying) "Pause" else "Play"
        val icon = if (isPlaying) {
            androidx.media3.session.R.drawable.media3_icon_pause
        } else {
            androidx.media3.session.R.drawable.media3_icon_play
        }
        val hasRoomForFourthAction = maxNumPictureInPictureActions >= 4
        return buildList {
            if (!hasRoomForFourthAction && replacePreviousWithQuickSeek) {
                add(pipQuickSeekAction())
            } else {
                add(
                    pipAction(
                        androidx.media3.session.R.drawable.media3_icon_previous,
                        "Previous episode",
                        ACTION_PIP_PREV,
                        REQUEST_CODE_PREV
                    )
                )
            }
            add(pipAction(icon, title, ACTION_PIP_PLAY_PAUSE, REQUEST_CODE_PLAY_PAUSE))
            add(
                pipAction(
                    androidx.media3.session.R.drawable.media3_icon_next,
                    "Next episode",
                    ACTION_PIP_NEXT,
                    REQUEST_CODE_NEXT
                )
            )
            if (hasRoomForFourthAction) add(pipQuickSeekAction())
        }
    }

    private fun pipQuickSeekAction() = pipAction(
        R.drawable.player_fast_forward_24,
        getString(R.string.seek_forward_90_seconds),
        ACTION_PIP_SEEK_FORWARD,
        REQUEST_CODE_SEEK_FORWARD
    )

    private fun pipAction(iconRes: Int, title: String, action: String, requestCode: Int): RemoteAction {
        val intent = Intent(this, PipActionReceiver::class.java).setAction(action)
        val pi = PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteAction(Icon.createWithResource(this, iconRes), title, title, pi)
    }

    override fun onDestroy() {
        controllerFuture?.cancel(true)
        controller?.let { mediaController ->
            controllerListener?.let(mediaController::removeListener)
            mediaController.release()
        }
        controllerListener = null
        controller = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PIP_PLAY_PAUSE = "pip.PLAY_PAUSE"
        const val ACTION_PIP_NEXT = "pip.NEXT"
        const val ACTION_PIP_PREV = "pip.PREV"
        const val ACTION_PIP_SEEK_FORWARD = "pip.SEEK_FORWARD"
        private const val REQUEST_CODE_PLAY_PAUSE = 1
        private const val REQUEST_CODE_PREV = 2
        private const val REQUEST_CODE_NEXT = 3
        private const val REQUEST_CODE_SEEK_FORWARD = 4
        private const val TAG = "MainActivity"
    }
}
