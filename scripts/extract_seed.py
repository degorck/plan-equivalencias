#!/usr/bin/env python3
"""Extract SMAE catalog + meal plan from PlanAlimenticio Maggie.xlsx into a versioned seed JSON.

Usage:
  python3 scripts/extract_seed.py \
    --input "PlanAlimenticio Maggie.xlsx" \
    --output app/src/main/assets/seed.json
"""
from __future__ import annotations
import argparse, json, zipfile, xml.etree.ElementTree as ET, re, sys, os

NS = {
    'main': 'http://schemas.openxmlformats.org/spreadsheetml/2006/main',
    'r': 'http://schemas.openxmlformats.org/officeDocument/2006/relationships',
    'rel': 'http://schemas.openxmlformats.org/package/2006/relationships',
}
COL_RE = re.compile(r'([A-Z]+)([0-9]+)')

DAY_SHEETS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes']
DAY_INDEX = {name: i + 1 for i, name in enumerate(DAY_SHEETS)}
WEEKEND_DAYS = [('Sábado', 6), ('Domingo', 7)]
MEALS = ['Desayuno', 'Almuerzo', 'Comida', 'Colación', 'Cena']

# Workbook group label (as appears in plan rows) -> catalog group id / sheet
GROUP_LABEL_TO_ID = {
    'frutas': 'FRUTAS',
    'verduras': 'VERDURAS',
    'cereales': 'CEREALES',
    'producto de origen animal': 'PROTEINAS',
    'lácteos': 'LACTEOS',
    'lacteos': 'LACTEOS',
    'leguminosas': 'LEGUMINOSAS',
    'grasas con proteína': 'ACEITES',
    'grasas con proteina': 'ACEITES',
    'grasas': 'ACEITES_Y_GRASA',
    'azúcar': 'AZUCARES',
    'azucar': 'AZUCARES',
}

CATALOG_SHEETS = [
    ('FRUTAS', 'Frutas'),
    ('VERDURAS', 'Verduras'),
    ('CEREALES', 'Cereales'),
    ('PROTEINAS', 'Producto de origen animal'),
    ('LACTEOS', 'Lácteos'),
    ('LEGUMINOSAS', 'Leguminosas'),
    ('ACEITES', 'Grasas con proteína'),
    ('ACEITES_Y_GRASA', 'Grasas'),
    ('AZUCARES', 'Azúcares'),
]


def col_to_idx(c: str) -> int:
    n = 0
    for ch in c:
        n = n * 26 + (ord(ch) - 64)
    return n


def load_shared_strings(z: zipfile.ZipFile) -> list[str]:
    if 'xl/sharedStrings.xml' not in z.namelist():
        return []
    root = ET.fromstring(z.read('xl/sharedStrings.xml'))
    out = []
    for si in root.findall('.//main:si', NS):
        texts = [t.text or '' for t in si.findall('.//main:t', NS)]
        out.append(''.join(texts))
    return out


def cell_val(c, ss: list[str]):
    t = c.attrib.get('t')
    v = c.find('main:v', NS)
    if v is None:
        isel = c.find('main:is', NS)
        if isel is not None:
            return ''.join([(tt.text or '') for tt in isel.findall('.//main:t', NS)])
        return None
    val = v.text
    if t == 's':
        return ss[int(val)] if val is not None else None
    if t == 'b':
        return val == '1'
    if val is None:
        return None
    try:
        if '.' in val:
            return float(val)
        return int(val)
    except Exception:
        return val


def sheet_rows(z: zipfile.ZipFile, ss: list[str], name: str):
    wb = ET.fromstring(z.read('xl/workbook.xml'))
    rels = ET.fromstring(z.read('xl/_rels/workbook.xml.rels'))
    relmap = {r.attrib['Id']: r.attrib['Target'] for r in rels.findall('.//rel:Relationship', NS)}
    sheet_file = None
    for sh in wb.findall('.//main:sheet', NS):
        if sh.attrib.get('name') == name:
            rid = sh.attrib.get('{%s}id' % NS['r'])
            target = relmap[rid]
            sheet_file = target if target.startswith('xl/') else 'xl/' + target.lstrip('/')
            break
    if not sheet_file:
        raise KeyError(f'Sheet not found: {name}')
    root = ET.fromstring(z.read(sheet_file))
    for row in root.findall('.//main:sheetData/main:row', NS):
        rnum = int(row.attrib.get('r', 0))
        cells = {}
        for c in row.findall('main:c', NS):
            ref = c.attrib.get('r')
            m = COL_RE.match(ref or '')
            if not m:
                continue
            col = m.group(1)
            cells[col] = cell_val(c, ss)
        yield rnum, cells


def to_float(v, default=0.0):
    if v is None or v == '':
        return default
    try:
        return float(v)
    except Exception:
        return default


def norm_space(s):
    return re.sub(r'\s+', ' ', str(s)).strip()


def extract_catalog(z: zipfile.ZipFile, ss: list[str]):
    groups = []
    items = []
    for sheet_name, display_name in CATALOG_SHEETS:
        macro_base = None
        group_items = []
        for rnum, cells in sheet_rows(z, ss, sheet_name):
            if rnum <= 2:
                # row 1/2 headers; row 2 may carry macro labels or (for AZUCARES quirk) macros
                # detect AZUCARES quirk: macros in row 2
                if sheet_name == 'AZUCARES' and rnum == 2:
                    # row 2 has F=kcal label? actually AZUCARES row2: F='kcal',G='proteína'...
                    pass
                continue
            # Detect AZUCARES quirk: row 3 holds macro base (cols F-I) and id 2 is gelatina
            # Normal: row 3 holds macro base
            name = cells.get('B')
            if name is None or str(name).strip() == '':
                continue
            name = norm_space(name)
            amount = to_float(cells.get('C'), 0.0)
            unit = norm_space(cells.get('D')) if cells.get('D') else ''
            # macro base: first data row that has F..I
            if macro_base is None:
                f, g, h, i = cells.get('F'), cells.get('G'), cells.get('H'), cells.get('I')
                if f is not None and g is not None and h is not None and i is not None:
                    macro_base = {
                        'kcal': to_float(f), 'protein': to_float(g),
                        'lipids': to_float(h), 'carbs': to_float(i),
                    }
            group_items.append({
                'id': f'{sheet_name}:{name.lower()}',
                'groupId': sheet_name,
                'name': name,
                'portionAmount': amount,
                'unit': unit,
                'active': True,
            })
        # AZUCARES quirk: its macro base is on row 3 but row 3 is also an item (gelatina) AND
        # headers were shifted (row 2 has F=kcal label in data position in some forms). Handle robustly:
        if sheet_name == 'AZUCARES' and macro_base is None:
            # try row 3 explicitly
            for rnum, cells in sheet_rows(z, ss, sheet_name):
                if rnum == 3:
                    macro_base = {
                        'kcal': to_float(cells.get('F')),
                        'protein': to_float(cells.get('G')),
                        'lipids': to_float(cells.get('H')),
                        'carbs': to_float(cells.get('I')),
                    }
                    break
        if macro_base is None:
            raise ValueError(f'No macro base found for group {sheet_name}')
        groups.append({
            'id': sheet_name,
            'name': display_name,
            'kcal': macro_base['kcal'],
            'protein': macro_base['protein'],
            'lipids': macro_base['lipids'],
            'carbs': macro_base['carbs'],
        })
        items.extend(group_items)
        print(f'  {sheet_name}: {len(group_items)} items, base={macro_base}', file=sys.stderr)
    return groups, items


def extract_plan(z: zipfile.ZipFile, ss: list[str], items_by_group_name: dict):
    slots = []
    slot_id = 1
    for day_name in DAY_SHEETS:
        day_index = DAY_INDEX[day_name]
        current_meal = None
        for rnum, cells in sheet_rows(z, ss, day_name):
            if rnum <= 2:
                continue
            meal = cells.get('A')
            if meal is not None and str(meal).strip():
                meal = norm_space(meal)
                if meal in MEALS:
                    current_meal = meal
            group_label = cells.get('B')
            if group_label is None or str(group_label).strip() == '':
                continue
            group_label_norm = norm_space(group_label).lower()
            group_id = GROUP_LABEL_TO_ID.get(group_label_norm)
            if not group_id:
                # skip unknown rows
                print(f'  WARN unknown group label {group_label!r} at {day_name} row {rnum}', file=sys.stderr)
                continue
            portions = cells.get('C')
            portions = to_float(portions, 0.0) if portions is not None and str(portions).strip() != '' else 0.0
            food_name = cells.get('D')
            food_name = norm_space(food_name) if food_name is not None and str(food_name).strip() != '' else None
            food_item_id = None
            if food_name:
                key = (group_id, food_name.lower())
                food_item_id = items_by_group_name.get(key)
                if food_item_id is None:
                    # try without trailing space / slight variants
                    # also try matching by stripping accents differences minimally
                    # fallback: look up case-insensitively
                    for (gid, nm), iid in items_by_group_name.items():
                        if gid == group_id and nm == food_name.lower().strip():
                            food_item_id = iid
                            break
                if food_item_id is None:
                    print(f'  WARN food not found: {food_name!r} group={group_id} at {day_name} row {rnum}', file=sys.stderr)
            if current_meal is None:
                continue
            slots.append({
                'id': slot_id,
                'dayIndex': day_index,
                'meal': current_meal,
                'groupId': group_id,
                'foodItemId': food_item_id,
                'portions': portions,
                'foodName': food_name,  # kept for debugging/readability; app can ignore
            })
            slot_id += 1
    return slots


def append_weekend_empty_slots(slots: list[dict], groups: list[dict]) -> list[dict]:
    next_id = (max(s['id'] for s in slots) + 1) if slots else 1
    group_ids = [g['id'] for g in groups]
    for _day_name, day_index in WEEKEND_DAYS:
        if any(s['dayIndex'] == day_index for s in slots):
            continue
        for meal in MEALS:
            for group_id in group_ids:
                slots.append({
                    'id': next_id,
                    'dayIndex': day_index,
                    'meal': meal,
                    'groupId': group_id,
                    'foodItemId': None,
                    'portions': 0.0,
                })
                next_id += 1
    return slots


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--input', required=True)
    ap.add_argument('--output', required=True)
    ap.add_argument('--catalog-version', default='smae-imss-mx-v1')
    args = ap.parse_args()

    with zipfile.ZipFile(args.input) as z:
        ss = load_shared_strings(z)
        print('Extracting catalog...', file=sys.stderr)
        groups, items = extract_catalog(z, ss)
        items_by_group_name = {(it['groupId'], it['name'].lower()): it['id'] for it in items}
        print('Extracting plan...', file=sys.stderr)
        slots = extract_plan(z, ss, items_by_group_name)

    # remove debug field
    for s in slots:
        s.pop('foodName', None)

    slots = append_weekend_empty_slots(slots, groups)

    seed = {
        'catalogVersion': args.catalog_version,
        'groups': groups,
        'items': items,
        'plan': slots,
    }

    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    with open(args.output, 'w', encoding='utf-8') as f:
        json.dump(seed, f, ensure_ascii=False, indent=2)
        f.write('\n')

    # summary
    days = len(set(s['dayIndex'] for s in slots))
    meals = len(set((s['dayIndex'], s['meal']) for s in slots))
    null_food = sum(1 for s in slots if s['foodItemId'] is None)
    print(f'Wrote {args.output}', file=sys.stderr)
    print(f'  groups={len(groups)} items={len(items)} slots={len(slots)} days={days} day-meals={meals} null-food-slots={null_food}', file=sys.stderr)

    # basic validations
    assert len(groups) == 9, f'expected 9 groups, got {len(groups)}'
    assert days == 7
    assert meals == 35
    # ensure known equivalent-only slot exists (Lunes Comida has leguminosas with portions but no food)
    assert any(s['dayIndex'] == 1 and s['meal'] == 'Comida' and s['groupId'] == 'LEGUMINOSAS' and s['foodItemId'] is None and s['portions'] == 2.0 for s in slots), 'expected Lunes Comida LEGUMINOSAS equivalent-only slot'
    # ensure weekend slots are empty
    for d in (6, 7):
        day_slots = [s for s in slots if s['dayIndex'] == d]
        assert len(day_slots) == 45, f'expected 45 slots for day {d}, got {len(day_slots)}'
        assert all(s['foodItemId'] is None and s['portions'] == 0.0 for s in day_slots), f'expected empty slots for day {d}'
    # ensure AZUCARES base
    az = next(g for g in groups if g['id'] == 'AZUCARES')
    assert az['kcal'] == 40.0 and az['carbs'] == 10.0
    print('VALIDATION OK', file=sys.stderr)


if __name__ == '__main__':
    main()
