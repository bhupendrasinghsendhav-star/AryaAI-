# AryaAI

A standalone, native-first Android AI assistant. This repository is separate from Krishakputra Hisab.

## Product direction: on-demand specialist models
AryaAI will use a small app shell and a model manager instead of bundling many large AI models into the APK. A task router selects the smallest suitable specialist model for the requested task (chat, reasoning, coding, image, or voice). Only the selected model is loaded into RAM; it is unloaded when no longer needed so the phone can reclaim memory.

Model weights may remain stored on the phone after download, but they are not all loaded into RAM. Models are downloaded only after the user sees the model size, licence, and storage requirement and approves. The app must not silently download large models.

## Current implementation
The repository contains an initial Kotlin/Jetpack Compose Android shell and model-loading architecture interfaces. **Real model inference and model downloads are not implemented yet.** A compatible Android runtime, verified model files, checksums, licences, and real-device tests are still required.

## Future GPU option
A self-hosted GPU endpoint may later be added behind the same task-routing interface. It stays disabled until endpoint, authentication, privacy, and budget are explicitly approved. No paid GPU resources are provisioned by default.

## Project boundary
This is a separate AryaAI project. Do not connect it to Krishakputra Hisab's repository, Vercel project, Supabase project, or Android package.
