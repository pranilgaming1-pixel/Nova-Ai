import sys
from pathlib import Path

# Ensure the repository root is importable when pytest is launched via its console script.
ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from fastapi.testclient import TestClient
import backend.app as nova


def test_root():
    client = TestClient(nova.app)
    response = client.get("/")
    assert response.status_code == 200
    assert response.json()["name"] == "NOVA AI"


def test_memory_create_list_delete(tmp_path, monkeypatch):
    monkeypatch.setattr(nova, "DB_PATH", str(tmp_path / "test.sqlite3"))
    client = TestClient(nova.app)

    created = client.post("/memory", json={"content": "Prefers concise answers"})
    assert created.status_code == 200
    memory_id = created.json()["id"]

    listed = client.get("/memory")
    assert listed.status_code == 200
    assert listed.json()["memories"][0]["content"] == "Prefers concise answers"

    deleted = client.delete(f"/memory/{memory_id}")
    assert deleted.status_code == 200
    assert client.get("/memory").json()["memories"] == []
