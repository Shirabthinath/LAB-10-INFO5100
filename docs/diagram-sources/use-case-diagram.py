import math
W, H = 1490, 1160
NAVY, ORANGE, MUTED, LINE = "#151A2D", "#F26B1D", "#5C6070", "#8C8F9B"
FILL = {"owner": ("#E3F1E8", "#1D7048"), "student": ("#E4EBF7", "#2C4E8E"), "admin": ("#FDE7DA", "#B9440B"), "shared": ("#F0EDE6", "#6B6558")}
els = []

def esc(s): return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

def actor(x, y, name, sub):
    els.append(f'<g stroke="{NAVY}" stroke-width="3" fill="none" stroke-linecap="round">'
               f'<circle cx="{x}" cy="{y-34}" r="11" fill="#fff"/><line x1="{x}" y1="{y-23}" x2="{x}" y2="{y+8}"/>'
               f'<line x1="{x-22}" y1="{y-12}" x2="{x+22}" y2="{y-12}"/><line x1="{x}" y1="{y+8}" x2="{x-15}" y2="{y+34}"/>'
               f'<line x1="{x}" y1="{y+8}" x2="{x+15}" y2="{y+34}"/></g>')
    els.append(f'<text x="{x}" y="{y+56}" text-anchor="middle" font-size="16" font-weight="700" fill="{NAVY}">{esc(name)}</text>')
    els.append(f'<text x="{x}" y="{y+74}" text-anchor="middle" font-size="12" fill="{MUTED}">{esc(sub)}</text>')

uc = {}
links = []
def usecase(key, x, y, title, tag, kind, w=300, h=56):
    fill, stroke = FILL[kind]
    uc[key] = (x, y, w, h)
    els.append(f'<ellipse cx="{x}" cy="{y}" rx="{w/2}" ry="{h/2}" fill="{fill}" stroke="{stroke}" stroke-width="1.6"/>')
    if tag:
        els.append(f'<text x="{x}" y="{y-3}" text-anchor="middle" font-size="14.5" font-weight="700" fill="{NAVY}">{esc(title)}</text>')
        els.append(f'<text x="{x}" y="{y+14}" text-anchor="middle" font-size="11.5" fill="{stroke}">{esc(tag)}</text>')
    else:
        els.append(f'<text x="{x}" y="{y+5}" text-anchor="middle" font-size="14.5" font-weight="700" fill="{NAVY}">{esc(title)}</text>')

def edge_pt(key, tx, ty):
    x, y, w, h = uc[key]
    a, b = w / 2, h / 2
    dx, dy = tx - x, ty - y
    t = 1 / math.sqrt((dx / a) ** 2 + (dy / b) ** 2)
    return x + dx * t, y + dy * t

def link(ax, ay, key):
    x, y, w, h = uc[key]
    ex, ey = edge_pt(key, ax, ay)
    links.append(f'<line x1="{ax}" y1="{ay}" x2="{ex:.1f}" y2="{ey:.1f}" stroke="{LINE}" stroke-width="1.5"/>')

def include(src, dst, label="«include»"):
    sx, sy = edge_pt(src, uc[dst][0], uc[dst][1])
    ex, ey = edge_pt(dst, uc[src][0], uc[src][1])
    els.append(f'<line x1="{sx:.1f}" y1="{sy:.1f}" x2="{ex:.1f}" y2="{ey:.1f}" stroke="{MUTED}" stroke-width="1.5" stroke-dasharray="6 5" marker-end="url(#arrow)"/>')
    mx, my = (sx + ex) / 2, (sy + ey) / 2
    els.append(f'<text x="{mx:.1f}" y="{my-6:.1f}" text-anchor="middle" font-size="11.5" font-style="italic" fill="{MUTED}">{label}</text>')

# system boundary
els.append(f'<rect x="250" y="64" width="965" height="1000" rx="18" fill="#FFFFFF" stroke="{NAVY}" stroke-width="2"/>')
els.append(f'<text x="732" y="46" text-anchor="middle" font-size="22" font-weight="800" fill="{NAVY}" font-family="Georgia,serif">Proof. - Try before you hire</text>')

# group headers inside boundary
def band(y1, y2, label, color):
    els.append(f'<rect x="262" y="{y1}" width="941" height="{y2-y1}" rx="12" fill="{color}" opacity="0.35"/>')
    els.append(f'<text x="276" y="{y1+20}" font-size="12" font-weight="700" letter-spacing="1.2" fill="{MUTED}">{esc(label)}</text>')
band(76, 224, "ACCOUNTS (EVERY ROLE STARTS HERE)", "#F0EDE6")
band(236, 600, "CAMPUS TALENT NETWORK  -  STUDENTS", "#E4EBF7")
band(612, 1050, "SMALL BUSINESS NETWORK  -  BUSINESS OWNERS", "#E3F1E8")

# use cases: accounts
usecase("create", 440, 124, "Create account", "College email check verifies a student", "shared")
usecase("login", 440, 192, "Log in", "Menu is built from the user's role", "shared")
usecase("emailchk", 780, 124, "Check college email", "", "shared", w=220, h=48)

# students
usecase("browse", 440, 290, "Browse approved projects", "Only APPROVED projects are visible", "student")
usecase("pitch", 440, 358, "Send pitch with a link", "PITCH  to Business Owner  (crosses enterprises)", "student", w=350)
usecase("verified", 830, 358, "Check student is verified", "", "shared", w=230, h=48)
usecase("offer", 440, 426, "Accept or decline hire offer", "answers HIRE from Business Owner", "student")
usecase("myrating", 440, 494, "See my rating and pitch status", "average of completed jobs", "student")
usecase("repowner", 440, 562, "Report a business owner", "REPORT  to Trust and Safety  (crosses enterprises)", "student", w=350)

# owners
usecase("post", 440, 680, "Post a project", "POSTING  to Platform Admin", "owner")
usecase("manage", 440, 748, "Edit or delete own project", "only while PENDING or REJECTED", "owner")
usecase("review", 440, 816, "Review pitches", "open the student's link, reject a pitch", "owner")
usecase("hire", 440, 884, "Hire a student", "HIRE  to Student  (crosses enterprises)", "owner")
usecase("complete", 440, 952, "Complete and rate (1-5)", "marks the project COMPLETED", "owner")
usecase("repstudent", 440, 1020, "Report a student", "REPORT  to Trust and Safety  (crosses enterprises)", "owner", w=350)

# platform admin (right column)
usecase("users", 1060, 124, "Manage users (CRUD)", "create, read, update, disable, delete", "admin", w=280)
usecase("approve", 1060, 192, "Approve or reject projects", "work queue of POSTING requests", "admin", w=280)
usecase("chart", 1060, 260, "See projects by status", "bar chart", "admin", w=280)

# trust and safety
usecase("reports", 1060, 680, "Review reports", "work queue of REPORT requests", "admin", w=280)
usecase("dismiss", 1060, 748, "Dismiss a report", "account is left alone", "admin", w=280)
usecase("unverify", 1060, 816, "Remove student verification", "student can browse, cannot pitch", "admin", w=280)
usecase("disable", 1060, 884, "Disable an account", "user can no longer log in", "admin", w=280)
usecase("restore", 1060, 952, "Restore a restricted account", "active again, verified again", "admin", w=280)

# arrows / includes
include("create", "emailchk")
include("pitch", "verified")

# actors
actor(110, 160, "Visitor", "not logged in yet")
actor(110, 440, "Student", "Campus Talent Network")
actor(110, 860, "Business Owner", "Small Business Network")
actor(1355, 220, "Platform Admin", "ecosystem level")
actor(1355, 800, "Trust and Safety Admin", "ecosystem level")

for k in ("create", "login"): link(110, 160, k)
for k in ("browse", "pitch", "offer", "myrating", "repowner"): link(110, 440, k)
for k in ("post", "manage", "review", "hire", "complete", "repstudent"): link(110, 860, k)
for k in ("users", "approve", "chart"): link(1355, 220, k)
for k in ("reports", "dismiss", "unverify", "disable", "restore"): link(1355, 800, k)

# legend
lx, ly = 270, H - 36
for i, (name, kind) in enumerate([("Student side", "student"), ("Business Owner side", "owner"), ("Admin (Proof staff)", "admin"), ("Shared / check", "shared")]):
    fill, stroke = FILL[kind]
    x = lx + i * 190
    els.append(f'<ellipse cx="{x+14}" cy="{ly}" rx="14" ry="9" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
    els.append(f'<text x="{x+36}" y="{ly+5}" font-size="13" fill="{NAVY}">{name}</text>')
els.append(f'<line x1="{lx+780}" y1="{ly}" x2="{lx+830}" y2="{ly}" stroke="{MUTED}" stroke-width="1.5" stroke-dasharray="6 5" marker-end="url(#arrow)"/>')
els.append(f'<text x="{lx+840}" y="{ly+5}" font-size="13" fill="{NAVY}">include</text>')

svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" '
       f'font-family="Inter, Helvetica, Arial, sans-serif"><defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse">'
       f'<path d="M0,0 L10,5 L0,10 z" fill="{MUTED}"/></marker></defs><rect width="{W}" height="{H}" fill="#F7F5F0"/>' + "".join(els[:2]) + "".join(links) + "".join(els[2:]) + "</svg>")
open("use-case-diagram.svg", "w").write(svg)
print("ok")
