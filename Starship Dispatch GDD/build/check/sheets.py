import sys
from pathlib import Path
from PIL import Image
folder, prefix, cols, scale = Path(sys.argv[1]), sys.argv[2], int(sys.argv[3]), float(sys.argv[4])
pages = sorted(folder.glob("p*.png"))
w, h = Image.open(pages[0]).size
tw, th = int(w * scale), int(h * scale)
per = cols * 2
for k in range(0, len(pages), per):
    group = pages[k:k + per]
    rows = (len(group) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * (tw + 14), rows * (th + 14)), (160, 160, 160))
    for j, p in enumerate(group):
        sheet.paste(Image.open(p).convert("RGB").resize((tw, th)), ((j % cols) * (tw + 14), (j // cols) * (th + 14)))
    sheet.save(folder.parent / f"{prefix}_{k // per + 1}.png")
    print(f"{prefix}_{k // per + 1}: pages {k + 1}-{k + len(group)}")
