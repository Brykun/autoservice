import ast
from pathlib import Path


def test_model_packages_do_not_import_fastapi_or_sqlite():
    for path in Path("app/model").glob("*.py"):
        tree = ast.parse(path.read_text())
        imports = {
            alias.name
            for node in ast.walk(tree)
            if isinstance(node, ast.Import)
            for alias in node.names
        }
        imports |= {
            node.module
            for node in ast.walk(tree)
            if isinstance(node, ast.ImportFrom) and node.module
        }
        assert "fastapi" not in imports
        assert "sqlite3" not in imports


def test_test_layout_exists():
    for directory in ("tests/unit", "tests/model", "tests/repository", "tests/contract", "tests/performance"):
        assert Path(directory).is_dir()
