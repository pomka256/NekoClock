import os
import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
nodpi = ROOT / 'app' / 'src' / 'main' / 'res' / 'drawable-nodpi'
layout_dir = ROOT / 'app' / 'src' / 'main' / 'res' / 'layout'
kt_dir = ROOT / 'app' / 'src' / 'main' / 'java' / 'com' / 'yan' / 'android' / 'anitime' / 'data'
layout_dir.mkdir(parents=True, exist_ok=True)
kt_dir.mkdir(parents=True, exist_ok=True)

frames = defaultdict(lambda: defaultdict(list))
colons = {}

for f in sorted(os.listdir(nodpi)):
    if not f.endswith('.png'):
        continue
    name = f[:-4]
    m_col = re.match(r'^(.+?)_colon_00$', name)
    if m_col:
        colons[m_col.group(1)] = name
        continue
    m = re.match(r'^(.+?)_(\d)_(\d+)$', name)
    if m:
        theme, digit, idx = m.group(1), int(m.group(2)), int(m.group(3))
        frames[theme][digit].append((idx, name))

theme_enum = {
    'px_orig': 'NEKO_ORIGINAL',
    'px_touhou': 'TOUHOU',
}

themes_order = ['px_orig', 'px_touhou']

layout_count = 0
for theme_prefix in themes_order:
    for digit in range(10):
        flist = [n for _, n in sorted(frames[theme_prefix][digit])]
        assert len(flist) > 0, f'No frames for {theme_prefix} {digit}'
        layout_name = f'digit_anim_{theme_prefix}_{digit}.xml'
        lines = [
            '<?xml version="1.0" encoding="utf-8"?>',
            '<ViewFlipper xmlns:android="http://schemas.android.com/apk/res/android"',
            '    android:id="@+id/digit_flipper"',
            '    android:layout_width="match_parent"',
            '    android:layout_height="match_parent"',
            '    android:autoStart="true"',
            '    android:flipInterval="220">',
        ]
        for dr in flist:
            lines.extend([
                '    <ImageView',
                '        android:layout_width="match_parent"',
                '        android:layout_height="match_parent"',
                '        android:contentDescription="@null"',
                '        android:scaleType="fitCenter"',
                f'        android:src="@drawable/{dr}" />',
            ])
        lines.append('</ViewFlipper>')
        (layout_dir / layout_name).write_text('\n'.join(lines) + '\n', encoding='utf-8')
        layout_count += 1

print(f'Generated {layout_count} digit ViewFlipper layouts')

kt_lines = [
    'package com.yan.android.anitime.data',
    '',
    'import com.yan.android.anitime.R',
    '',
    'object ThemeSprites {',
    '    fun colonRes(theme: CharacterTheme): Int = when (theme) {',
    '        CharacterTheme.NEKO_ORIGINAL -> R.drawable.px_orig_colon_00',
    '        CharacterTheme.TOUHOU -> R.drawable.px_touhou_colon_00',
    '    }',
    '',
    '    fun widgetDigitLayout(theme: CharacterTheme, digit: Int): Int {',
    '        val d = digit.coerceIn(0, 9)',
    '        return when (theme) {',
]

for theme_prefix in themes_order:
    en = theme_enum[theme_prefix]
    kt_lines.append(f'            CharacterTheme.{en} -> when (d) {{')
    for d in range(10):
        kt_lines.append(f'                {d} -> R.layout.digit_anim_{theme_prefix}_{d}')
    kt_lines.append(f'                else -> R.layout.digit_anim_{theme_prefix}_0')
    kt_lines.append('            }')

kt_lines.extend([
    '        }',
    '    }',
    '',
    '    fun digitFrames(theme: CharacterTheme, digit: Int): List<Int> {',
    '        val d = digit.coerceIn(0, 9)',
    '        return when (theme) {',
])

for theme_prefix in themes_order:
    en = theme_enum[theme_prefix]
    kt_lines.append(f'            CharacterTheme.{en} -> when (d) {{')
    for d in range(10):
        flist = [f'R.drawable.{n}' for _, n in sorted(frames[theme_prefix][d])]
        kt_lines.append(f'                {d} -> listOf({", ".join(flist)})')
    kt_lines.append(f'                else -> listOf(R.drawable.{sorted(frames[theme_prefix][0])[0][1]})')
    kt_lines.append('            }')

kt_lines.extend([
    '        }',
    '    }',
    '}',
])

(kt_dir / 'ThemeSprites.kt').write_text('\n'.join(kt_lines) + '\n', encoding='utf-8')
print('Generated ThemeSprites.kt')
