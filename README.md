# AryaAI

A standalone, native-first Android AI assistant. This repository is separate from Krishakputra Hisab.

## Current Android implementation
- Kotlin + Jetpack Compose native Android application.
- Google LiteRT-LM runtime integrated for local text generation.
- Model files stay outside the APK in app-private storage.
- Import a compatible `.litertlm` model from device storage; load only the selected model into RAM.
- Unload releases the runtime while keeping the model file on disk.
- Chat runs locally after the model is loaded; no cloud account or paid GPU is required.

## Starter model
The suggested first model is Qwen3 0.6B Dynamic INT4 from LiteRT Community. Its model card lists an approximate 329 MB file and Apache-2.0 licensing. The model must be downloaded separately and imported by the user. Model memory requirements vary by device and can be substantially larger than the file size.

## Build

GitHub Actions workflow: `.github/workflows/android-build.yml`. Pushes to `main` and manual dispatch build a debug APK artifact.

## Honest status
The app code now contains a real LiteRT-LM inference integration, model import, load/unload and local chat flow. It still needs a successful CI/Android build and testing on the target phone with the actual model file before it can be called device-verified. Dedicated image, audio/voice and coding-specialist models are not included yet; the task router is designed to add them one at a time.

## Project boundary
This is a separate AryaAI project. Do not connect it to Krishakputra Hisab's repository, Vercel project, Supabase project, or Android package.
