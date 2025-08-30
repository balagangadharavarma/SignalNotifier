package com.example.signalnotifier

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var telephonyManager: TelephonyManager
    private val CHANNEL_ID = "SignalNotifier"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // This requires res/layout/activity_main.xml to exist
        setContentView(R.layout.activity_main)

        createNotificationChannel()

        // Ask for permission (needed for signal strength on many devices)
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_PHONE_STATE),
            1
        )

        // Listen for signal strength changes
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        telephonyManager.listen(object : PhoneStateListener() {
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                super.onSignalStrengthsChanged(signalStrength)
                signalStrength?.let {
                    val level = it.level // 0..4 (0 = no signal)
                    when {
                        level == 0 -> showNotification("No Mobile Signal")
                        level <= 2 -> showNotification("Weak Mobile Signal")
                    }
                }
            }
        }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)

        // Register receiver for connectivity changes
        registerReceiver(
            networkReceiver,
            IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        // Best practice: unregister receiver when activity is destroyed
        try { unregisterReceiver(networkReceiver) } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Signal Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when signal or network changes"
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private val networkReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val cm = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(network)

            when {
                caps == null -> showNotification("No Internet Connection")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    showNotification("Connected to Wi-Fi")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    showNotification("Using Mobile Data")
            }
        }
    }

    private fun showNotification(message: String) {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Network Alert")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        NotificationManagerCompat.from(this)
            .notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
