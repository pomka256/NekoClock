from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
import os
import shutil
from PIL import Image, ImageDraw, ImageFont

src_nodpi = str(ROOT / 'app' / 'src' / 'main' / 'res' / 'drawable-nodpi')
dst_nodpi = str(ROOT / 'watchface' / 'src' / 'main' / 'res' / 'drawable-nodpi')
font_bold = str(ROOT / 'watchface' / 'src' / 'main' / 'res' / 'font' / 'pixel_bold.ttf')
os.makedirs(dst_nodpi, exist_ok=True)


# 1. Generate crisp pixel-art HP bar frame (156 x 30, 2px border + 2px pad + 10*(13px + 2px gap))
def make_hp_frame(border_rgba, inner_rgba, tick_rgba, filename):
    w, h = 156, 30
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    # Fill inner rectangle [2..w-3, 2..h-3]
    for y in range(2, h - 2):
        for x in range(2, w - 2):
            px[x, y] = inner_rgba
    # Draw chamfered 2px pixel border (corners cut by 2px)
    for y in range(2):
        for x in range(2, w - 2):
            px[x, y] = border_rgba
            px[x, h - 1 - y] = border_rgba
    for x in range(2):
        for y in range(2, h - 2):
            px[x, y] = border_rgba
            px[w - 1 - x, y] = border_rgba
    # 10 empty segment ticks: start at x=4, y=6, each 13x18 + 2px gap
    for i in range(10):
        sx = 4 + i * 15
        for y in range(6, 24):
            for x in range(sx, sx + 13):
                px[x, y] = tick_rgba
    img.save(os.path.join(dst_nodpi, filename))


make_hp_frame(
    border_rgba=(245, 240, 255, 255),
    inner_rgba=(16, 12, 28, 175),
    tick_rgba=(245, 240, 255, 45),
    filename='hp_frame_light.png'
)
make_hp_frame(
    border_rgba=(20, 24, 31, 255),
    inner_rgba=(20, 24, 31, 30),
    tick_rgba=(20, 24, 31, 48),
    filename='hp_frame_dark.png'
)


# 2. Generate crisp 13x18 pixel HP segment sprites
def make_hp_seg(main_rgba, top_rgba, filename):
    img = Image.new('RGBA', (13, 18), main_rgba)
    px = img.load()
    for y in range(3):
        for x in range(13):
            px[x, y] = top_rgba
    img.save(os.path.join(dst_nodpi, filename))


make_hp_seg((123, 228, 149, 255), (195, 255, 214, 255), 'hp_seg_mint.png')
make_hp_seg((20, 24, 31, 255), (56, 66, 82, 255), 'hp_seg_dark.png')
make_hp_seg((255, 77, 109, 255), (255, 160, 178, 255), 'hp_seg_low.png')
make_hp_seg((255, 255, 255, 255), (255, 255, 255, 255), 'hp_seg_aod.png')


# 3. Generate crisp 450x450 watchface_preview.png matching exact watchface.xml coordinates
def make_preview():
    canvas = Image.new('RGBA', (450, 450), (0, 0, 0, 0))
    draw = ImageDraw.Draw(canvas)
    draw.ellipse((0, 0, 449, 449), fill=(36, 17, 43, 255))

    f_date = ImageFont.truetype(font_bold, 30)
    f_pct = ImageFont.truetype(font_bold, 28)

    # Top date centered inside (x=85, y=50, w=280, h=42)
    date_txt = 'SAT 28'
    bbox = draw.textbbox((0, 0), date_txt, font=f_date)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text(((450 - tw) // 2, 50 + (42 - th) // 2 - bbox[1]), date_txt, font=f_date, fill=(245, 240, 255, 255))

    # 4 characters centered: x=11, y=112, w=428, h=231 (digit=104x231, colon=44x231, gap=-8)
    sprites = [
        ('px_orig_1_00.png', 11 + 0, 104),
        ('px_orig_4_00.png', 11 + 96, 104),
        ('px_orig_colon_00.png', 11 + 192, 44),
        ('px_orig_0_00.png', 11 + 228, 104),
        ('px_orig_2_00.png', 11 + 324, 104),
    ]
    for fname, x, w in sprites:
        im = Image.open(os.path.join(src_nodpi, fname)).convert('RGBA')
        im_r = im.resize((w, 231), Image.NEAREST)
        canvas.alpha_composite(im_r, (x, 112))

    # Bottom HP bar at x=94, y=362 (156x30) + 10px gap + 85% at x=260, y=356 (100x42)
    frame = Image.open(os.path.join(dst_nodpi, 'hp_frame_light.png')).convert('RGBA')
    seg = Image.open(os.path.join(dst_nodpi, 'hp_seg_mint.png')).convert('RGBA')
    canvas.alpha_composite(frame, (94, 362))
    for i in range(9):
        canvas.alpha_composite(seg, (94 + 4 + i * 15, 362 + 6))

    pct_txt = '85%'
    pbox = draw.textbbox((0, 0), pct_txt, font=f_pct)
    ph = pbox[3] - pbox[1]
    draw.text((260, 356 + (42 - ph) // 2 - pbox[1]), pct_txt, font=f_pct, fill=(245, 240, 255, 255))

    canvas.save(os.path.join(dst_nodpi, 'watchface_preview.png'))


make_preview()
print('Updated HP sprites (156x30, 13x18) and watchface_preview.png')
