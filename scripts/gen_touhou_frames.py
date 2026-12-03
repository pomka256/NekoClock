from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
import os
from PIL import Image, ImageDraw

tmp_dir = str(ROOT / '_tmp_touhou')
norm_dir = os.path.join(tmp_dir, 'norm')
out_frames_dir = os.path.join(tmp_dir, 'touhou_frames')
os.makedirs(out_frames_dir, exist_ok=True)

# Exact per-character blink configs verified from face grids (only open-eyed characters 1, 3, 5, 6, 7)
BLINK_SPECS = {
    1: {
        'skin_sample': (48, 47),
        'lid_color': (38, 14, 72, 255),
        'eyes': [(38, 41, 45, 47, 44), (52, 41, 58, 47, 44)],
    },
    3: {
        'skin_fixed': (255, 224, 200, 255),
        'lid_color': (68, 32, 36, 255),
        'eyes': [(38, 73, 44, 78, 76), (50, 73, 55, 78, 76)],
    },
    5: {
        'skin_sample': (49, 39),
        'lid_color': (38, 22, 32, 255),
        'eyes': [(39, 28, 46, 39, 36), (54, 28, 62, 40, 36)],
    },
    6: {
        'skin_fixed': (255, 218, 198, 255),
        'lid_color': (32, 20, 30, 255),
        'eyes': [(42, 40, 48, 46, 43), (57, 40, 64, 46, 43)],
    },
    7: {
        'skin_sample': (42, 82),
        'lid_color': (48, 32, 40, 255),
        'eyes': [(35, 77, 40, 86, 82), (46, 76, 52, 85, 81)],
    },
}

SPLIT_Y = {
    0: 146,
    1: 148,
    2: 170,
    3: 148,
    4: 146,
    5: 148,
    6: 144,
    7: 148,
    8: 148,
    9: 148,
}


def apply_blink(im, digit):
    if digit not in BLINK_SPECS:
        return im
    spec = BLINK_SPECS[digit]
    out = im.copy()
    px = out.load()
    if 'skin_fixed' in spec:
        skin = spec['skin_fixed']
    else:
        sx, sy = spec['skin_sample']
        skin = px[sx, sy]
        if skin[3] < 200:
            skin = (255, 228, 210, 255)
    lid = spec['lid_color']

    for (x0, y0, x1, y1, lid_y) in spec['eyes']:
        for y in range(y0, y1):
            for x in range(x0, x1):
                r, g, b, a = px[x, y]
                if a == 0:
                    continue
                # Preserve purple bangs on #1 and #3 (where blue > red + 20)
                if digit in (1, 3) and b > r + 20 and y <= y0 + 1:
                    continue
                if y == lid_y:
                    px[x, y] = lid
                else:
                    px[x, y] = skin
        for x in range(x0, x1):
            if px[x, lid_y][3] > 0:
                px[x, lid_y] = lid
    return out


def make_breath_frame(base_im, dy, sway_px, digit, blink=False):
    split_y = SPLIT_Y[digit]
    work = apply_blink(base_im, digit) if blink else base_im.copy()
    w, h = work.size  # 90 x 200

    # 1. Start with planted lower body (y >= split_y)
    canvas = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    lower = work.crop((0, split_y, w, h))
    canvas.alpha_composite(lower, (0, split_y))

    # 2. Upper body (0 .. split_y + 2 overlap) shifted down by dy
    upper = work.crop((0, 0, w, min(h, split_y + 2)))

    # 3. Subtle outward sway (1 px) for side hair/ribbons/skirt edges (x < 22 and x >= 68, y in 25..split_y)
    if sway_px != 0:
        swayed = upper.copy()
        spx = swayed.load()
        upx = upper.load()
        uh = upper.size[1]
        for y in range(20, uh - 4):
            # Left outer fringe
            for x in range(1, 20):
                if upx[x + sway_px, y][3] > 0 or upx[x, y][3] == 0:
                    pass
            # Shift outer left band [1..18] left by sway_px if transparent on outer side
            for x in range(0, 18):
                nx = x + sway_px
                if 0 <= nx < 22:
                    # Only copy hair/skirt/ribbon pixels, don't duplicate white sign border
                    r, g, b, a = upx[nx, y]
                    if a > 0 and not (r > 235 and g > 235 and b > 235):
                        spx[x, y] = upx[nx, y]
            # Shift outer right band [72..89] right by sway_px
            for x in range(w - 1, 71, -1):
                nx = x - sway_px
                if 68 <= nx < w:
                    r, g, b, a = upx[nx, y]
                    if a > 0 and not (r > 235 and g > 235 and b > 235):
                        spx[x, y] = upx[nx, y]
        upper = swayed

    canvas.alpha_composite(upper, (0, dy))
    return canvas


# Generate 4 frames (00..03) for each digit 0..9
all_frames = {}
for d in range(10):
    base = Image.open(os.path.join(norm_dir, f'norm_{d}.png')).convert('RGBA')
    f0 = base
    f1 = make_breath_frame(base, dy=1, sway_px=1, digit=d, blink=False)
    f2 = make_breath_frame(base, dy=2, sway_px=1, digit=d, blink=True)
    f3 = make_breath_frame(base, dy=1, sway_px=0, digit=d, blink=False)
    frames = [f0, f1, f2, f3]
    all_frames[d] = frames
    for idx, fr in enumerate(frames):
        fr.save(os.path.join(out_frames_dir, f'px_touhou_{d}_{idx:02d}.png'))

# Build preview_touhou.png (10 columns x 4 rows: Frame 0..3 for digits 0..9)
# Plus zoomed face row for frame 0 vs frame 2 on blinking digits (1, 3, 5, 6, 7)
cell_w, cell_h = 90, 200
pad_x, pad_y = 6, 24
sheet_w = 10 * (cell_w + pad_x) + pad_x
sheet_h = 4 * (cell_h + pad_y) + 20
sheet = Image.new('RGBA', (sheet_w, sheet_h), (28, 22, 42, 255))
draw = ImageDraw.Draw(sheet)

for row in range(4):
    ry = 20 + row * (cell_h + pad_y)
    draw.text((8, ry - 16), f'Frame {row}', fill=(123, 228, 149, 255) if row == 2 else (220, 210, 255, 255))
    for d in range(10):
        rx = pad_x + d * (cell_w + pad_x)
        sheet.alpha_composite(all_frames[d][row], (rx, ry))
        if row == 0:
            draw.text((rx + 28, 4), f'#{d}', fill=(255, 220, 140, 255))

preview_path = os.path.join(tmp_dir, 'preview_touhou.png')
sheet.save(preview_path)
print('Generated 40 Touhou frames and preview_touhou.png ->', preview_path)
