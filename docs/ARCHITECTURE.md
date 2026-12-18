# AryaAI architecture

## Small app, specialist models on demand
- Native Android UI: Kotlin + Jetpack Compose.
- Task router: classify the user's requested capability (chat, reasoning, coding, image, voice) and select one suitable model profile.
- Model manager: inspect installed models, check free storage, ask for explicit consent before downloading, verify checksums, keep model files in app-private storage, and load only the selected model.
- Runtime boundary: inference is behind interfaces so the runtime can be changed without rewriting the UI.
- Memory policy: keep at most one large local model loaded at a time initially; release the runtime and its native resources when switching tasks or when the model is no longer needed. Do not delete the user's downloaded model file just because it was unloaded from RAM.
- Model catalogue: store metadata (size, licence, supported task, minimum RAM, checksum, runtime compatibility). Never invent a model URL or mark an unverified model as ready.

## Storage versus RAM
Downloaded model weights can stay on disk for future use. Only the active model should occupy inference RAM. When the user switches from coding to chat, unload the coding runtime before loading the chat model. If the device cannot safely run the model, explain why and offer a smaller compatible option.

## Safety and consent
- Show download size, required free storage, licence, and network use before download.
- Require an explicit user action to download; support cancel, retry, and delete.
- Verify the downloaded file against a trusted checksum before loading.
- Do not silently switch to paid cloud inference.
- Optional GPU-cloud adapter remains disabled until endpoint, authentication, privacy and budget are explicitly approved.

## Current status
The repository contains architecture contracts and an initial Android UI shell. It does not yet ship a working local inference runtime, verified model catalogue, model download implementation, or actual specialist model weights. Those require runtime selection and Android device testing.
