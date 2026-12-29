"""Los meteoritos de Aelyra: las mismas texturas de los cometas del mod, llevadas a los colores del estudio v4 (roca oscura, vetas y cola de fuego).
La transparencia y el dibujo no cambian.   python3 arte/aelyra/fases/fuego.py"""
from pathlib import Path
import numpy as np
from PIL import Image
T = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/moonlight_cielo/textures'
FUEGO = [(0, (30, 9, 20)), (.30, (122, 32, 34)), (.52, (226, 88, 30)), (.74, (255, 170, 62)), (.90, (255, 226, 140)), (1, (255, 250, 230))]
ROCA = [(0, (22, 10, 22)), (.24, (70, 30, 44)), (.42, (118, 52, 56)), (.56, (232, 104, 36)), (.76, (255, 188, 84)), (1, (255, 240, 200))]
for cual, rampa in (('roca', ROCA), ('plasma', FUEGO), ('halo', FUEGO), ('impacto', FUEGO), ('onda', FUEGO)):
    x = np.array(Image.open(T / f'environment/meteorito_{cual}.png').convert('RGBA')).astype(float)
    # Lo saturado también cuenta como claro: así las vetas moradas quedan encendidas.
    claro = x[:, :, :3].max(2) / 255 * .75 + x[:, :, :3].mean(2) / 255 * .25
    hay = x[:, :, 3] > 0
    claro = np.clip((claro - claro[hay].min()) / max(1e-6, claro[hay].max() - claro[hay].min()), 0, 1)
    for c in range(3): x[:, :, c] = np.interp(claro, [p for p, _ in rampa], [q[c] for _, q in rampa])
    x[~hay, :3] = 0
    Image.fromarray(x.round().astype('uint8')).save(T / f'entity/aelyra_meteorito_{cual}.png', optimize=True)
    print(cual, x.shape)
