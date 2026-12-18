# AryaAI architecture

- Native Android UI: Kotlin + Jetpack Compose.
- Keep inference behind a ChatEngine interface.
- Evaluate llama.cpp Android NDK and compatible quantized GGUF models; validate licence, ABI, tokenizer, RAM, storage and latency before selection.
- Model manager must disclose download size, check free storage, support cancellation/resume, verify checksums and allow model deletion.
- Optional GPU-cloud adapter remains disabled until endpoint, authentication, privacy and budget are explicitly approved.

This initial commit is a native UI shell only. It does not yet run a language model or download model weights.
