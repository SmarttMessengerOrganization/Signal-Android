package com.smarttmessenger.communicationwindow.ui.chatlist

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rxjava3.subscribeAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smarttmessenger.communicationwindow.model.CommunicationWindow
import com.smarttmessenger.communicationwindow.model.WindowClosedState
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import kotlinx.coroutines.delay
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.dependencies.AppDependencies
import java.time.Duration
import java.time.ZonedDateTime

/**
 * The purple cloud in the chat list's top bar, shown while the user's own communication window is
 * closed (frames 11 and 12 of the design). It isn't a button: tapping it does nothing.
 *
 * It re-checks when the windows change on the device, at the next start or end of a closed period
 * (one delay, not a polling loop), when the screen comes back to the foreground, and when the clock or
 * timezone changes. The iOS counterpart is `SmarttWindowClosedCloud.swift`.
 */
@Composable
fun SmarttWindowClosedCloud() {
  if (LocalInspectionMode.current) return

  val windows by remember {
    AppDependencies.smarttCommunicationWindowRepository.getWindows().observeOn(AndroidSchedulers.mainThread())
  }.subscribeAsState(initial = emptyList<CommunicationWindow>())

  var recheck by remember { mutableIntStateOf(0) }
  var closed by remember { mutableStateOf(false) }

  // A delay doesn't run while the phone sleeps, so check again whenever the screen comes back.
  LifecycleResumeEffect(Unit) {
    recheck++
    onPauseOrDispose { }
  }

  val context = LocalContext.current
  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context, intent: Intent) {
        recheck++
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_TIME_CHANGED)
      addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    onDispose { context.unregisterReceiver(receiver) }
  }

  LaunchedEffect(windows, recheck) {
    while (true) {
      val now = ZonedDateTime.now()
      closed = WindowClosedState.isClosed(windows, now)
      val next = WindowClosedState.nextChange(windows, now) ?: break
      delay(Duration.between(now, next).toMillis().coerceAtLeast(0))
    }
  }

  if (closed) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.size(48.dp)
    ) {
      Icon(
        painter = painterResource(R.drawable.smartt_messagestatus_held_24),
        contentDescription = stringResource(R.string.CommunicationWindow__closed_cloud),
        tint = colorResource(R.color.smartt_window_closed_cloud)
      )
    }
  }
}
