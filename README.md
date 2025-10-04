# Steganography Android App

Lightweight Android app for hiding and extracting data inside images using several LSB steganography algorithms.

<div style="display:grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap:12px; align-items:start;">
  <img src="screenshots/start.png" alt="Start" style="width:100%; height:auto; object-fit:cover; border-radius:6px;" />
  <img src="screenshots/selected_image.png" alt="Selected image" style="width:100%; height:auto; object-fit:cover; border-radius:6px;" />
  <img src="screenshots/file_size_check.png" alt="File size check" style="width:100%; height:auto; object-fit:cover; border-radius:6px;" />
  <img src="screenshots/result_after_decoding_text.png" alt="Result after decoding text" style="width:100%; height:auto; object-fit:cover; border-radius:6px;" />
  <img src="screenshots/result_after_decoding_file.png" alt="Result after decoding file" style="width:100%; height:auto; object-fit:cover; border-radius:6px;" />
</div>

## Overview

- Language: Kotlin  
- Target: Android (Compose UI)  
- Project root: `app/`  
- Main features:
  - Encode text or files into PNG images.
  - Multiple embedding algorithms: `EveryPixel`, `EveryEvenPixel`, `EveryOddPixel`, `EveryPixelOnEdge`.
  - Optional password-based payload encryption.
  - Metadata header describing payload type, algorithm id and filename + bit-range.

## Algorithms (high level)

- `EveryPixel` — uses least significant bit (LSB) of R, G, B channels for every pixel.
- `EveryEvenPixel` / `EveryOddPixel` — uses LSBs only for pixels at even/odd positions (halves available capacity).
- `EveryPixelOnEdge` — uses only edge pixels (top/bottom rows and left/right columns).
- All algorithms write a fixed metadata header: 1-bit file type, 8-bit algorithm id, 64-byte filename (UTF-8, padded), 32-bit start index, 32-bit end index, followed by payload bits.
