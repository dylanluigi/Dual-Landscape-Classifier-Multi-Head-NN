#!/usr/bin/env python3
"""
preprocess_dataset.py
---------------------
– Accepts JPG, PNG, WEBP, AVIF (if Pillow can decode them).
– Writes JPEG copies to images_128/  and images_32/
– Generates labels.csv  (id, filename)
"""
import argparse, sys, traceback
from pathlib import Path

import numpy as np
import pandas as pd
from PIL import Image

# ── make sure the AVIF plug-in is registered (harmless if absent) ────────────
try:
    import avif      # pillow-avif-plugin
except ImportError:
    pass
# ──────────────────────────────────────────────────────────────────────────────

# ---------------- helpers ----------------------------------------------------#
def letterbox_reflect(img: Image.Image, target: int = 128) -> Image.Image:
    w, h = img.size
    side = max(w, h)
    pad = ((side - h) // 2, (side - h + 1) // 2,  # top, bottom
           (side - w) // 2, (side - w + 1) // 2)  # left, right
    arr = np.asarray(img)
    if arr.ndim == 2:
        arr = arr[:, :, None]
    arr = np.pad(arr, ((pad[0], pad[1]), (pad[2], pad[3]), (0, 0)),
                 mode="reflect")
    return Image.fromarray(arr).resize((target, target), Image.BILINEAR)


def preprocess_image(path: Path, id_str: str, out128: Path, out32: Path):
    img = Image.open(path).convert("RGB")
    img128 = letterbox_reflect(img, 128)
    img128.save(out128 / f"{id_str}.jpg", format="JPEG", quality=95)
    img32 = img128.resize((32, 32), Image.BILINEAR)
    img32.save(out32 / f"{id_str}.jpg", format="JPEG", quality=95)


# ---------------- main -------------------------------------------------------#
def main() -> None:
    ap = argparse.ArgumentParser(
        description="Pre-process images (128×128 + 32×32) and make an empty "
                    "label CSV.")
    ap.add_argument("--in_dir", required=True)
    ap.add_argument("--out_dir", required=True)
    ap.add_argument("--csv_name", default="labels.csv")
    args = ap.parse_args()

    in_dir  = Path(args.in_dir).expanduser()
    out_dir = Path(args.out_dir).expanduser()
    out128, out32 = out_dir / "images_128", out_dir / "images_32"
    for p in (out_dir, out128, out32):
        p.mkdir(parents=True, exist_ok=True)

    wanted = {".jpg", ".jpeg", ".png", ".webp", ".avif"}
    accepted = wanted & set(Image.registered_extensions())

    if ".avif" in wanted and ".avif" not in accepted:
        print("[WARN] AVIF skipped—decoder unavailable.", file=sys.stderr)

    img_paths = sorted(p for p in in_dir.iterdir()
                       if p.is_file() and p.suffix.lower() in accepted)

    print(f"Found {len(img_paths)} candidate images in {in_dir}", file=sys.stderr)

    rows, failures = [], []
    for idx, path in enumerate(img_paths, 1):
        id_str = f"{idx:06d}"
        try:
            preprocess_image(path, id_str, out128, out32)
            rows.append({"id": id_str, "filename": path.name})
        except Exception as e:
            failures.append(path.name)
            print(f"[ERROR] {path.name}: {e}", file=sys.stderr)
            # uncomment for full traceback
            # traceback.print_exc()

        if idx % 100 == 0 or idx == len(img_paths):
            print(f"Processed {idx-len(failures)}/{len(img_paths)}", file=sys.stderr)

    # write CSV only for successfully processed files
    pd.DataFrame(rows).to_csv(out_dir / args.csv_name, index=False)

    print("\nSummary", file=sys.stderr)
    print("––––––––", file=sys.stderr)
    print(f" total candidates : {len(img_paths)}", file=sys.stderr)
    print(f" processed OK     : {len(rows)}",   file=sys.stderr)
    print(f" failed           : {len(failures)}", file=sys.stderr)
    if failures:
        print(" failed files     :", ", ".join(failures[:10]), "...", file=sys.stderr)

    if failures:
        sys.exit(1)          # exit non-zero if any image failed


if __name__ == "__main__":
    main()
