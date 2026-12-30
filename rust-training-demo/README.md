# Rust Training Sandbox

Standalone Windows training-range demonstration, not a Rust game cheat.

Features:
- INSERT toggles the dark control panel.
- ESP-style boxes, labels and pixel distances for simulated targets only.
- Training-only aim smoothing against simulated targets.
- Adjustable aim radius and smoothing.
- No game-process attachment, memory access, hooks, anti-cheat bypass or interaction with Rust.

## Build locally
Install Python 3.12, then run:

    py -m pip install pyinstaller
    py -m PyInstaller --noconfirm --clean --onefile --windowed --name RustTrainingSandbox app.py

The executable is created at dist/RustTrainingSandbox.exe.

## GitHub Actions
Push changes under rust-training-demo/ or run Build Rust Training Sandbox manually from Actions. Download the RustTrainingSandbox-Windows artifact from the completed workflow run.
