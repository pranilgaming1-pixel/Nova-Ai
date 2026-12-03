import os
import sqlite3
import uuid
from contextlib import contextmanager
from typing import Optional

import httpx
from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

load_dotenv()

OLLAMA_BASE_URL = os.getenv("OLLAMA_BASE_URL", "http://127.0.0.1:11434").rstrip("/")
NOVA_MODEL = os.getenv("NOVA_MODEL", "qwen2.5:3b")
DB_PATH = os.getenv("NOVA_DB_PATH", "nova.sqlite3")

SYSTEM_PROMPT = """You are NOVA, a helpful, calm, capable personal AI assistant.
Be clear, accurate, and practical. Admit uncertainty rather than inventing facts.
Use the conversation context when relevant. Do not claim to have performed actions
that you have not actually performed."""

app = FastAPI(title="NOVA AI API", version="0.1.0")


@contextmanager
def database():
    connection = sqlite3.connect(DB_PATH)
    connection.row_factory = sqlite3.Row
    try:
        connection.execute(
            """CREATE TABLE IF NOT EXISTS messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                conversation_id TEXT NOT NULL,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP
            )"""
        )
        connection.commit()
        yield connection
    finally:
        connection.close()


class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=12000)
    conversation_id: Optional[str] = None


class ChatResponse(BaseModel):
    conversation_id: str
    response: str
    model: str


@app.get("/")
async def root():
    return {"name": "NOVA AI", "status": "ready", "docs": "/docs"}


@app.get("/health")
async def health():
    try:
        async with httpx.AsyncClient(timeout=3.0) as client:
            result = await client.get(f"{OLLAMA_BASE_URL}/api/tags")
            result.raise_for_status()
        return {"api": "ok", "ollama": "connected", "model": NOVA_MODEL}
    except (httpx.HTTPError, httpx.TimeoutException):
        return {
            "api": "ok",
            "ollama": "unavailable",
            "model": NOVA_MODEL,
            "hint": "Start Ollama and make sure the configured model is installed.",
        }


@app.post("/chat", response_model=ChatResponse)
async def chat(request: ChatRequest):
    conversation_id = request.conversation_id or str(uuid.uuid4())

    with database() as connection:
        rows = connection.execute(
            """SELECT role, content FROM messages
               WHERE conversation_id = ? ORDER BY id DESC LIMIT 20""",
            (conversation_id,),
        ).fetchall()

    messages = [{"role": "system", "content": SYSTEM_PROMPT}]
    messages.extend(
        {"role": row["role"], "content": row["content"]}
        for row in reversed(rows)
    )
    messages.append({"role": "user", "content": request.message})

    try:
        async with httpx.AsyncClient(timeout=120.0) as client:
            result = await client.post(
                f"{OLLAMA_BASE_URL}/api/chat",
                json={"model": NOVA_MODEL, "messages": messages, "stream": False},
            )
            result.raise_for_status()
            payload = result.json()
            answer = payload.get("message", {}).get("content", "").strip()
            if not answer:
                raise ValueError("The model returned an empty response.")
    except httpx.ConnectError as exc:
        raise HTTPException(
            status_code=503,
            detail="Cannot connect to Ollama. Start Ollama and install the configured model.",
        ) from exc
    except httpx.HTTPStatusError as exc:
        detail = "Ollama returned an error. Check that the configured model is installed."
        raise HTTPException(status_code=502, detail=detail) from exc
    except (httpx.TimeoutException, ValueError) as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    with database() as connection:
        connection.executemany(
            "INSERT INTO messages (conversation_id, role, content) VALUES (?, ?, ?)",
            [
                (conversation_id, "user", request.message),
                (conversation_id, "assistant", answer),
            ],
        )
        connection.commit()

    return ChatResponse(
        conversation_id=conversation_id,
        response=answer,
        model=NOVA_MODEL,
    )


@app.get("/history/{conversation_id}")
async def history(conversation_id: str):
    with database() as connection:
        rows = connection.execute(
            """SELECT role, content, created_at FROM messages
               WHERE conversation_id = ? ORDER BY id ASC""",
            (conversation_id,),
        ).fetchall()
    return {
        "conversation_id": conversation_id,
        "messages": [dict(row) for row in rows],
    }
