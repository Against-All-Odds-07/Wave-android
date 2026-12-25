"""Check the single Wave release APK before uploading it to GitHub."""

import hashlib
import sys
from pathlib import Path
from zipfile import ZipFile

# ELF class and machine must match the installation directory.
ARM = {"armeabi-v7a": (1, 40), "arm64-v8a": (2, 183)}
REQUIRED = {
    "libquickjsjni.so", "libmseffmpegjni.so", "libffmpeg.so",
    "libavcodec.so", "libavdevice.so", "libavfilter.so", "libavformat.so",
    "libavutil.so", "libswresample.so", "libswscale.so",
}


def verify(directory):
    apks = sorted(directory.glob("*.apk"))
    if len(apks) != 1 or not apks[0].match("wave-*-universal-release.apk"):
        raise SystemExit(f"Expected exactly one universal release APK, found {apks}")
    apk = apks[0]
    libraries = {abi: set() for abi in ARM}
    with ZipFile(apk) as archive:
        for name in archive.namelist():
            if not (name.startswith("lib/") and name.endswith(".so")):
                continue
            _, abi, lib = name.split("/", 2)
            if abi not in ARM or "/" in lib or lib in libraries[abi]:
                raise SystemExit(f"Unexpected or duplicate native library: {name}")
            with archive.open(name) as stream:
                header = stream.read(20)
            if len(header) != 20 or header[:4] != b"\x7fELF" or header[5] != 1:
                raise SystemExit(f"Invalid ELF file: {name}")
            if (header[4], int.from_bytes(header[18:20], "little")) != ARM[abi]:
                raise SystemExit(f"Wrong architecture: {name}")
            libraries[abi].add(lib)
    for abi, files in libraries.items():
        missing = REQUIRED - files
        if missing:
            raise SystemExit(f"{abi} is missing {sorted(missing)}")
        print(f"{abi}: verified {len(files)} native libraries")
    difference = libraries["arm64-v8a"] ^ libraries["armeabi-v7a"]
    if difference:
        raise SystemExit(f"Native libraries differ across ARM builds: {sorted(difference)}")
    with apk.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    print(f"{apk.name} ({apk.stat().st_size} bytes) SHA256: {digest}")


if __name__ == "__main__":
    verify(Path(sys.argv[1]))
