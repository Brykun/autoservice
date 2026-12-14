from typing import Protocol


class WebServer(Protocol):
    def app(self):
        ...

    def run(self) -> None:
        ...
