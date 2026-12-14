from fastapi.testclient import TestClient

from app.main import create_app


def test_get_create_put_delete(tmp_path):
    server = create_app(tmp_path / "http.db")
    client = TestClient(server.app)

    response = client.get("/api/autoservice")
    assert response.status_code == 200
    assert response.json()["tasks"] == []

    response = client.post("/api/autoservice", json={"description": "Діагностика", "price": "125.125", "additional": False})
    assert response.status_code == 201
    task = response.json()["task"]
    assert task["price"] == "125.13"
    task_id = task["taskId"]

    response = client.put(f"/api/autoservice/{task_id}", json={"description": "Новий опис", "price": "150.00"})
    assert response.status_code == 200

    response = client.delete(f"/api/autoservice/{task_id}")
    assert response.status_code == 200


def test_http_errors(tmp_path):
    client = TestClient(create_app(tmp_path / "errors.db").app)
    assert client.post("/api/autoservice", json={"description": "", "price": "10", "additional": False}).status_code == 400
    assert client.put("/api/autoservice/UNKNOWN", json={"description": "Опис", "price": "10"}).json()["message"] == "Ремонтну роботу не знайдено"
    assert client.put("/api/autoservice/UNKNOWN", json={"description": "Опис", "price": "10"}).status_code == 404
