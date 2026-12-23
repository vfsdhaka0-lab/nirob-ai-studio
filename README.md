# NIROB AI STUDIO

Personal, Android-first AI filmmaking studio. The long-term goal is to run AI models locally on the phone or on a privately owned device over a local network, without external AI inference APIs.

## Build 0.1 — Device Foundation

This initial Android project includes:

- Kotlin and Jetpack Compose foundation.
- Dark cinematic studio theme.
- Local device profile reader (processor identifier, Android version, ABI, memory and storage).
- Device compatibility screen.
- Manual GitHub Actions debug APK workflow.

This build does **not** yet include an AI model, image generation, video generation, or a local-network server.

## Hardware target

Initial test device: vivo V2303, Snapdragon 695, 8 GB RAM, ARM64.

Large generative video models are not expected to run efficiently on this device. Model compatibility must be benchmarked before downloading large model weights.

## Build

The GitHub Actions workflow is manual:

1. Open **Actions**.
2. Select **NIROB AI STUDIO Android Build**.
3. Select **Run workflow**.
4. Download the artifact named `app-release`.

The artifact contains a debug APK.

## Technology

- Kotlin
- Jetpack Compose
- Android Gradle Plugin
- GitHub Actions

No external AI API keys are used in this foundation build.
