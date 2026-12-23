"""Builds the Phase 1 E/R document (HTML) for the clinic from V1__schema.sql.

Usage: python3 build_er.py <path to V1__schema.sql> <output.html>
"""
import html
import re
import sys

SQL_PATH, OUT_PATH = sys.argv[1], sys.argv[2]

# ---------------------------------------------------------------- schema parsing

sql = open(SQL_PATH, encoding="utf-8").read()
TABLES = {}
for m in re.finditer(r"create table (\w+) \((.*?)\n\);", sql, re.S):
    name, body = m.group(1), m.group(2)
    cols, pks, fks, uks = [], set(), {}, set()
    lines = [l.strip().rstrip(",") for l in body.split("\n") if l.strip() and not l.strip().startswith("--")]
    i = 0
    while i < len(lines):
        line = lines[i]
        low = line.lower()
        if low.startswith("constraint") or low.startswith("primary key"):
            if "primary key" in low:
                pks.update(c.strip() for c in re.search(r"primary key \(([^)]*)\)", low).group(1).split(","))
            elif "foreign key" in low:
                fm = re.search(r"foreign key \((\w+)\) references (\w+) \((\w+)\)", low)
                fks[fm.group(1)] = (fm.group(2), fm.group(3))
            elif "unique" in low:
                ucols = [c.strip() for c in re.search(r"unique \(([^)]*)\)", low).group(1).split(",")]
                if len(ucols) == 1:
                    uks.add(ucols[0])
                else:
                    uks.add(tuple(ucols))
            i += 1
            continue
        if low in ("),", ")") or low.startswith("case ") or low == "),":
            i += 1
            continue
        parts = line.split()
        cname, ctype = parts[0], parts[1]
        rest = " ".join(parts[2:]).lower()
        if ctype.endswith("(") or "(" in ctype and ")" not in ctype:
            ctype = ctype + " " + parts[2]
            rest = " ".join(parts[3:]).lower()
        generated = "generated always" in rest
        if generated:
            # skip the expression lines that belong to the generated column
            while not lines[i].endswith(")") or lines[i].lower().startswith("case"):
                i += 1
        cols.append({
            "name": cname,
            "type": ctype.upper().replace("INTEGER", "INT"),
            "notnull": "not null" in rest or "primary key" in rest,
            "pk": "primary key" in rest,
            "unique": " unique" in " " + rest,
            "generated": generated,
            "identity": "identity" in rest,
        })
        i += 1
    for c in cols:
        if c["name"] in pks:
            c["pk"] = True
            c["notnull"] = True
        if c["name"] in uks:
            c["unique"] = True
        c["fk"] = fks.get(c["name"])
    TABLES[name] = {"cols": cols, "uks": [u for u in uks if isinstance(u, tuple)]}

assert len(TABLES) == 29, len(TABLES)

# ---------------------------------------------------------------- descriptions

PURPOSE = {
    "user_account": "Акаунт за вход: потребителско име, хеш на паролата, роля и защита срещу налучкване на паролата.",
    "staff": "Служител (лекар, сестра, регистратура, касиер, администратор) с данни за контакт и специалност.",
    "patient": "Пациент с шифровано ЕГН, данни за контакт, осигуряване и личен лекар.",
    "allergy": "Алергия на пациент към вещество, с тежест.",
    "chronic_condition": "Хронично заболяване на пациент.",
    "working_hours": "Работно време на служител за един ден от седмицата.",
    "unavailability": "Период, в който служителят не работи (отпуск, болничен, обучение).",
    "service": "Медицинска услуга от каталога с продължителност и процент покритие от НЗОК.",
    "service_price": "Цена на услуга, която важи от дадена дата нататък.",
    "service_package": "Пакет от услуги, който се таксува като една услуга.",
    "service_package_item": "Свързваща таблица: кои услуги влизат в пакета (връзка M:N).",
    "icd10_code": "Справочник с диагнози по МКБ-10.",
    "appointment": "Записан час на пациент при лекар за дадена услуга.",
    "visit": "Преглед, проведен по записан час.",
    "measurement": "Измерване на пациент (тегло, ръст, температура, пулс, кръвно налягане), с история.",
    "medicine": "Справочник с лекарства.",
    "drug_interaction": "Известно взаимодействие между две лекарства.",
    "prescription": "Рецепта, издадена при преглед.",
    "prescription_item": "Ред от рецепта: лекарство, доза и режим на прием.",
    "medical_document": "Медицински документ: направление, болничен, медицинско удостоверение или бележка.",
    "invoice": "Фактура за преглед или сторно на фактура.",
    "invoice_line": "Ред от фактура: услуга, цена и разделяне между пациента и НЗОК.",
    "lab_test_type": "Вид лабораторно изследване с мерна единица и референтни граници.",
    "lab_order": "Поръчка на изследване при преглед.",
    "lab_result": "Резултат от поръчано изследване.",
    "attachment": "Файл, прикачен към преглед (снимка, изследване от друго място).",
    "waitlist_entry": "Пациент, който чака да се освободи час при лекар за определен ден.",
    "notification": "Известие в системата до потребител.",
    "audit_log": "Одит: кой, кога и какво е чел или променял в медицинските данни.",
}

COL = {
    ("user_account", "username"): "Име за вход",
    ("user_account", "password_hash"): "Хеш на паролата (BCrypt), никога открит текст",
    ("user_account", "role"): "PATIENT, DOCTOR, NURSE, RECEPTIONIST, CASHIER, ADMIN",
    ("user_account", "failed_logins"): "Поредни грешни опити за вход",
    ("user_account", "locked_until"): "След 3 грешни опита акаунтът е заключен до този момент",
    ("staff", "user_account_id"): "Акаунтът на служителя (1:1)",
    ("staff", "specialty"): "Само за лекари, например „Обща медицина“",
    ("staff", "active"): "Напуснал служител се деактивира, не се изтрива",
    ("patient", "user_account_id"): "Акаунт на пациента; празно, ако пациентът не ползва системата сам",
    ("patient", "egn_encrypted"): "ЕГН, шифровано с AES-GCM",
    ("patient", "egn_hmac"): "HMAC отпечатък на ЕГН, по който се търси",
    ("patient", "blood_type"): "Например „A+“, „0−“",
    ("patient", "insurance_status"): "INSURED, UNINSURED, EXEMPT",
    ("patient", "personal_doctor_id"): "Личният лекар (служител)",
    ("allergy", "severity"): "LOW, MEDIUM, HIGH",
    ("chronic_condition", "since_year"): "Година на откриване, ако е известна",
    ("working_hours", "day_of_week"): "MONDAY … SUNDAY",
    ("service", "code"): "Кратък код, например GP-CONS",
    ("service", "duration_min"): "Продължителност на часа в минути",
    ("service", "nhif_coverage_pct"): "Покритие от НЗОК, 0–100 %",
    ("service_price", "price_cents"): "Цена в евроцентове (40,00 € = 4000)",
    ("service_price", "valid_from"): "От тази дата важи цената",
    ("appointment", "doctor_id"): "Лекарят (служител)",
    ("appointment", "status"): "BOOKED, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW",
    ("appointment", "active_start"): "Изчислима колона: starts_at, докато часът е BOOKED или CONFIRMED, иначе NULL",
    ("visit", "appointment_id"): "Часът, по който е прегледът (1:1)",
    ("visit", "diagnosis_code"): "Диагноза по МКБ-10",
    ("visit", "locked_at"): "Момент на приключване; след него прегледът не се променя",
    ("measurement", "visit_id"): "Прегледът, ако измерването е направено при преглед",
    ("measurement", "systolic"): "Систолно налягане, mmHg",
    ("measurement", "diastolic"): "Диастолно налягане, mmHg",
    ("drug_interaction", "warning"): "Текст на предупреждението",
    ("prescription", "number"): "Уникален номер от document_number_seq",
    ("prescription_item", "dose"): "Например „500 mg“",
    ("medical_document", "dtype"): "Вид: Referral, SickLeave, MedicalCertificate, SchoolNote",
    ("medical_document", "verification_code"): "Случаен код за проверка на документа (QR)",
    ("medical_document", "valid_from"): "Само за документи с период (болничен)",
    ("medical_document", "valid_to"): "Само за документи с период (болничен)",
    ("invoice", "storno_of_id"): "Фактурата, която тази сторнира; празно за обикновена фактура",
    ("invoice", "total_cents"): "Обща сума в евроцентове",
    ("invoice", "patient_part_cents"): "Дял на пациента",
    ("invoice", "nhif_part_cents"): "Дял на НЗОК",
    ("invoice_line", "price_cents"): "Цената към датата на фактурата (копие, не се променя)",
    ("lab_test_type", "ref_min"): "Долна референтна граница (може да липсва)",
    ("lab_test_type", "ref_max"): "Горна референтна граница (може да липсва)",
    ("lab_order", "status"): "ORDERED, IN_PROGRESS, RESULT_READY",
    ("lab_result", "out_of_range"): "Извън референтните граници към момента на въвеждане",
    ("attachment", "file_name"): "Оригиналното име на файла",
    ("attachment", "stored_name"): "Случайно име на диска (без пътя от потребителя)",
    ("waitlist_entry", "notified_at"): "Кога пациентът е известен за освободен час",
    ("notification", "read_at"): "Кога е прочетено; празно = непрочетено",
    ("audit_log", "username"): "Кой е извършил действието (текст, без FK)",
    ("audit_log", "action"): "READ, CREATE, UPDATE, SIGN_IN",
    ("audit_log", "entity"): "Вид на обекта, например Visit",
    ("audit_log", "patient_id"): "Чий картон е засегнат (без FK)",
}

# ---------------------------------------------------------------- diagram drawing

ROW, HEAD, PAD, W = 19, 28, 6, 250


def box_height(table, ref):
    rows = 1 if ref else len(TABLES[table]["cols"])
    return HEAD + rows * ROW + PAD


def esc(s):
    return html.escape(str(s))


def draw_box(table, x, y, ref=False, w=W):
    h = box_height(table, ref)
    cols = TABLES[table]["cols"][:1] if ref else TABLES[table]["cols"]
    head = "#8a94a6" if ref else "#22489a"
    out = [f'<g class="tbl">',
           f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="#fff" stroke="{head}" stroke-width="1.4"/>',
           f'<path d="M{x},{y + 4} a4,4 0 0 1 4,-4 h{w - 8} a4,4 0 0 1 4,4 v{HEAD - 4} h-{w} z" fill="{head}"/>',
           f'<text x="{x + w / 2}" y="{y + 19}" text-anchor="middle" class="th">{esc(table)}</text>']
    for i, c in enumerate(cols):
        ry = y + HEAD + i * ROW + 14
        keys = []
        if c["pk"]:
            keys.append("PK")
        if c["fk"]:
            keys.append("FK")
        if c["unique"] and not c["pk"]:
            keys.append("UK")
        cls = "cn pk" if c["pk"] else "cn"
        name = c["name"] + ("" if c["notnull"] else "?")
        out.append(f'<text x="{x + 8}" y="{ry}" class="{cls}">{esc(name)}</text>')
        typ = c["type"].lower()
        typ = re.sub(r"\(.*\)", "", typ)
        out.append(f'<text x="{x + w - 52}" y="{ry}" text-anchor="end" class="ct">{esc(typ)}</text>')
        out.append(f'<text x="{x + w - 8}" y="{ry}" text-anchor="end" class="ck">{",".join(keys)}</text>')
    out.append("</g>")
    return "\n".join(out), (x, y, w, h)


NORMALS = {"L": (-1, 0), "R": (1, 0), "T": (0, -1), "B": (0, 1)}
STUB = 26


def anchor(geom, side, off):
    x, y, w, h = geom
    if side == "L":
        return (x, y + h / 2 + off)
    if side == "R":
        return (x + w, y + h / 2 + off)
    if side == "T":
        return (x + w / 2 + off, y)
    return (x + w / 2 + off, y + h)


def route(p0, s0, p1, s1, via=None):
    n0, n1 = NORMALS[s0], NORMALS[s1]
    a = (p0[0] + n0[0] * STUB, p0[1] + n0[1] * STUB)
    b = (p1[0] + n1[0] * STUB, p1[1] + n1[1] * STUB)
    h0, h1 = s0 in "LR", s1 in "LR"
    if h0 and h1:
        if via is not None:
            mx = via
        elif s0 == s1:
            mx = max(a[0], b[0]) if s0 == "R" else min(a[0], b[0])
        else:
            mx = (a[0] + b[0]) / 2
        pts = [p0, a, (mx, a[1]), (mx, b[1]), b, p1]
    elif not h0 and not h1:
        if via is not None:
            my = via
        elif s0 == s1:
            my = max(a[1], b[1]) if s0 == "B" else min(a[1], b[1])
        else:
            my = (a[1] + b[1]) / 2
        pts = [p0, a, (a[0], my), (b[0], my), b, p1]
    elif h0:
        pts = [p0, a, (b[0], a[1]), b, p1]
    else:
        pts = [p0, a, (a[0], b[1]), b, p1]
    # drop zero-length segments
    clean = [pts[0]]
    for p in pts[1:]:
        if abs(p[0] - clean[-1][0]) > 0.1 or abs(p[1] - clean[-1][1]) > 0.1:
            clean.append(p)
    return clean


def longest_segment_mid(pts):
    best, mid = -1, pts[0]
    for p, q in zip(pts, pts[1:]):
        d = abs(p[0] - q[0]) + abs(p[1] - q[1])
        if d > best:
            best, mid = d, ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2)
    return mid


MARKERS = """
<defs>
  <marker id="m-1" viewBox="0 0 24 20" refX="24" refY="10" markerWidth="24" markerHeight="20" markerUnits="userSpaceOnUse" orient="auto-start-reverse">
    <path d="M0,10 H24 M12,3 V17 M17,3 V17" stroke="#33415c" stroke-width="1.5" fill="none"/></marker>
  <marker id="m-01" viewBox="0 0 24 20" refX="24" refY="10" markerWidth="24" markerHeight="20" markerUnits="userSpaceOnUse" orient="auto-start-reverse">
    <path d="M0,10 H4 M12,10 H24 M17,3 V17" stroke="#33415c" stroke-width="1.5" fill="none"/>
    <circle cx="8" cy="10" r="4" fill="#fff" stroke="#33415c" stroke-width="1.5"/></marker>
  <marker id="m-0n" viewBox="0 0 24 20" refX="24" refY="10" markerWidth="24" markerHeight="20" markerUnits="userSpaceOnUse" orient="auto-start-reverse">
    <path d="M0,10 H4 M12,10 H24 M12,10 L24,3 M12,10 L24,17" stroke="#33415c" stroke-width="1.5" fill="none"/>
    <circle cx="8" cy="10" r="4" fill="#fff" stroke="#33415c" stroke-width="1.5"/></marker>
  <marker id="m-1n" viewBox="0 0 24 20" refX="24" refY="10" markerWidth="24" markerHeight="20" markerUnits="userSpaceOnUse" orient="auto-start-reverse">
    <path d="M0,10 H24 M12,10 L24,3 M12,10 L24,17 M8,3 V17" stroke="#33415c" stroke-width="1.5" fill="none"/></marker>
</defs>
"""

STYLE = """
<style>
 .th{font:600 13px -apple-system,'Helvetica Neue',Arial,sans-serif;fill:#fff}
 .cn{font:11.5px Menlo,'SF Mono',monospace;fill:#1b2333}
 .cn.pk{font-weight:700}
 .ct{font:10.5px Menlo,'SF Mono',monospace;fill:#7a8599}
 .ck{font:600 10px -apple-system,'Helvetica Neue',Arial,sans-serif;fill:#b4610e}
 .rl{font:italic 11px -apple-system,'Helvetica Neue',Arial,sans-serif;fill:#33415c}
 .edge{stroke:#33415c;stroke-width:1.4;fill:none}
</style>
"""


def diagram(width, height, boxes, edges):
    """boxes: {name: (x, y, ref)}; edges: (parent, side, off, child, side, off, parent_card, child_card, label[, via])"""
    geoms, parts = {}, []
    for name, (x, y, ref) in boxes.items():
        svg, g = draw_box(name, x, y, ref)
        geoms[name] = g
        parts.append(svg)
    lines, labels = [], []
    for e in edges:
        parent, ps, po, child, cs, co, pc, cc, label = e[:9]
        via = e[9] if len(e) > 9 else None
        p0 = anchor(geoms[parent], ps, po)
        p1 = anchor(geoms[child], cs, co)
        pts = route(p0, ps, p1, cs, via)
        d = "M" + " L".join(f"{px:.1f},{py:.1f}" for px, py in pts)
        lines.append(f'<path d="{d}" class="edge" marker-start="url(#m-{pc})" marker-end="url(#m-{cc})"/>')
        if label:
            mx, my = longest_segment_mid(pts[1:-1] if len(pts) > 3 else pts)
            tw = len(label) * 5.6 + 8
            labels.append(f'<rect x="{mx - tw / 2:.1f}" y="{my - 8:.1f}" width="{tw:.1f}" height="15" rx="3" fill="#fff" opacity="0.92"/>'
                          f'<text x="{mx:.1f}" y="{my + 3.5:.1f}" text-anchor="middle" class="rl">{esc(label)}</text>')
    return (f'<svg viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg">{STYLE}{MARKERS}'
            + "\n".join(lines) + "\n".join(parts) + "\n".join(labels) + "</svg>")


# Figure 1: people, access and audit
FIG1 = diagram(960, 680, {
    "notification": (20, 30, False),
    "user_account": (20, 250, False),
    "audit_log": (20, 480, False),
    "staff": (350, 30, False),
    "patient": (350, 330, False),
    "working_hours": (690, 20, False),
    "unavailability": (690, 175, False),
    "allergy": (690, 360, False),
    "chronic_condition": (690, 500, False),
}, [
    ("user_account", "T", 0, "notification", "B", 0, "1", "0n", "получава"),
    ("user_account", "R", -40, "staff", "L", 0, "1", "01", "профил на"),
    ("user_account", "R", 40, "patient", "L", -60, "01", "01", "профил на"),
    ("staff", "B", 0, "patient", "T", 0, "01", "0n", "личен лекар на"),
    ("staff", "R", -40, "working_hours", "L", 0, "1", "0n", "работи"),
    ("staff", "R", 40, "unavailability", "L", 0, "1", "0n", "отсъства"),
    ("patient", "R", -60, "allergy", "L", 0, "1", "0n", "има"),
    ("patient", "R", 40, "chronic_condition", "L", 0, "1", "0n", "има"),
])

# Figure 2: services, prices, appointments
FIG2 = diagram(1000, 640, {
    "appointment": (20, 40, False),
    "patient": (380, 50, True),
    "staff": (380, 170, True),
    "waitlist_entry": (720, 40, False),
    "service": (20, 320, False),
    "service_price": (430, 330, False),
    "service_package_item": (20, 540, False),
    "service_package": (430, 520, False),
}, [
    ("patient", "L", -10, "appointment", "R", -50, "1", "0n", "записва"),
    ("staff", "L", 0, "appointment", "R", 40, "1", "0n", "лекар на"),
    ("patient", "R", -10, "waitlist_entry", "L", -40, "1", "0n", "чака"),
    ("staff", "R", 0, "waitlist_entry", "L", 30, "1", "0n", "при лекар"),
    ("service", "T", 0, "appointment", "B", 0, "1", "0n", "за услуга"),
    ("service", "R", 0, "service_price", "L", 0, "1", "0n", "цени във времето"),
    ("service", "B", 0, "service_package_item", "T", 0, "1", "0n", "влиза в"),
    ("service_package", "L", 0, "service_package_item", "R", 0, "1", "0n", "съдържа"),
])

# Figure 3: visit and medical records
FIG3 = diagram(1440, 700, {
    "appointment": (480, 20, True),
    "icd10_code": (90, 130, False),
    "visit": (480, 140, False),
    "measurement": (90, 300, False),
    "patient": (90, 620, True),
    "prescription": (840, 20, False),
    "prescription_item": (1180, 20, False),
    "medicine": (1180, 260, False),
    "drug_interaction": (1180, 430, False),
    "medical_document": (840, 220, False),
    "attachment": (840, 480, False),
}, [
    ("appointment", "B", 0, "visit", "T", 0, "1", "01", "води до"),
    ("icd10_code", "R", 0, "visit", "L", -40, "01", "0n", "диагноза"),
    ("visit", "L", 40, "measurement", "R", -60, "01", "0n", "по време на"),
    ("patient", "T", 0, "measurement", "B", 0, "1", "0n", "има"),
    ("visit", "R", -50, "prescription", "L", 0, "1", "0n", "издава", 805),
    ("visit", "R", 0, "medical_document", "L", 0, "1", "0n", "издава", 785),
    ("visit", "R", 50, "attachment", "L", 0, "1", "0n", "прикачени", 765),
    ("prescription", "R", 0, "prescription_item", "L", -20, "1", "0n", "редове"),
    ("medicine", "T", 0, "prescription_item", "B", 0, "1", "0n", "предписано в"),
    ("medicine", "B", -50, "drug_interaction", "T", -50, "1", "0n", "лекарство А"),
    ("medicine", "B", 50, "drug_interaction", "T", 50, "1", "0n", "лекарство Б"),
])

# Figure 4: billing and laboratory
FIG4 = diagram(1380, 640, {
    "visit": (430, 30, True),
    "invoice": (90, 150, False),
    "invoice_line": (90, 430, False),
    "service": (430, 520, True),
    "lab_order": (760, 150, False),
    "lab_test_type": (760, 420, False),
    "lab_result": (1110, 150, False),
}, [
    ("visit", "L", 0, "invoice", "T", 0, "1", "0n", "таксува"),
    ("invoice", "L", -50, "invoice", "L", 50, "01", "0n", "сторнира", 40),
    ("invoice", "B", 0, "invoice_line", "T", 0, "1", "0n", "редове"),
    ("service", "L", 0, "invoice_line", "R", 0, "1", "0n", "за услуга"),
    ("visit", "R", 0, "lab_order", "T", 0, "1", "0n", "поръчва"),
    ("lab_test_type", "T", 0, "lab_order", "B", 0, "1", "0n", "вид"),
    ("lab_order", "R", 0, "lab_result", "L", 0, "1", "01", "дава"),
])

LEGEND = diagram(900, 70, {}, []).replace('viewBox="0 0 900 70">', 'viewBox="0 0 900 70">')
legend_items = [("1", "точно един"), ("01", "нула или един"), ("0n", "нула или много"), ("1n", "един или много")]
lg = []
for i, (k, t) in enumerate(legend_items):
    x = 6 + i * 165
    lg.append(f'<path d="M{x},16 H{x + 54}" class="edge" marker-end="url(#m-{k})"/>'
              f'<text x="{x + 62}" y="20.5" style="font:13px -apple-system,Arial,sans-serif;fill:#1b2333">{t}</text>')
LEGEND = (f'<svg viewBox="0 0 660 32" xmlns="http://www.w3.org/2000/svg">{STYLE}{MARKERS}' + "".join(lg) + "</svg>")

# ---------------------------------------------------------------- schema tables


def schema_table(name):
    t = TABLES[name]
    rows = []
    for c in t["cols"]:
        keys = []
        if c["pk"]:
            keys.append("PK")
        if c["fk"]:
            keys.append(f'FK → {c["fk"][0]}')
        if c["unique"] and not c["pk"]:
            keys.append("UK")
        typ = c["type"]
        if c["identity"]:
            typ += " (auto)"
        if c["generated"]:
            typ += " (изчислима)"
        rows.append(f'<tr><td class="mono{" b" if c["pk"] else ""}">{esc(c["name"])}</td><td class="mono">{esc(typ)}</td>'
                    f'<td class="c">{"да" if not c["notnull"] else ""}</td><td class="mono k">{esc(", ".join(keys))}</td>'
                    f'<td>{esc(COL.get((name, c["name"]), ""))}</td></tr>')
    extra = ""
    if t["uks"]:
        extra = '<p class="uk">Съставен уникален ключ: ' + ", ".join(f'<code>UNIQUE ({", ".join(u)})</code>' for u in t["uks"]) + "</p>"
    return (f'<div class="schema"><h4><code>{esc(name)}</code> <span>{esc(PURPOSE[name])}</span></h4>'
            f'<table><thead><tr><th>Колона</th><th>Тип</th><th>NULL</th><th>Ключ</th><th>Описание</th></tr></thead>'
            f'<tbody>{"".join(rows)}</tbody></table>{extra}</div>')


GROUPS = [
    ("Хора, достъп и одит", ["user_account", "staff", "patient", "allergy", "chronic_condition", "working_hours",
                             "unavailability", "notification", "audit_log"]),
    ("Услуги, цени и часове", ["service", "service_price", "service_package", "service_package_item", "appointment",
                               "waitlist_entry"]),
    ("Преглед и медицински данни", ["visit", "icd10_code", "measurement", "medicine", "drug_interaction", "prescription",
                                    "prescription_item", "medical_document", "attachment"]),
    ("Плащане и лаборатория", ["invoice", "invoice_line", "lab_test_type", "lab_order", "lab_result"]),
]
assert sorted(sum((g[1] for g in GROUPS), [])) == sorted(TABLES)

RELATIONS = [
    ("user_account", "staff", "staff.user_account_id", "1 : 0..1", "Служителят има точно един акаунт"),
    ("user_account", "patient", "patient.user_account_id", "0..1 : 0..1", "Пациентът може и да няма акаунт"),
    ("user_account", "notification", "notification.recipient_id", "1 : N", ""),
    ("staff", "patient", "patient.personal_doctor_id", "0..1 : N", "Личен лекар"),
    ("patient", "allergy", "allergy.patient_id", "1 : N", ""),
    ("patient", "chronic_condition", "chronic_condition.patient_id", "1 : N", ""),
    ("staff", "working_hours", "working_hours.staff_id", "1 : 0..7", "По един ред за ден от седмицата"),
    ("staff", "unavailability", "unavailability.staff_id", "1 : N", ""),
    ("service", "service_price", "service_price.service_id", "1 : N", "История на цените"),
    ("service_package", "service", "service_package_item", "M : N", "Чрез свързващата таблица"),
    ("patient", "appointment", "appointment.patient_id", "1 : N", ""),
    ("staff", "appointment", "appointment.doctor_id", "1 : N", "Лекарят"),
    ("service", "appointment", "appointment.service_id", "1 : N", ""),
    ("patient", "waitlist_entry", "waitlist_entry.patient_id", "1 : N", ""),
    ("staff", "waitlist_entry", "waitlist_entry.doctor_id", "1 : N", ""),
    ("appointment", "visit", "visit.appointment_id", "1 : 0..1", "Час без преглед: отменен или предстоящ"),
    ("icd10_code", "visit", "visit.diagnosis_code", "0..1 : N", "Диагнозата се попълва по време на прегледа"),
    ("patient", "measurement", "measurement.patient_id", "1 : N", ""),
    ("visit", "measurement", "measurement.visit_id", "0..1 : N", "Измерване може да е и извън преглед"),
    ("visit", "prescription", "prescription.visit_id", "1 : N", ""),
    ("prescription", "prescription_item", "prescription_item.prescription_id", "1 : N", ""),
    ("medicine", "prescription_item", "prescription_item.medicine_id", "1 : N", ""),
    ("medicine", "drug_interaction", "medicine_a_id, medicine_b_id", "1 : N (×2)", "Двойка лекарства"),
    ("visit", "medical_document", "medical_document.visit_id", "1 : N", ""),
    ("visit", "attachment", "attachment.visit_id", "1 : N", ""),
    ("visit", "invoice", "invoice.visit_id", "1 : N", "Фактура и евентуално сторно"),
    ("invoice", "invoice", "invoice.storno_of_id", "0..1 : N", "Сторно сочи към оригиналната фактура"),
    ("invoice", "invoice_line", "invoice_line.invoice_id", "1 : N", ""),
    ("service", "invoice_line", "invoice_line.service_id", "1 : N", ""),
    ("visit", "lab_order", "lab_order.visit_id", "1 : N", ""),
    ("lab_test_type", "lab_order", "lab_order.test_type_id", "1 : N", ""),
    ("lab_order", "lab_result", "lab_result.lab_order_id", "1 : 0..1", "Резултатът идва по-късно"),
]

rel_rows = "".join(
    f'<tr><td class="mono">{esc(a)}</td><td class="mono">{esc(b)}</td><td class="mono">{esc(fk)}</td>'
    f'<td class="c">{esc(card)}</td><td>{esc(note)}</td></tr>' for a, b, fk, card, note in RELATIONS)

schema_html = ""
for gi, (title, names) in enumerate(GROUPS, 1):
    schema_html += f'<h3>3.{gi}. {esc(title)}</h3>' + "".join(schema_table(n) for n in names)

total_cols = sum(len(t["cols"]) for t in TABLES.values())

CSS = """
@page { size: A4; margin: 15mm 14mm 16mm; }
@page land { size: A4 landscape; margin: 10mm 12mm; }
* { box-sizing: border-box; }
body { font: 10.5pt/1.45 -apple-system, 'Helvetica Neue', Arial, sans-serif; color: #1b2333; margin: 0; }
h1 { font-size: 24pt; color: #22489a; margin: 0 0 2mm; }
.sub { font-size: 12pt; color: #4a5568; margin: 0 0 6mm; }
.meta { border-left: 4px solid #22489a; background: #f3f6fb; padding: 3mm 5mm; margin-bottom: 7mm; }
.meta table { border-collapse: collapse; }
.meta td { padding: 1mm 4mm 1mm 0; vertical-align: top; }
.meta td:first-child { color: #4a5568; font-weight: 600; width: 32mm; }
h2 { font-size: 15pt; color: #22489a; border-bottom: 2px solid #22489a; padding-bottom: 1.5mm; margin: 8mm 0 3mm; }
h3 { font-size: 12pt; margin: 6mm 0 2mm; color: #22489a; }
h4 { font-size: 10.5pt; margin: 4mm 0 1.5mm; }
h4 span { font-weight: 400; color: #4a5568; }
code, .mono { font-family: Menlo, 'SF Mono', monospace; font-size: 8.6pt; }
code { background: #eef2f8; padding: 0 1mm; border-radius: 2px; }
table { border-collapse: collapse; width: 100%; }
.schema table, .rel, .changes { font-size: 8.8pt; }
.schema th, .rel th, .changes th { background: #22489a; color: #fff; text-align: left; padding: 1.2mm 2mm; font-weight: 600; }
.schema td, .rel td, .changes td { border-bottom: 1px solid #dde3ee; padding: 1mm 2mm; vertical-align: top; }
.schema tr:nth-child(even) td, .rel tr:nth-child(even) td, .changes tr:nth-child(even) td { background: #f7f9fc; }
.schema { break-inside: avoid; }
.schema td:nth-child(1) { width: 34mm; } .schema td:nth-child(2) { width: 30mm; }
.schema td:nth-child(3) { width: 11mm; }
.b { font-weight: 700; } .c { text-align: center; } .k { color: #b4610e; white-space: nowrap; }
.changes td:nth-child(1) { width: 24mm; } .changes td:nth-child(2) { width: 38mm; } .changes td:nth-child(3) { width: 44mm; }
.changes td { padding: 0.8mm 2mm; }
.uk { font-size: 8.8pt; margin: 1mm 0 0; color: #4a5568; }
.fig { page: land; break-before: page; break-after: page; display: flex; flex-direction: column; height: 188mm; }
.fig h2 { margin-top: 0; }
.fig .svgwrap { flex: 1; display: flex; align-items: center; justify-content: center; min-height: 0; }
.fig svg { max-width: 100%; max-height: 100%; }
.fig .cap { text-align: center; color: #4a5568; font-size: 9.5pt; margin-top: 2mm; }
.legend { width: 165mm; margin: 3mm 0 0; }
.note { background: #fff8e6; border-left: 4px solid #e0a526; padding: 2.5mm 4mm; margin: 3mm 0; }
ul { margin: 1.5mm 0; padding-left: 6mm; } li { margin: 0.8mm 0; }
.stats { display: flex; gap: 4mm; margin: 3mm 0 4mm; }
.stats div { flex: 1; background: #f3f6fb; border-radius: 3px; padding: 2.5mm; text-align: center; }
.stats b { display: block; font-size: 16pt; color: #22489a; }
"""

CHANGES = [
    ("Външните ключове към акаунта", "<code>user_id</code>", "<code>user_account_id</code>",
     "Името казва към коя таблица сочи ключът."),
    ("Одит", "<code>audit_log.user_id</code> FK", "<code>username</code> и <code>patient_id</code> без FK, плюс индекс",
     "Дневникът не бива да зависи от записи, които могат да се променят. Индексът прави бърза справката „кой е чел моя картон“."),
    ("Двойно записване", "<code>UNIQUE (doctor_id, starts_at)</code>",
     "<code>UNIQUE (doctor_id, active_start)</code> с изчислима колона",
     "При старото ограничение отменен час блокира мястото завинаги. Сега само активните часове (BOOKED, CONFIRMED) заемат мястото."),
    ("Заключване на акаунт", "само <code>failed_logins</code>", "добавена <code>locked_until</code>",
     "Изискване „заключване след 3 грешни опита“; заключването изтича само."),
    ("Пакети от услуги", "<code>package_item</code> без таблица за пакета",
     "<code>service_package</code> + <code>service_package_item</code> със съставен PK",
     "Пакетът има собствен код и име; една услуга се среща най-много веднъж в пакет."),
    ("Измервания", "<code>temperature</code>, <code>bp</code>",
     "<code>temperature_c</code>, <code>systolic</code>, <code>diastolic</code>",
     "Налягането „120/80“ е две стойности (1НФ); мерната единица е в името."),
    ("Документи", "<code>type</code>", "<code>dtype</code> + <code>issued_at</code>, <code>details</code>",
     "Колоната за наследяване „една таблица за йерархията“; датата и текстът на документа липсваха."),
    ("Фактури", "<code>storno_of</code>, без обща сума", "<code>storno_of_id</code>, <code>issued_at</code>, <code>total_cents</code>",
     "Сторното сочи към оригинала; фактурата пази датата и общата сума."),
    ("Редове на фактура", "липсваха", "<code>invoice_line</code>",
     "Фактурата може да съдържа няколко услуги (например пакет)."),
    ("Рецепта", "<code>times_of_day</code>", "<code>times_per_day</code> (INT)", "Брой приеми на ден, число вместо текст."),
    ("Лабораторен резултат", "<code>value</code>", "<code>result_value</code>, <code>entered_at</code>",
     "<code>VALUE</code> е запазена дума в SQL; добавено кога е въведен резултатът."),
    ("Номера на документи", "не беше уточнено", "последователност <code>document_number_seq</code>",
     "Два едновременни прегледа никога не получават един и същ номер."),
    ("Таблици извън диаграмата", "<code>chronic_condition</code>, <code>waitlist_entry</code>, <code>attachment</code>, <code>notification</code>",
     "описани в диаграмите и в схемата", "Моделът е пълен: всичките 29 таблици."),
]
changes_rows = "".join(f"<tr><td>{a}</td><td>{b}</td><td>{c}</td><td>{d}</td></tr>" for a, b, c, d in CHANGES)

doc = f"""<!DOCTYPE html>
<html lang="bg"><head><meta charset="utf-8"><title>Клиника – E/R модел и схема на базата данни</title>
<style>{CSS}</style></head><body>

<h1>Клиника</h1>
<p class="sub">Фаза 1: Plan – Моделиране. E/R модел и схема на базата данни</p>
<div class="meta"><table>
<tr><td>Автор</td><td>Денислав Максимов, 11 клас, ТУЕС</td></tr>
<tr><td>Проект</td><td>Уеб система за записване на часове, медицински картони и документи</td></tr>
<tr><td>СУБД</td><td>H2 (файлова база), схемата се създава с Flyway; съвместима с PostgreSQL</td></tr>
<tr><td>Дата</td><td>11 декември 2026 г.</td></tr>
</table></div>

<h2>1. Обхват и нотация</h2>
<p>Моделът описва данните на малка клиника: потребители и роли, пациенти и медицински картони, график на
лекарите, записани часове, прегледи, рецепти, медицински документи, плащане със сторно, лабораторни изследвания,
известия и одит на достъпа до медицински данни.</p>
<div class="stats"><div><b>{len(TABLES)}</b>таблици</div><div><b>{total_cols}</b>колони</div>
<div><b>{len(RELATIONS)}</b>връзки</div><div><b>1</b>последователност</div></div>
<p>Диаграмите използват нотацията „crow's foot“. Моделът е разделен на четири части, за да се чете лесно.
Таблица от друга част е показана в сиво, само с първичния си ключ.</p>
<ul>
<li><b>PK</b>: първичен ключ, <b>FK</b>: външен ключ, <b>UK</b>: уникална стойност.</li>
<li>Въпросителен знак след името (например <code>email?</code>) означава, че колоната може да е <code>NULL</code>.</li>
<li>Всички първични ключове са сурогатни (<code>BIGINT</code>, генерирани от базата), освен
<code>icd10_code.code</code> (естествен код от МКБ-10) и съставния ключ на <code>service_package_item</code>.</li>
<li>Имената на таблиците и колоните са на английски, в единствено число, с <code>snake_case</code>, като в кода.</li>
</ul>
<div class="legend">{LEGEND}</div>

<section class="fig"><h2>2.1. Хора, достъп и одит</h2><div class="svgwrap">{FIG1}</div>
<div class="cap">Фигура 1. Акаунти, служители, пациенти, график на служителите, известия и одит</div></section>
<section class="fig"><h2>2.2. Услуги, цени и записване на час</h2><div class="svgwrap">{FIG2}</div>
<div class="cap">Фигура 2. Каталог на услугите, цени във времето, пакети, часове и чакащ списък</div></section>
<section class="fig"><h2>2.3. Преглед и медицински данни</h2><div class="svgwrap">{FIG3}</div>
<div class="cap">Фигура 3. Преглед, диагноза, измервания, рецепти, лекарства, документи и прикачени файлове</div></section>
<section class="fig"><h2>2.4. Плащане и лаборатория</h2><div class="svgwrap">{FIG4}</div>
<div class="cap">Фигура 4. Фактури и сторно, редове на фактура, лабораторни поръчки и резултати</div></section>

<h2>3. Схема на базата данни</h2>
<p>Типовете са от <code>V1__schema.sql</code>. „да“ в колоната NULL означава, че стойността може да липсва.
Сумите са в евроцентове (<code>BIGINT</code>): 40,00 € се пази като 4000.</p>
{schema_html}

<h2>4. Връзки и кардиналност</h2>
<table class="rel"><thead><tr><th>Родител</th><th>Дете</th><th>Външен ключ</th><th>Кардиналност</th><th>Бележка</th></tr></thead>
<tbody>{rel_rows}</tbody></table>
<p>Нито един външен ключ няма <code>ON DELETE CASCADE</code>. Медицинските и финансовите записи не се трият:
час се отменя чрез статус, служител се деактивира, фактура се сторнира. Така базата не позволява да се изтрие
запис, от който зависи история.</p>

<h2>5. Ограничения, които пази базата</h2>
<ul>
<li><b>Без двойно записване.</b> <code>appointment.active_start</code> е изчислима колона: равна е на
<code>starts_at</code>, докато часът е <code>BOOKED</code> или <code>CONFIRMED</code>, и е <code>NULL</code> при
всеки друг статус. Ограничението <code>UNIQUE (doctor_id, active_start)</code> не позволява два активни часа при
един лекар в едно и също време (няколко <code>NULL</code> стойности са позволени). Отмененият час освобождава
мястото. Частичното застъпване (10:00–10:30 и 10:15–10:45) се проверява в сервиза, в транзакция, която заключва реда
на лекаря.</li>
<li><b>Уникални стойности:</b> потребителско име, отпечатък на ЕГН, кодове на услуги, пакети и изследвания, име на
лекарство, номера на рецепти, документи и фактури, код за проверка на документ, име на файл на диска.</li>
<li><b>Връзки едно към едно</b> са направени с <code>UNIQUE</code> върху външния ключ: акаунт ↔ служител,
акаунт ↔ пациент, час ↔ преглед, поръчка ↔ резултат.</li>
<li><b>Работно време:</b> <code>UNIQUE (staff_id, day_of_week)</code>, по един ред на ден.</li>
<li><b>ЕГН</b> не се пази като открит текст. <code>egn_encrypted</code> е шифровано с AES-GCM, а
<code>egn_hmac</code> е HMAC отпечатък с таен ключ, по който се търси. Обикновен хеш е отхвърлен, защото
възможните ЕГН-та са малко и хешът се разбива с проба на всички.</li>
<li><b>Суми</b> са цели числа в евроцентове, за да няма грешки от закръгляне с <code>DOUBLE</code>.</li>
<li><b>Номерата</b> на рецепти, документи и фактури идват от последователността <code>document_number_seq</code>,
която започва от 1000.</li>
<li><b>Одит:</b> индекс <code>idx_audit_patient (patient_id, occurred_at)</code> за справката „кой е отварял
картона на пациента“.</li>
</ul>

<h2>6. Нормализация</h2>
<p><b>1НФ.</b> Всяка колона съдържа една стойност. Алергиите, хроничните заболявания, измерванията, редовете на
рецепта и редовете на фактура са в отделни таблици, а не в списък в едно текстово поле. Кръвното налягане е в две
колони (<code>systolic</code>, <code>diastolic</code>), а не като текст „120/80“.</p>
<p><b>2НФ.</b> Всички таблици освен <code>service_package_item</code> имат прост първичен ключ, затова не може да има
зависимост от част от ключа. <code>service_package_item</code> има съставен ключ и няма други колони.</p>
<p><b>3НФ.</b> Няма транзитивни зависимости: името на диагнозата е в <code>icd10_code</code>, а не в прегледа;
ролята е само в <code>user_account</code>; цената е в <code>service_price</code>, а не в услугата; референтните
граници са в <code>lab_test_type</code>, а не в резултата.</p>
<div class="note"><b>Съзнателни копия (снимка на стойността към момент).</b> Три места пазят стойност, която може да
се изчисли, защото документът трябва да остане същият и след промяна на данните:
<ul>
<li><code>invoice_line.price_cents</code> и делът на пациента и на НЗОК: цените и покритието се променят, а издадена
фактура не бива да се променя.</li>
<li><code>invoice.total_cents</code>, <code>patient_part_cents</code>, <code>nhif_part_cents</code>: сумата на
редовете, записана при издаването. Пресмята се в една транзакция заедно с редовете.</li>
<li><code>lab_result.out_of_range</code>: оценката спрямо референтните граници към момента на въвеждане.</li>
</ul></div>

<h2>7. Уточнения спрямо първоначалния план</h2>
<p>При уточняването на схемата спрямо плана от 3 декември бяха направени следните промени:</p>
<table class="changes"><thead><tr><th>Какво</th><th>В плана</th><th>В уточнената схема</th><th>Защо</th></tr></thead>
<tbody>{changes_rows}</tbody></table>

</body></html>
"""

open(OUT_PATH, "w", encoding="utf-8").write(doc)
print("tables", len(TABLES), "columns", total_cols, "relations", len(RELATIONS))
