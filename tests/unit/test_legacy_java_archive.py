from pathlib import Path


def test_java_archive_files_exist():
    assert Path("legacy-java/src").is_dir()
    assert Path("legacy-java/pom.xml").is_file()
