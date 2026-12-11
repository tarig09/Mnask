package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean {
        return url.startsWith("https://") &&
            !url.contains("your-project-ref") &&
            anonKey.isNotBlank() &&
            !anonKey.contains("your-supabase-anon-key")
    }
}
