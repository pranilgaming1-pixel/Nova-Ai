# NOVA AI

A personal AI assistant project for Android and desktop, built around an open-weight language model you can run yourself.

## Included
- **Backend:** Python + FastAPI, Ollama local model runtime, SQLite conversation history
- **Memory API:** explicit user-approved notes can be added, listed, and deleted
- **Web/desktop client:** responsive browser UI in `clients/web`, with optional browser speech input/output
- **Android client:** native Kotlin + Jetpack Compose starter in `android`
- **API docs:** interactive docs at `/docs`

> NOVA is not a newly trained foundation model. It starts with an existing open-weight model and adds assistant behavior, user-approved memory, retrieval, evaluations, and optional adapter fine-tuning over time.

## Run backend on a computer
1. Install Python 3.10+.
2. Install [Ollama](https://ollama.com/) and start it.
3. Download a model, for example: `ollama pull qwen2.5:3b`.
4. In this repository folder:

```bash
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn backend.app:app --host 127.0.0.1 --port 8000
```

Open `http://127.0.0.1:8000/docs` for API documentation. The browser client source is `clients/web/index.html`; open it while the API is running.

## Android
Open the `android` folder in Android Studio and build the app. Its default endpoint `http://10.0.2.2:8000` is for the Android emulator. For a physical phone, set the backend URL to the computer's private LAN IP (for example `http://192.168.1.20:8000`) and run the backend on the computer's LAN interface. Only do this on a trusted network; this starter API does not yet have authentication.

## Configuration
Copy `.env.example` to `.env`. Default model: `qwen2.5:3b`. Model speed and suitability depend on computer RAM and hardware. Local Ollama calls do not need a cloud API key. See [Ollama's API documentation](https://docs.ollama.com/api).

## Memory and privacy
Only notes you explicitly add are stored as memories. Review with `GET /memory`; delete with `DELETE /memory/{id}`. Chat history can be deleted with `DELETE /history/{conversation_id}`. Keep the API bound to localhost unless you add authentication and secure remote access. Never commit secrets or private tokens.

## Roadmap
See [docs/ROADMAP.md](docs/ROADMAP.md). Remaining work includes secure pairing/authentication, Android voice permissions and TTS, document retrieval, automated tests, and verified device builds.
