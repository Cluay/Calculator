package com.example.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

object FirebaseAnalyticsHelper {

    fun logScreenView(
        context: Context,
        screenName: String,
        screenClass: String = screenName
    ) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
        }

        FirebaseAnalytics.getInstance(context).logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            bundle
        )
    }

    fun logTabSelected(
        context: Context,
        tabName: String
    ) {
        val bundle = Bundle().apply {
            putString("tab_name", tabName)
        }

        FirebaseAnalytics.getInstance(context).logEvent(
            "tab_selected",
            bundle
        )
    }

    fun logCustomEvent(
        context: Context,
        eventName: String,
        paramName: String? = null,
        paramValue: String? = null
    ) {
        val bundle = Bundle().apply {
            if (paramName != null && paramValue != null) {
                putString(paramName, paramValue)
            }
        }

        FirebaseAnalytics.getInstance(context).logEvent(eventName, bundle)
    }

}
