# NOVA AI

A personal AI assistant project for Android and desktop, built around an open-weight language model that you can run yourself.

## Current foundation

- **Backend:** Python + FastAPI
- **Model runtime:** Ollama (local model; no Gemini/OpenAI API key required)
- **Conversation storage:** SQLite
- **Clients:** Android and desktop are planned next

> NOVA is not a newly trained foundation model yet. It starts with an existing open-weight model and adds its own assistant behavior, conversation memory, retrieval, evaluations, and optional adapter fine-tuning over time.

## Run the backend

1. Install Python 3.10 or newer.
2. Install [Ollama](https://ollama.com/) and start it.
3. Download a model, for example: `ollama pull qwen2.5:3b`
4. In this repository folder:

```bash
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn backend.app:app --reload
```

The API is available at `http://127.0.0.1:8000`; interactive docs are at `/docs`.

## Configuration

Copy `.env.example` to `.env` and adjust values if needed. The default model is `qwen2.5:3b`. Model performance and speed depend on your computer's memory and hardware.

## API

- `GET /health` — backend and Ollama status
- `POST /chat` — send a message and receive NOVA's response
- `GET /history/{conversation_id}` — retrieve saved conversation messages

Example request:

```json
{"message":"Hello NOVA","conversation_id":"demo"}
```

## Roadmap

1. Reliable local-model backend and chat history
2. Android chat app
3. Desktop client
4. User-approved long-term memory and document search
5. Evaluation suite and optional LoRA/adapter customization
6. Voice input/output and additional assistant tools

## Safety and privacy

Keep API servers bound to localhost unless you deliberately configure authentication and secure remote access. Do not commit secrets, private tokens, or personal data.
