"""按 ic_module.xml 的几何在 PIL 上重绘，输出 512 预览，仅用于确认布局。"""
from PIL import Image, ImageDraw

S = 512
K = S / 108.0

def P(x, y):
    return (x * K, y * K)

# 对角渐变背景
img = Image.new("RGB", (S, S))
px = img.load()
c0 = (31, 143, 239)
c1 = (91, 91, 214)
for yy in range(S):
    for xx in range(S):
        t = (xx + yy) / (2 * S)
        px[xx, yy] = tuple(round(c0[i] + (c1[i] - c0[i]) * t) for i in range(3))

# 圆角 mask
mask = Image.new("L", (S, S), 0)
md = ImageDraw.Draw(mask)
md.rounded_rectangle([0, 0, S - 1, S - 1], radius=22 * K, fill=255)
bg = Image.new("RGB", (S, S), (255, 255, 255))
bg.paste(img, (0, 0), mask)
img = bg
d = ImageDraw.Draw(img, "RGBA")

# 涟漪
for cx, cy, r, a in [(73, 75, 9, 140), (73, 75, 14, 77)]:
    d.ellipse([P(cx - r, cy - r), P(cx + r, cy + r)], outline=(255, 255, 255, a), width=2)

# 白色圆钮
d.ellipse([P(24, 20), P(84, 80)], fill=(255, 255, 255, 255))
# 播放三角
d.polygon([P(46, 39), P(65, 50), P(46, 61)], fill=(31, 111, 239, 255))

# 蓝牙符号（左上，白色剪影近似）
bt = [(12, 2), (17.5, 7.5), (12, 12.5), (17.5, 16.5), (12, 22), (12, 17.3),
      (6.5, 22), (8, 20.5), (12, 16.5), (12, 12)]
bt = [(9 + x * 0.95, 9 + y * 0.95) for x, y in bt]
d.polygon([P(x, y) for x, y in bt], fill=(255, 255, 255, 255))

# 手指
d.line([P(100, 102), P(75, 75)], fill=(243, 198, 168, 255), width=int(17 * K))
d.ellipse([P(66.5, 66.5), P(83.5, 83.5)], fill=(243, 198, 168, 255))
d.ellipse([P(71, 70.5), P(78, 73.5)], fill=(251, 227, 214, 255))

out = r"C:\Users\wen\Doubao\chats\2026-12-10\new-chat\MediaKeyFix\dist\icon_preview.png"
img.save(out)
print(out)
