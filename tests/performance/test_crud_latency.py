import statistics
import time
from fastapi.testclient import TestClient

from app.main import create_app


def test_crud_median_latency(tmp_path):
    client = TestClient(create_app(tmp_path / "latency.db").app)
    timings = []
    for _ in range(100):
        start = time.perf_counter()
        response = client.post("/api/autoservice", json={"description": "Швидкий тест", "price": "1.00", "additional": False})
        task_id = response.json()["task"]["taskId"]
        client.put(f"/api/autoservice/{task_id}", json={"description": "Оновлено", "price": "1.00"})
        client.delete(f"/api/autoservice/{task_id}")
        timings.append((time.perf_counter() - start) * 1000)
    assert statistics.median(timings) < 200
