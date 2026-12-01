package com.example.notification

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FcmHelper {

    private const val TAG = "FCM_Helper"

    private val _fcmToken = MutableStateFlow<String?>(null)
    val fcmToken: StateFlow<String?> = _fcmToken.asStateFlow()

    private val _subscriptionStatus = MutableStateFlow("በመገናኘት ላይ...")
    val subscriptionStatus: StateFlow<String> = _subscriptionStatus.asStateFlow()

    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    fun subscribeToTopics(context: Context, grade: String? = null, onComplete: ((Boolean) -> Unit)? = null) {
        try {
            if (!isFirebaseInitialized(context)) {
                _subscriptionStatus.value = "⚠️ Firebase አልተዘጋጀም (Local Mode)"
                onComplete?.invoke(false)
                return
            }

            // 1. Subscribe to all_students
            FirebaseMessaging.getInstance().subscribeToTopic("all_students")
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Subscribed to all_students topic successfully")
                        _subscriptionStatus.value = "✅ ወደ 'all_students' ማሳወቂያ ተገናኝቷል"
                        onComplete?.invoke(true)
                    } else {
                        Log.w(TAG, "Failed to subscribe to all_students: ${task.exception?.message}")
                        _subscriptionStatus.value = "❌ የTopic ምዝገባ አልተሳካም"
                        onComplete?.invoke(false)
                    }
                }

            // 2. Subscribe to specific grade if provided (e.g. grade_9)
            if (!grade.isNullOrBlank()) {
                val gradeTopic = "grade_$grade"
                FirebaseMessaging.getInstance().subscribeToTopic(gradeTopic)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Log.d(TAG, "Subscribed to $gradeTopic successfully")
                        }
                    }
            }

            // Fetch Token
            fetchDeviceToken()

        } catch (e: Exception) {
            Log.w(TAG, "FCM Subscription skipped: ${e.message}")
            _subscriptionStatus.value = "⚠️ የክላውድ ኖቲፊኬሽን ተዘግቷል"
            onComplete?.invoke(false)
        }
    }

    fun fetchDeviceToken(onTokenReceived: ((String) -> Unit)? = null) {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    _fcmToken.value = token
                    Log.d(TAG, "FCM Registration Token: $token")
                    onTokenReceived?.invoke(token)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM token unavailable: ${e.message}")
        }
    }
}
