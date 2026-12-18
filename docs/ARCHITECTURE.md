# AryaAI architecture

## On-demand specialist model design
- Native Android UI: Kotlin + Jetpack Compose.
- Task router: choose one model profile for the requested capability. Do not load every model at startup.
- Model manager: import compatible model files into app-private storage, check free storage, calculate a SHA-256 fingerprint, select a model and delete it on user request.
- Runtime: Google LiteRT-LM Kotlin API. Engine initialization happens off the UI thread.
- Lifecycle: one Engine/Conversation owner on a single-thread executor. Unload closes Conversation and Engine, freeing runtime resources; model files remain on disk.
- Cloud adapter: future optional self-hosted GPU endpoint, disabled until endpoint, authentication, privacy and budget are explicitly approved.

## Starter text model
- Model: Qwen3 0.6B Dynamic INT4 from LiteRT Community.
- Model card: https://huggingface.co/litert-community/Qwen3-0.6B
- Approximate file size: 329 MB.
- Licence: Apache-2.0.
- Text-only starter profile; initially used for chat and general reasoning/coding prompts, not marketed as a specialist coding model.
- The model is not bundled in the APK. User downloads it from the model card and imports the `.litertlm` file.

## Storage versus RAM
Downloaded/imported weights can stay on disk. Only the selected model is loaded into inference RAM. Switching models requires unloading the active runtime first. File size is not the same as runtime RAM; actual memory use depends on device, backend and context length.

## Current limitations
- Model import is local-file based; in-app resumable download and trusted remote checksum verification are not implemented yet.
- The starter runtime currently uses CPU for broad compatibility. GPU backend should be enabled only after device-specific validation.
- Image generation, voice input/output and dedicated coding/reasoning models are future model profiles, not completed features.
- CI and real-device testing are required before release.
