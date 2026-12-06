// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Reads google-services.json so the app can talk to Firebase.
    id("com.google.gms.google-services") version "4.4.2" apply false
}