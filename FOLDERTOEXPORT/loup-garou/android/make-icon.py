#!/usr/bin/env python3
"""Génère l'icône de l'appli : lune sur ciel nocturne + silhouette de loup hurlant (dessin original géométrique)."""
import math
import os
from PIL import Image, ImageDraw

S = 512
img = Image.new('RGBA', (S, S))
d = ImageDraw.Draw(img)

# Fond : dégradé radial nuit (indigo -> violet sombre)
cx, cy = S * 0.5, S * 0.42
maxr = math.hypot(S, S)
for y in range(S):
    for x in range(0, S, 4):
        pass  # (rempli par cercles ci-dessous, plus rapide)
for r in range(int(maxr), 0, -4):
    t = r / maxr
    col = (int(26 + 30 * (1 - t)), int(26 + 15 * (1 - t)), int(62 + 40 * (1 - t)), 255)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)

# Coins arrondis (masque)
mask = Image.new('L', (S, S), 0)
md = ImageDraw.Draw(mask)
md.rounded_rectangle([0, 0, S, S], radius=90, fill=255)

# Étoiles
import random
random.seed(7)
for _ in range(40):
    x, y = random.randint(10, S - 10), random.randint(10, int(S * 0.55))
    r = random.choice([1, 1, 2])
    d.ellipse([x - r, y - r, x + r, y + r], fill=(230, 230, 255, random.randint(120, 220)))

# Lune
mx, my, mr = S * 0.68, S * 0.30, S * 0.17
d.ellipse([mx - mr * 1.5, my - mr * 1.5, mx + mr * 1.5, my + mr * 1.5], fill=(240, 238, 220, 26))
d.ellipse([mx - mr * 1.22, my - mr * 1.22, mx + mr * 1.22, my + mr * 1.22], fill=(240, 238, 220, 40))
d.ellipse([mx - mr, my - mr, mx + mr, my + mr], fill=(238, 235, 215, 255))
d.ellipse([mx - mr * .45, my - mr * .3, mx - mr * .1, my + mr * .05], fill=(215, 212, 190, 255))
d.ellipse([mx + mr * .15, my + mr * .25, mx + mr * .45, my + mr * .55], fill=(220, 217, 195, 255))

# Colline
d.ellipse([-S * 0.35, S * 0.72, S * 1.35, S * 1.55], fill=(14, 12, 30, 255))

# Silhouette de loup hurlant (polygone original)
w = [
    (0.300, 0.780),  # arrière-train bas
    (0.295, 0.640),  # dos arrière
    (0.330, 0.560),  # creux du dos
    (0.400, 0.520),  # épaules
    (0.435, 0.430),  # cou
    (0.440, 0.350),  # gorge haute
    (0.475, 0.280),  # menton
    (0.560, 0.215),  # museau levé (pointe)
    (0.520, 0.300),  # dessus du museau
    (0.505, 0.360),  # front
    (0.545, 0.320),  # oreille pointue
    (0.520, 0.400),  # arrière crâne
    (0.500, 0.480),  # nuque
    (0.480, 0.560),  # dos
    (0.470, 0.640),  # bas du dos
    (0.500, 0.780),  # patte avant
    (0.455, 0.780),
    (0.440, 0.680),
    (0.400, 0.680),
    (0.390, 0.780),
    (0.345, 0.780),
]
d.polygon([(x * S, y * S) for (x, y) in w], fill=(8, 6, 20, 255))
# Queue
d.polygon([(0.300 * S, 0.700 * S), (0.215 * S, 0.660 * S), (0.185 * S, 0.700 * S),
           (0.260 * S, 0.740 * S), (0.300 * S, 0.760 * S)], fill=(8, 6, 20, 255))

img.putalpha(mask)

out_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'res', 'mipmap')
os.makedirs(out_dir, exist_ok=True)
img.resize((192, 192), Image.LANCZOS).save(os.path.join(out_dir, 'ic_launcher.png'))
img.save(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icon-512.png'))
print('icone OK ->', out_dir)
