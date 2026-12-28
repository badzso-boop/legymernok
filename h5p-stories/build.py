"""Történet-csomagok (.h5p) készítése. Futtatás: python h5p-stories/build.py a-szag-nyomaban

A képek forrása az svg/ mappa; `--images` esetén újrarajzolja a PNG-ket (telepített Chrome kell hozzá).
A csomag library-k nélkül készül, mint a saját exportunk: a cél rendszerben telepítve kell lenniük
(LégyMérnökben a történet natív típus, ott nem kell semmit telepíteni).
"""
import argparse
import pathlib
import shutil
import subprocess
import tempfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent
# A /media végpont nem nézi, hol tart a kadét, ezért a fájlnevek ne legyenek kitalálhatók.
IMAGE_NAMES = {
    "kabin": "kabin-b7e41f0c.png",
    "orr": "orr-3da95c72.png",
    "mintak": "mintak-e08f6b1d.png",
    "labor": "labor-94c2a7e3.png",
}


def render_images(story: pathlib.Path) -> None:
    chrome = shutil.which("chrome") or r"C:\Program Files\Google\Chrome\Application\chrome.exe"
    for svg in sorted((story / "svg").glob("*.svg")):
        target = story / "content" / "images" / IMAGE_NAMES[svg.stem]
        with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as profile:
            subprocess.run(
                [chrome, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={profile}",
                 "--window-size=1200,675", f"--screenshot={target}", svg.as_uri()],
                check=True, capture_output=True, timeout=60)
        print("kép:", target.name, target.stat().st_size)


def pack(story: pathlib.Path) -> pathlib.Path:
    out = ROOT / "dist" / f"{story.name}.h5p"
    out.parent.mkdir(exist_ok=True)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as archive:
        archive.write(story / "h5p.json", "h5p.json")
        for file in sorted((story / "content").rglob("*")):
            if file.is_file():
                archive.write(file, file.relative_to(story).as_posix())
    return out


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("story")
    parser.add_argument("--images", action="store_true")
    args = parser.parse_args()
    story_dir = ROOT / args.story
    if args.images:
        render_images(story_dir)
    print("csomag:", pack(story_dir))
