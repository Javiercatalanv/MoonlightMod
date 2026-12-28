"""Prepara lo que se publica: la ficha que lee el actualizador y las novedades.  ficha.py <mod.jar> <carpeta>"""
import hashlib, pathlib, re, sys

jar, sale = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
raiz = pathlib.Path(__file__).resolve().parent.parent
version = re.search(r'^mod_version=(.+)$', (raiz / 'gradle.properties').read_text(), re.M)[1].strip()
if version not in jar.name:
    sys.exit(f'{jar.name} no es la versión {version}')
novedades = re.search(rf'^## {re.escape(version)}\n(.*?)(?=^## |\Z)', (raiz / 'NOVEDADES.md').read_text('utf-8'), re.M | re.S)
if not novedades or not novedades[1].strip():
    sys.exit(f'Falta contar en NOVEDADES.md qué trae la {version}')
texto = novedades[1].strip()
linea = re.sub(r'^- ', '• ', texto, flags=re.M).replace('\\', '\\\\').replace('\n', '\\n')
sale.mkdir(parents=True, exist_ok=True)
(sale / 'moonlight.properties').write_text(
    f'version={version}\narchivo={jar.name}\nsha256={hashlib.sha256(jar.read_bytes()).hexdigest()}\npesa={jar.stat().st_size}\nnovedades={linea}\n', 'utf-8')
(sale / 'novedades.md').write_text(texto + '\n', 'utf-8')
print(version)
