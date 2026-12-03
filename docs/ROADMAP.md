# NOVA AI roadmap

## Starter features added
- Ollama-backed chat API and SQLite conversation history
- Explicit user-approved memory notes (create/list/delete)
- Browser client with optional speech input/output where supported
- Native Android Compose chat client source
- Health and local model-list endpoints

## Next milestones
1. Automated tests and GitHub Actions build checks
2. Secure device pairing/authentication before phone-to-PC network access
3. Android speech recognition and text-to-speech permission flow
4. Document retrieval with citations and user-controlled indexing
5. Model selection and hardware-aware setup guidance
6. Evaluation datasets and optional LoRA adapter tuning on a capable PC/GPU
7. Verified Android APK build and real-device testing

## Constraints
- The model runs on the computer hosting Ollama; Android is currently a remote client.
- A phone can run smaller quantized models locally, but speed and memory use depend on hardware.
- The current API is for trusted local development only and has no login/authentication.
- NOVA has not been trained from scratch; its initial identity is provided by a system prompt and approved memory.
