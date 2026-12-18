# AryaAI

A standalone, native-first Android AI assistant. This repository is separate from Krishakputra Hisab.

## Direction
- Native Android app built with Kotlin and Jetpack Compose.
- On-device inference is the primary goal; models are downloaded on demand after size and storage disclosure.
- Inference is isolated behind an interface so a self-hosted GPU endpoint can be added later.
- No paid GPU resources or cloud inference are enabled by default.

## Current implementation
The initial native Android chat shell is being established. **It does not yet run an LLM.** A tested Android inference runtime, compatible model, download flow, and real-device validation are required before it can be called a working on-device AI app.

## Open
Open this repository in Android Studio, sync Gradle, and run the app on an Android device or emulator.

## Project boundary
Do not connect this repository to Krishakputra Hisab's repository, Vercel project, Supabase project, or Android package.
