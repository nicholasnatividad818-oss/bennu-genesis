package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?,
) {
    val auth = try {
        Firebase.auth
    } catch (_: Exception) {
        null
    }
    val user = auth?.currentUser
    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.value)
        put("path", path?.replace(Regex("users/[^/]+"), "users/{uid}") ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                // No user ID or email here: this goes to the device log.
                put("signedIn", user != null)
            },
        )
    }
    Log.e("FirestoreError", payload.toString(), error)
}
