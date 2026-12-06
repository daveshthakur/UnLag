package com.example.cloud

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
) {
    val auth = try {
        Firebase.auth
    } catch (_: Throwable) {
        null
    }
    val user = auth?.currentUser
    val providerArray = JSONArray().apply {
        user?.providerData?.forEach { info ->
            put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName)
                    put("email", info.email)
                    put("photoUrl", info.photoUrl?.toString())
                }
            )
        }
    }

    val errInfo = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid)
                put("email", user?.email)
                put("emailVerified", user?.isEmailVerified)
                put("isAnonymous", user?.isAnonymous)
                put("tenantId", user?.tenantId)
                put("providerInfo", providerArray)
            }
        )
        put("operationType", operationType.name.lowercase())
        put("path", path)
    }.toString()

    Log.e("FirestoreError", errInfo, error)
}
