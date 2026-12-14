from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from pathlib import Path

from app.controller.auto_service_controller import AutoServiceController
from app.view.auto_service_web_view import AutoServiceWebView


class FastAPIWebServer:
    def __init__(self, controller: AutoServiceController, view: AutoServiceWebView):
        self.controller = controller
        self.view = view
        self.app = FastAPI(title="Автосервіс")
        self._register_routes()
        static_dir = Path(__file__).resolve().parents[1] / "static"
        self.app.mount("/static", StaticFiles(directory=static_dir), name="static")
        self.app.mount("/", StaticFiles(directory=static_dir), name="static_root")

    def _response(self, result):
        status_code, payload = self.view.render(result)
        return JSONResponse(status_code=status_code, content=payload)

    def _register_routes(self) -> None:
        @self.app.get("/")
        async def index():
            from fastapi.responses import FileResponse
            static_dir = Path(__file__).resolve().parents[1] / "static"
            return FileResponse(static_dir / "index.html")

        @self.app.get("/api/autoservice")
        async def get_tasks():
            return self._response(self.controller.list_tasks())

        @self.app.post("/api/autoservice")
        async def post_task(request: Request):
            try:
                data = await request.json()
            except Exception:
                data = {}
            if not isinstance(data, dict):
                data = {}
            return self._response(self.controller.create_task(data))

        @self.app.put("/api/autoservice/{task_id}")
        async def put_task(task_id: str, request: Request):
            try:
                data = await request.json()
            except Exception:
                data = {}
            if not isinstance(data, dict):
                data = {}
            return self._response(self.controller.update_task(task_id, data))

        @self.app.delete("/api/autoservice/{task_id}")
        async def delete_task(task_id: str):
            return self._response(self.controller.delete_task(task_id))

    def run(self) -> None:
        import uvicorn
        uvicorn.run(self.app, host="127.0.0.1", port=8080)
