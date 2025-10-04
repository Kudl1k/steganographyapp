# Steganography Android App

Lightweight Android app for hiding and extracting data inside images using several LSB steganography algorithms.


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
