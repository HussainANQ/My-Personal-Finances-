package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point enabling Dagger Hilt dependency injection across the entire app.
 *
 * 1. Input Data: Android Application lifecycle initialization.
 * 2. Processing & Transformation: Generates Hilt SingletonComponent and binds Room/DataStore modules.
 * 3. Output & Flow Destination: Supplies injected repositories to `@AndroidEntryPoint` [MainActivity]
 *    and `@HiltViewModel` presentation classes.
 * 4. End-to-End Data Flow: OS Launch -> FinanceApplication -> Hilt SingletonComponent -> MainActivity.
 */
@HiltAndroidApp
class FinanceApplication : Application()
