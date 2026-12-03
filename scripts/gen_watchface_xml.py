from pathlib import Path
import hashlib
import os
import re
import xml.etree.ElementTree as ET
from collections import defaultdict

ROOT = Path(__file__).resolve().parent.parent
nodpi = str(ROOT / 'watchface' / 'src' / 'main' / 'res' / 'drawable-nodpi')
out_xml = str(ROOT / 'watchface' / 'src' / 'main' / 'res' / 'raw' / 'watchface.xml')
os.makedirs(os.path.dirname(out_xml), exist_ok=True)

frames = defaultdict(lambda: defaultdict(list))
frame_hashes = {}
for f in sorted(os.listdir(nodpi)):
    if not f.endswith('.png'):
        continue
    name = f[:-4]
    m = re.match(r'^(px_(?:orig|touhou))_(\d)_(\d+)$', name)
    if m:
        frames[m.group(1)][int(m.group(2))].append((int(m.group(3)), name))
        with open(os.path.join(nodpi, f), 'rb') as fh:
            frame_hashes[name] = hashlib.md5(fh.read()).hexdigest()

for t in frames:
    for d in frames[t]:
        frames[t][d] = [n for _, n in sorted(frames[t][d])]

THEMES = ['px_orig', 'px_touhou']
BG_COLORS = [('night', '#FF0D1326'), ('plum', '#FF24112B'), ('sky', '#FFCBE5F6'), ('moss', '#FFD3EAD8')]

# Character block geometry on 450x450 canvas (4-digit base, scaled cleanly to 3-digit via Transform)
D4_W, D4_H, C4_W, GAP_4, Y_4 = 104, 231, 44, -8, 112
W_4 = D4_W * 4 + C4_W + GAP_4 * 4     # 428 px
X_4 = (450 - W_4) // 2                 # 11 px

D3_W, D3_H, C3_W, GAP_3, Y_3 = 118, 262, 50, -6, 98
W_3 = D3_W * 3 + C3_W + GAP_3 * 3     # 386 px
X_3 = (450 - W_3) // 2                 # 32 px

SCALE_D_X = f'{D3_W / D4_W:.4f}'
SCALE_C_X = f'{C3_W / C4_W:.4f}'
SCALE_Y = f'{D3_H / D4_H:.4f}'

# Bottom HP battery block geometry (y = 356..398, centered around x = 225)
HP_X, HP_Y, HP_W, HP_H = 94, 362, 156, 30
PCT_X, PCT_Y, PCT_W, PCT_H = HP_X + HP_W + 10, 356, 100, 42

H_EXPR = '([IS_24_HOUR_MODE]?[HOUR_0_23]:[HOUR_1_12])'
H_TENS_EXPR = f'(({H_EXPR})-(({H_EXPR})%10))'
FOUR_EXPR = f'([CONFIGURATION.leading_zero]==&quot;TRUE&quot;||{H_TENS_EXPR}!=0)'
FPS_EXPR = '([CONFIGURATION.anim_speed]==&quot;slow&quot;?3:([CONFIGURATION.anim_speed]==&quot;fast&quot;?9:5))'

LINES = []
_uid = 0


def next_uid():
    global _uid
    _uid += 1
    return _uid


def add(line='', level=0):
    LINES.append((' ' * level + line) if line else '')


def indices_condition(idx_expr, indices, total_n):
    """Build compact WFF boolean expression matching any frame index in `indices`."""
    if len(indices) == 1:
        return f'{idx_expr} == {indices[0]}'
    idx_set = set(indices)
    if len(idx_set) == total_n - 1:
        missing = [i for i in range(total_n) if i not in idx_set][0]
        return f'{idx_expr} != {missing}'

    runs = []
    start = prev = indices[0]
    for i in indices[1:]:
        if i == prev + 1:
            prev = i
        else:
            runs.append((start, prev))
            start = prev = i
    runs.append((start, prev))

    parts = []
    for a, b in runs:
        if a == b:
            parts.append(f'{idx_expr}=={a}')
        elif a == 0:
            parts.append(f'{idx_expr}&lt;={b}')
        elif b == total_n - 1:
            parts.append(f'{idx_expr}&gt;={a}')
        else:
            parts.append(f'({idx_expr}&gt;={a}&amp;&amp;{idx_expr}&lt;={b})')
    return parts[0] if len(parts) == 1 else '||'.join(parts)


def deduplicate_frames(flist):
    """Collapse pixel-identical frames while preserving exact timing indices."""
    by_hash = {}
    ordered = []
    for k, fr in enumerate(flist):
        h = frame_hashes[fr]
        if h not in by_hash:
            by_hash[h] = [fr, []]
            ordered.append(by_hash[h])
        by_hash[h][1].append(k)
    return ordered, len(flist)


def emit_digit_leaf(group_prefix, flist, is_ambient, lvl):
    """Emit static AOD image or deduplicated time-synced frames inside a ListOption."""
    if is_ambient or len(flist) == 1:
        add(f'<PartImage x="0" y="0" width="{D4_W}" height="{D4_H}">', lvl)
        add(f'<Image resource="{flist[0]}" />', lvl + 1)
        add('</PartImage>', lvl)
        return

    unique_frames, total_n = deduplicate_frames(flist)
    if len(unique_frames) == 1:
        add(f'<PartImage x="0" y="0" width="{D4_W}" height="{D4_H}">', lvl)
        add(f'<Image resource="{unique_frames[0][0]}" />', lvl + 1)
        add('</PartImage>', lvl)
        return

    idx_expr = f'(floor(([MINUTE]*60+[SECOND_MILLISECOND])*{FPS_EXPR})%{total_n})'
    add(f'<Group name="{group_prefix}" x="0" y="0" width="{D4_W}" height="{D4_H}">', lvl)
    for fr, indices in unique_frames:
        cond = indices_condition(idx_expr, indices, total_n)
        add(f'<PartImage x="0" y="0" width="{D4_W}" height="{D4_H}">', lvl + 1)
        add(f'<Transform target="alpha" value="({cond})?255:0" />', lvl + 2)
        add(f'<Image resource="{fr}" />', lvl + 2)
        add('</PartImage>', lvl + 1)
    add('</Group>', lvl)


def emit_digit_themes(slot_prefix, d, is_ambient, lvl):
    """Wrap only theme-specific leaf resources inside ListConfiguration id='theme'."""
    add(f'<Group name="{slot_prefix}_d{d}" x="0" y="0" width="{D4_W}" height="{D4_H}">', lvl)
    add('<ListConfiguration id="theme">', lvl + 1)
    for t in THEMES:
        add(f'<ListOption id="{t}">', lvl + 2)
        emit_digit_leaf(f'{slot_prefix}_d{d}_{t}', frames[t][d], is_ambient, lvl + 3)
        add('</ListOption>', lvl + 2)
    add('</ListConfiguration>', lvl + 1)
    add('</Group>', lvl)


def emit_shared_digit_slot(layer_tag, slot_name, x4, x3, scale_x, digit_cases, default_digit, is_ambient, lvl):
    """Emit a single shared digit slot whose geometry adapts between 4-digit and 3-digit modes."""
    slot_prefix = f'{layer_tag}_{slot_name}'
    init_x = x4 if x3 is None else x4
    add(f'<Group name="{slot_prefix}" x="{init_x}" y="{Y_4}" width="{D4_W}" height="{D4_H}" pivotX="0" pivotY="0">', lvl)
    if x3 is not None:
        add(f'<Transform target="x" value="{FOUR_EXPR} ? {x4} : {x3}" />', lvl + 1)
        add(f'<Transform target="y" value="{FOUR_EXPR} ? {Y_4} : {Y_3}" />', lvl + 1)
        add(f'<Transform target="scaleX" value="{FOUR_EXPR} ? 1 : {scale_x}" />', lvl + 1)
        add(f'<Transform target="scaleY" value="{FOUR_EXPR} ? 1 : {SCALE_Y}" />', lvl + 1)
    add('<Condition>', lvl + 1)
    add('<Expressions>', lvl + 2)
    for d, expr in digit_cases:
        add(f'<Expression name="{slot_prefix}_c{d}"><![CDATA[{expr}]]></Expression>', lvl + 3)
    add('</Expressions>', lvl + 2)
    for d, _ in digit_cases:
        add(f'<Compare expression="{slot_prefix}_c{d}">', lvl + 2)
        emit_digit_themes(slot_prefix, d, is_ambient, lvl + 3)
        add('</Compare>', lvl + 2)
    if default_digit is not None:
        add('<Default>', lvl + 2)
        emit_digit_themes(slot_prefix, default_digit, is_ambient, lvl + 3)
        add('</Default>', lvl + 2)
    add('</Condition>', lvl + 1)
    add('</Group>', lvl)


def emit_shared_colon(layer_tag, x4, x3, is_ambient, lvl):
    """Emit single shared colon slot switching resource by theme."""
    add(f'<Group name="{layer_tag}_colon" x="{x4}" y="{Y_4}" width="{C4_W}" height="{D4_H}" pivotX="0" pivotY="0">', lvl)
    add(f'<Transform target="x" value="{FOUR_EXPR} ? {x4} : {x3}" />', lvl + 1)
    add(f'<Transform target="y" value="{FOUR_EXPR} ? {Y_4} : {Y_3}" />', lvl + 1)
    add(f'<Transform target="scaleX" value="{FOUR_EXPR} ? 1 : {SCALE_C_X}" />', lvl + 1)
    add(f'<Transform target="scaleY" value="{FOUR_EXPR} ? 1 : {SCALE_Y}" />', lvl + 1)
    if not is_ambient:
        add('<Transform target="alpha" value="([SECOND] % 2 == 0) ? 255 : 90" />', lvl + 1)
    add('<ListConfiguration id="theme">', lvl + 1)
    for t in THEMES:
        add(f'<ListOption id="{t}">', lvl + 2)
        add(f'<PartImage x="0" y="0" width="{C4_W}" height="{D4_H}">', lvl + 3)
        add(f'<Image resource="{t}_colon_00" />', lvl + 4)
        add('</PartImage>', lvl + 3)
        add('</ListOption>', lvl + 2)
    add('</ListConfiguration>', lvl + 1)
    add('</Group>', lvl)


def emit_clock_layer(layer_tag, is_ambient, lvl):
    """Emit unified clock layer with shared digit conditions outside theme selection."""
    # Exact 4-digit vs 3-digit horizontal screen positions
    x4_h1 = X_4
    x4_h2 = X_4 + D4_W + GAP_4                  # 107
    x4_col = x4_h2 + D4_W + GAP_4               # 203
    x4_m1 = x4_col + C4_W + GAP_4               # 239
    x4_m2 = x4_m1 + D4_W + GAP_4                # 335

    x3_h2 = X_3                                 # 32
    x3_col = x3_h2 + D3_W + GAP_3               # 144
    x3_m1 = x3_col + C3_W + GAP_3               # 188
    x3_m2 = x3_m1 + D3_W + GAP_3                # 300

    h1_cases = [(d, f'(({H_EXPR}) - (({H_EXPR}) % 10)) == {d * 10}') for d in range(3)]
    h_mod_cases = [(d, f'({H_EXPR} % 10) == {d}') for d in range(10)]
    m1_cases = [(d, f'([MINUTE] - ([MINUTE] % 10)) == {d * 10}') for d in range(6)]
    m2_cases = [(d, f'([MINUTE] % 10) == {d}') for d in range(10)]

    # Leading hour digit (only enabled in 4-digit mode)
    add('<Condition>', lvl)
    add('<Expressions>', lvl + 1)
    add(f'<Expression name="{layer_tag}_show_h1"><![CDATA[[CONFIGURATION.leading_zero] == "TRUE" || (({H_EXPR}) - (({H_EXPR}) % 10)) != 0]]></Expression>', lvl + 2)
    add('</Expressions>', lvl + 1)
    add(f'<Compare expression="{layer_tag}_show_h1">', lvl + 1)
    emit_shared_digit_slot(layer_tag, 'h1', x4_h1, None, '1', h1_cases, None, is_ambient, lvl + 2)
    add('</Compare>', lvl + 1)
    add('</Condition>', lvl)

    emit_shared_digit_slot(layer_tag, 'h2', x4_h2, x3_h2, SCALE_D_X, h_mod_cases, None, is_ambient, lvl)
    emit_shared_colon(layer_tag, x4_col, x3_col, is_ambient, lvl)
    emit_shared_digit_slot(layer_tag, 'm1', x4_m1, x3_m1, SCALE_D_X, m1_cases, None, is_ambient, lvl)
    emit_shared_digit_slot(layer_tag, 'm2', x4_m2, x3_m2, SCALE_D_X, m2_cases, None, is_ambient, lvl)


def emit_hp_bar(is_light_bg, is_ambient, lvl):
    """Draw 10 fixed-position left-to-right HP segments driven purely by alpha Transforms."""
    frame_res = 'hp_frame_dark' if (is_light_bg and not is_ambient) else 'hp_frame_light'
    normal_seg = 'hp_seg_aod' if is_ambient else ('hp_seg_dark' if is_light_bg else 'hp_seg_mint')
    add(f'<PartImage x="{HP_X}" y="{HP_Y}" width="{HP_W}" height="{HP_H}">', lvl)
    add(f'<Image resource="{frame_res}" />', lvl + 1)
    add('</PartImage>', lvl)

    for i in range(10):
        sx = HP_X + 4 + i * 15
        sy = HP_Y + 6
        threshold = i * 10
        if is_ambient:
            add(f'<PartImage x="{sx}" y="{sy}" width="13" height="18">', lvl)
            add(f'<Transform target="alpha" value="([BATTERY_PERCENT] &gt; {threshold}) ? 255 : 0" />', lvl + 1)
            add('<Image resource="hp_seg_aod" />', lvl + 1)
            add('</PartImage>', lvl)
        elif i < 2:
            add(f'<PartImage x="{sx}" y="{sy}" width="13" height="18">', lvl)
            add('<Transform target="alpha" value="([BATTERY_PERCENT] &gt;= 20) ? 255 : 0" />', lvl + 1)
            add(f'<Image resource="{normal_seg}" />', lvl + 1)
            add('</PartImage>', lvl)
            add(f'<PartImage x="{sx}" y="{sy}" width="13" height="18">', lvl)
            add(f'<Transform target="alpha" value="([BATTERY_PERCENT] &gt; {threshold} &amp;&amp; [BATTERY_PERCENT] &lt; 20) ? 255 : 0" />', lvl + 1)
            add('<Image resource="hp_seg_low" />', lvl + 1)
            add('</PartImage>', lvl)
        else:
            add(f'<PartImage x="{sx}" y="{sy}" width="13" height="18">', lvl)
            add(f'<Transform target="alpha" value="([BATTERY_PERCENT] &gt; {threshold}) ? 255 : 0" />', lvl + 1)
            add(f'<Image resource="{normal_seg}" />', lvl + 1)
            add('</PartImage>', lvl)


def emit_pixel_info_variant(text_color, is_light_bg, is_ambient, lvl):
    add('<PartText x="85" y="50" width="280" height="42">', lvl)
    add('<Text align="CENTER" verticalAlign="CENTER">', lvl + 1)
    add(f'<Font family="pixel_bold" size="30" letterSpacing="0.06" color="{text_color}">', lvl + 2)
    add('<Upper>', lvl + 3)
    add('<Template>%s %s', lvl + 4)
    add('<Parameter expression="[DAY_OF_WEEK_S]" />', lvl + 5)
    add('<Parameter expression="[DAY]" />', lvl + 5)
    add('</Template>', lvl + 4)
    add('</Upper>', lvl + 3)
    add('</Font>', lvl + 2)
    add('</Text>', lvl + 1)
    add('</PartText>', lvl)

    emit_hp_bar(is_light_bg=is_light_bg, is_ambient=is_ambient, lvl=lvl)

    add(f'<PartText x="{PCT_X}" y="{PCT_Y}" width="{PCT_W}" height="{PCT_H}">', lvl)
    add('<Text align="START" verticalAlign="CENTER">', lvl + 1)
    add(f'<Font family="pixel_bold" size="28" letterSpacing="0.04" color="{text_color}">', lvl + 2)
    add('<Template>%s%%', lvl + 3)
    add('<Parameter expression="[BATTERY_PERCENT]" />', lvl + 4)
    add('</Template>', lvl + 3)
    add('</Font>', lvl + 2)
    add('</Text>', lvl + 1)
    add('</PartText>', lvl)


def emit_adaptive_text(x, y, w, h, font_size, expr_template, param_exprs, align='CENTER', gate_complications=False, lvl=4):
    def emit_part_text(color, ilvl):
        add(f'<PartText x="0" y="0" width="{w}" height="{h}">', ilvl)
        add(f'<Text align="{align}" verticalAlign="CENTER" isAutoSize="TRUE" ellipsis="TRUE">', ilvl + 1)
        add(f'<Font family="pixel_bold" size="{font_size}" letterSpacing="0.06" color="{color}">', ilvl + 2)
        add('<Upper>', ilvl + 3)
        add(f'<Template>{expr_template}', ilvl + 4)
        for p in param_exprs:
            add(f'<Parameter expression="{p}" />', ilvl + 5)
        add('</Template>', ilvl + 4)
        add('</Upper>', ilvl + 3)
        add('</Font>', ilvl + 2)
        add('</Text>', ilvl + 1)
        add('</PartText>', ilvl)

    def wrap_gate(inner_fn, ilvl):
        if gate_complications:
            uid = next_uid()
            add('<Condition>', ilvl)
            add('<Expressions>', ilvl + 1)
            add(f'<Expression name="show_comp_mode_{uid}"><![CDATA[[CONFIGURATION.info_style] == "complications"]]></Expression>', ilvl + 2)
            add('</Expressions>', ilvl + 1)
            add(f'<Compare expression="show_comp_mode_{uid}">', ilvl + 1)
            inner_fn(ilvl + 2)
            add('</Compare>', ilvl + 1)
            add('</Condition>', ilvl)
        else:
            inner_fn(ilvl)

    uid_act = next_uid()
    add(f'<Group name="comp_txt_act_{uid_act}" x="{x}" y="{y}" width="{w}" height="{h}" alpha="255">', lvl)
    add('<Variant mode="AMBIENT" target="alpha" value="0" />', lvl + 1)

    def active_inner(ilvl):
        uid = next_uid()
        add('<Condition>', ilvl)
        add('<Expressions>', ilvl + 1)
        add(f'<Expression name="comp_light_bg_{uid}"><![CDATA[[CONFIGURATION.bg_color] == "sky" || [CONFIGURATION.bg_color] == "moss"]]></Expression>', ilvl + 2)
        add('</Expressions>', ilvl + 1)
        add(f'<Compare expression="comp_light_bg_{uid}">', ilvl + 1)
        emit_part_text('#FF14181F', ilvl + 2)
        add('</Compare>', ilvl + 1)
        add('<Default>', ilvl + 1)
        emit_part_text('#FFF5F0FF', ilvl + 2)
        add('</Default>', ilvl + 1)
        add('</Condition>', ilvl)

    wrap_gate(active_inner, lvl + 1)
    add('</Group>', lvl)

    uid_amb = next_uid()
    add(f'<Group name="comp_txt_amb_{uid_amb}" x="{x}" y="{y}" width="{w}" height="{h}" alpha="0">', lvl)
    add('<Variant mode="AMBIENT" target="alpha" value="102" />', lvl + 1)
    wrap_gate(lambda ilvl: emit_part_text('#FFFFFFFF', ilvl), lvl + 1)
    add('</Group>', lvl)


def emit_adaptive_image(x, y, w, h, resource_expr, gate_complications=False, is_monochrome=False, lvl=4):
    def emit_img(tint_color, ilvl):
        tint_attr = f' tintColor="{tint_color}"' if tint_color else ''
        add(f'<PartImage x="0" y="0" width="{w}" height="{h}"{tint_attr}>', ilvl)
        add(f'<Image resource="{resource_expr}" />', ilvl + 1)
        add('</PartImage>', ilvl)

    def wrap_gate(inner_fn, ilvl):
        if gate_complications:
            uid = next_uid()
            add('<Condition>', ilvl)
            add('<Expressions>', ilvl + 1)
            add(f'<Expression name="show_comp_img_{uid}"><![CDATA[[CONFIGURATION.info_style] == "complications"]]></Expression>', ilvl + 2)
            add('</Expressions>', ilvl + 1)
            add(f'<Compare expression="show_comp_img_{uid}">', ilvl + 1)
            inner_fn(ilvl + 2)
            add('</Compare>', ilvl + 1)
            add('</Condition>', ilvl)
        else:
            inner_fn(ilvl)

    uid_act = next_uid()
    add(f'<Group name="comp_img_act_{uid_act}" x="{x}" y="{y}" width="{w}" height="{h}" alpha="255">', lvl)
    add('<Variant mode="AMBIENT" target="alpha" value="0" />', lvl + 1)

    def active_img_inner(ilvl):
        if is_monochrome:
            uid = next_uid()
            add('<Condition>', ilvl)
            add('<Expressions>', ilvl + 1)
            add(f'<Expression name="comp_img_light_{uid}"><![CDATA[[CONFIGURATION.bg_color] == "sky" || [CONFIGURATION.bg_color] == "moss"]]></Expression>', ilvl + 2)
            add('</Expressions>', ilvl + 1)
            add(f'<Compare expression="comp_img_light_{uid}">', ilvl + 1)
            emit_img('#FF14181F', ilvl + 2)
            add('</Compare>', ilvl + 1)
            add('<Default>', ilvl + 1)
            emit_img('#FFF5F0FF', ilvl + 2)
            add('</Default>', ilvl + 1)
            add('</Condition>', ilvl)
        else:
            emit_img(None, ilvl)

    wrap_gate(active_img_inner, lvl + 1)
    add('</Group>', lvl)

    uid_amb = next_uid()
    add(f'<Group name="comp_img_amb_{uid_amb}" x="{x}" y="{y}" width="{w}" height="{h}" alpha="0">', lvl)
    add('<Variant mode="AMBIENT" target="alpha" value="102" />', lvl + 1)
    wrap_gate(lambda ilvl: emit_img('#FFFFFFFF' if is_monochrome else None, ilvl), lvl + 1)
    add('</Group>', lvl)


def emit_complication_slot(slot_id, name, display_name, x, y, w, h, is_main_slot, lvl=2):
    supported = 'SHORT_TEXT RANGED_VALUE MONOCHROMATIC_IMAGE SMALL_IMAGE EMPTY' if is_main_slot else 'SHORT_TEXT MONOCHROMATIC_IMAGE SMALL_IMAGE EMPTY'
    font_sz = 20 if is_main_slot else 13
    add(f'<ComplicationSlot slotId="{slot_id}" name="{name}" displayName="{display_name}" isCustomizable="TRUE" supportedTypes="{supported}" x="{x}" y="{y}" width="{w}" height="{h}">', lvl)
    add(f'<BoundingBox x="0" y="0" width="{w}" height="{h}" />', lvl + 1)
    add('<DefaultProviderPolicy defaultSystemProvider="EMPTY" defaultSystemProviderType="EMPTY" />', lvl + 1)

    add('<Complication type="SHORT_TEXT">', lvl + 1)
    emit_adaptive_text(0, 0, w, h, font_sz, '%s', ['[COMPLICATION.TEXT]'], align='CENTER', gate_complications=is_main_slot, lvl=lvl + 2)
    add('</Complication>', lvl + 1)

    if is_main_slot:
        add('<Complication type="RANGED_VALUE">', lvl + 1)
        emit_adaptive_text(0, 0, w, h, font_sz, '%s', ['[COMPLICATION.TEXT]'], align='CENTER', gate_complications=True, lvl=lvl + 2)
        add('</Complication>', lvl + 1)

    img_sz = 34 if is_main_slot else 30
    ix = (w - img_sz) // 2
    iy = (h - img_sz) // 2
    add('<Complication type="MONOCHROMATIC_IMAGE">', lvl + 1)
    emit_adaptive_image(ix, iy, img_sz, img_sz, '[COMPLICATION.MONOCHROMATIC_IMAGE]', gate_complications=is_main_slot, is_monochrome=True, lvl=lvl + 2)
    add('</Complication>', lvl + 1)

    add('<Complication type="SMALL_IMAGE">', lvl + 1)
    emit_adaptive_image(ix, iy, img_sz, img_sz, '[COMPLICATION.SMALL_IMAGE]', gate_complications=is_main_slot, is_monochrome=False, lvl=lvl + 2)
    add('</Complication>', lvl + 1)

    add('</ComplicationSlot>', lvl)


# --- Build XML ---
add('<?xml version="1.0" encoding="utf-8"?>')
add('<WatchFace width="450" height="450" clipShape="CIRCLE">')

# 1. UserConfigurations
add('<UserConfigurations>', 1)
add('<ListConfiguration id="theme" displayName="cfg_theme_title" defaultValue="px_orig">', 2)
add('<ListOption id="px_orig" displayName="cfg_theme_neko_orig" />', 3)
add('<ListOption id="px_touhou" displayName="cfg_theme_touhou" />', 3)
add('</ListConfiguration>', 2)
add('')
add('<ListConfiguration id="bg_color" displayName="cfg_bg_title" defaultValue="plum">', 2)
add('<ListOption id="black" displayName="cfg_bg_black" />', 3)
add('<ListOption id="night" displayName="cfg_bg_night" />', 3)
add('<ListOption id="plum" displayName="cfg_bg_plum" />', 3)
add('<ListOption id="sky" displayName="cfg_bg_sky" />', 3)
add('<ListOption id="moss" displayName="cfg_bg_moss" />', 3)
add('</ListConfiguration>', 2)
add('')
add('<ListConfiguration id="info_style" displayName="cfg_info_title" defaultValue="pixel_info">', 2)
add('<ListOption id="pixel_info" displayName="cfg_info_pixel" />', 3)
add('<ListOption id="clean" displayName="cfg_info_clean" />', 3)
add('<ListOption id="complications" displayName="cfg_info_complications" />', 3)
add('</ListConfiguration>', 2)
add('')
add('<BooleanConfiguration id="leading_zero" displayName="cfg_leading_zero_title" defaultValue="TRUE" />', 2)
add('')
add('<ListConfiguration id="anim_speed" displayName="cfg_speed_title" defaultValue="normal">', 2)
add('<ListOption id="slow" displayName="cfg_speed_slow" />', 3)
add('<ListOption id="normal" displayName="cfg_speed_normal" />', 3)
add('<ListOption id="fast" displayName="cfg_speed_fast" />', 3)
add('</ListConfiguration>', 2)
add('</UserConfigurations>', 1)
add('')

add('<Scene backgroundColor="#FF000000">', 1)

# 2. Background Layer (hidden in AMBIENT -> reveals #FF000000)
add('<!-- Background fill (forced black in AMBIENT) -->', 2)
add('<Group name="bg_layer" x="0" y="0" width="450" height="450" alpha="255">', 2)
add('<Variant mode="AMBIENT" target="alpha" value="0" />', 3)
add('<ListConfiguration id="bg_color">', 3)
add('<ListOption id="black">', 4)
add('<Group name="bg_opt_black" x="0" y="0" width="1" height="1" />', 5)
add('</ListOption>', 4)
for opt, col in BG_COLORS:
    add(f'<ListOption id="{opt}">', 4)
    add('<PartDraw x="0" y="0" width="450" height="450">', 5)
    add('<Rectangle x="0" y="0" width="450" height="450">', 6)
    add(f'<Fill color="{col}" />', 7)
    add('</Rectangle>', 6)
    add('</PartDraw>', 5)
    add('</ListOption>', 4)
add('</ListConfiguration>', 3)
add('</Group>', 2)
add('')

# 3. Central Pixel Clock Characters (Shared digit conditions & geometry, theme only at leaves)
add('<!-- Central Animated Pixel Clock Characters: Active Layer (hidden in AMBIENT) -->', 2)
add('<Group name="clock_active_layer" x="0" y="0" width="450" height="450" alpha="255">', 2)
add('<Variant mode="AMBIENT" target="alpha" value="0" />', 3)
emit_clock_layer('act', is_ambient=False, lvl=3)
add('</Group>', 2)
add('')

add('<!-- Central Static Pixel Clock Characters: Ambient Layer (40% alpha in AMBIENT) -->', 2)
add('<Group name="clock_ambient_layer" x="0" y="0" width="450" height="450" alpha="0">', 2)
add('<Variant mode="AMBIENT" target="alpha" value="102" />', 3)
emit_clock_layer('amb', is_ambient=True, lvl=3)
add('</Group>', 2)
add('')

# 4. Pixel Info Blocks (Date + HP Battery Bar)
add('<!-- Pixel Info Mode (Date + Left-to-Right HP Battery Bar): Active vs Ambient -->', 2)
add('<Group name="pixel_info_active_layer" x="0" y="0" width="450" height="450" alpha="255">', 2)
add('<Variant mode="AMBIENT" target="alpha" value="0" />', 3)
add('<Condition>', 3)
add('<Expressions>', 4)
add('<Expression name="act_is_pixel_info"><![CDATA[[CONFIGURATION.info_style] == "pixel_info"]]></Expression>', 5)
add('</Expressions>', 4)
add('<Compare expression="act_is_pixel_info">', 4)
add('<Condition>', 5)
add('<Expressions>', 6)
add('<Expression name="light_bg"><![CDATA[[CONFIGURATION.bg_color] == "sky" || [CONFIGURATION.bg_color] == "moss"]]></Expression>', 7)
add('</Expressions>', 6)
add('<Compare expression="light_bg">', 6)
add('<Group name="pixel_info_light_bg" x="0" y="0" width="450" height="450">', 7)
emit_pixel_info_variant('#FF14181F', is_light_bg=True, is_ambient=False, lvl=8)
add('</Group>', 7)
add('</Compare>', 6)
add('<Default>', 6)
add('<Group name="pixel_info_dark_bg" x="0" y="0" width="450" height="450">', 7)
emit_pixel_info_variant('#FFF5F0FF', is_light_bg=False, is_ambient=False, lvl=8)
add('</Group>', 7)
add('</Default>', 6)
add('</Condition>', 5)
add('</Compare>', 4)
add('</Condition>', 3)
add('</Group>', 2)

add('<Group name="pixel_info_ambient_layer" x="0" y="0" width="450" height="450" alpha="0">', 2)
add('<Variant mode="AMBIENT" target="alpha" value="102" />', 3)
add('<Condition>', 3)
add('<Expressions>', 4)
add('<Expression name="amb_is_pixel_info"><![CDATA[[CONFIGURATION.info_style] == "pixel_info"]]></Expression>', 5)
add('</Expressions>', 4)
add('<Compare expression="amb_is_pixel_info">', 4)
add('<Group name="pixel_info_amb_content" x="0" y="0" width="450" height="450">', 5)
emit_pixel_info_variant('#FFFFFFFF', is_light_bg=False, is_ambient=True, lvl=6)
add('</Group>', 5)
add('</Compare>', 4)
add('</Condition>', 3)
add('</Group>', 2)
add('')

# 5. Wear OS Complication Slots (outside HP bar bounds and safely inside circle)
add('<!-- Complication Slots (EMPTY by default) -->', 2)
emit_complication_slot(0, 'top_slot', 'slot_top_name', 110, 48, 230, 44, is_main_slot=True, lvl=2)
emit_complication_slot(1, 'bottom_slot', 'slot_bottom_name', 110, 356, 230, 42, is_main_slot=True, lvl=2)
emit_complication_slot(2, 'left_slot', 'slot_left_name', 60, 340, 32, 32, is_main_slot=False, lvl=2)
emit_complication_slot(3, 'right_slot', 'slot_right_name', 358, 340, 32, 32, is_main_slot=False, lvl=2)

add('</Scene>', 1)
add('</WatchFace>')

xml_content = '\n'.join(LINES) + '\n'
with open(out_xml, 'w', encoding='utf-8') as f:
    f.write(xml_content)

ET.fromstring(xml_content)
print(f'Generated watchface.xml: X_4={X_4} (W_4={W_4}), X_3={X_3} (W_3={W_3}), lines={len(LINES)}, bytes={len(xml_content)}')
