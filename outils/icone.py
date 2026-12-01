#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Dominos du quartier, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est Pinta, la pintade mascotte, qui tient le double-six (le même dessin que dans le jeu, voir
ui/components/Mascot.kt) : pas de texte, lisible à 48 px. `--saison` ajoute la variante de fin d'année
(un foulard de fête noué et une guirlande de perles).
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#3B2414"
ACTION = "#0F7173"
ACTION_LIGHT = "#3A9A9C"
SAND = "#FAF0DC"
BODY = "#5B6478"
BODY_DARK = "#3F4658"
PEARL = "#F4F1EA"
HEAD = "#9FCBEB"
HEAD_DARK = "#5E93C2"
NECK = "#7FB6E0"
CASQUE = "#C98A4B"
BEAK = "#E7B66A"
WATTLE = "#D9412B"
LEG = "#E08A3A"
TILE = "#FFFAEC"
TILE_EDGE = "#D5C39E"
PIP = "#26170C"

PEARLS = [(30, 50), (38, 46), (64, 46), (72, 50), (26, 60), (34, 56), (68, 56), (76, 60),
          (30, 70), (38, 76), (64, 76), (72, 70), (44, 82), (58, 82)]


def double_six(cx: float, cy: float, u: float) -> str:
    """Le double-six debout, de côté court [u], centré en (cx, cy)."""
    w, h = u, 2 * u
    out = (f'<rect x="{cx - w / 2}" y="{cy - h / 2}" width="{w}" height="{h}" rx="{u * .16}" fill="{TILE_EDGE}"/>'
           f'<rect x="{cx - w / 2 + u * .035}" y="{cy - h / 2 + u * .035}" width="{w - u * .07}" height="{h - u * .1}" '
           f'rx="{u * .13}" fill="{TILE}"/>'
           f'<line x1="{cx - w / 2 + u * .14}" y1="{cy}" x2="{cx + w / 2 - u * .14}" y2="{cy}" stroke="{PIP}" '
           f'stroke-width="{u * .04}" opacity=".55"/>')
    for half in (-u / 2, u / 2):
        for dx in (-1, 1):
            for dy in (-1, 0, 1):
                out += f'<circle cx="{cx + dx * u * .26}" cy="{cy + half + dy * u * .26}" r="{u * .085}" fill="{PIP}"/>'
    return out


def pinta(saison: bool = False) -> str:
    """Pinta dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse)."""
    legs = "".join(
        f'<path d="M{x} 78V92M{x} 92l-5 2M{x} 92l5 2" stroke="{LEG}" stroke-width="3.500" stroke-linecap="round" fill="none"/>'
        for x in (40, 58)
    )
    pearls = "".join(f'<circle cx="{x}" cy="{y}" r="1.700" fill="{PEARL}"/>' for x, y in PEARLS)
    eyes = "".join(
        f'<circle cx="{x}" cy="25" r="5" fill="#fff"/><circle cx="{x}" cy="25" r="2.600" fill="{INK}"/>'
        f'<circle cx="{x - .9}" cy="24" r=".900" fill="#fff"/>'
        for x in (43, 59)
    )
    head = (
        f'<ellipse cx="51" cy="37" rx="11" ry="11" fill="{NECK}"/>'
        f'<ellipse cx="51" cy="27" rx="18" ry="15" fill="{HEAD_DARK}"/>'
        f'<ellipse cx="51" cy="27" rx="16.500" ry="13.500" fill="{HEAD}"/>'
        f'<path d="M44 15Q50 -1 58 15Z" fill="{CASQUE}"/>'
        f'<path d="M46 31H56L51 38Z" fill="{BEAK}"/>'
        f'<ellipse cx="44.500" cy="38.500" rx="3.500" ry="4.500" fill="{WATTLE}"/>'
        f'<ellipse cx="57.500" cy="38.500" rx="3.500" ry="4.500" fill="{WATTLE}"/>'
    )
    fete = ""
    if saison:
        # Le foulard de fête, noué sur le casque, et une guirlande de perles sur la poitrine.
        fete = (
            '<path d="M35 20Q51 6 67 20Q51 14 35 20Z" fill="#D9412B"/>'
            '<path d="M64 17l9-6-2 9z" fill="#D9412B"/><path d="M64 17l10 2-7 5z" fill="#F2A81D"/>'
            '<circle cx="42" cy="15" r="1.400" fill="#FFC53D"/><circle cx="51" cy="11" r="1.400" fill="#FFC53D"/>'
            '<circle cx="60" cy="15" r="1.400" fill="#FFC53D"/>'
        ) + "".join(
            f'<circle cx="{30 + i * 6}" cy="{50 + abs(i - 3.5) * -1.4 + 6}" r="1.800" fill="{c}"/>'
            for i, c in enumerate(("#FFC53D", "#D9412B", "#FFFAEC", "#3A9A9C", "#FFC53D", "#D9412B", "#FFFAEC", "#3A9A9C"))
        )
    return (
        '<ellipse cx="50" cy="94" rx="30" ry="4" fill="#301808" opacity=".2"/>'
        + legs
        + f'<ellipse cx="51" cy="63" rx="33" ry="23" fill="{BODY_DARK}"/>'
        f'<ellipse cx="51" cy="62.500" rx="31" ry="21" fill="{BODY}"/>'
        + pearls
        + f'<ellipse cx="32" cy="63" rx="10" ry="13" fill="{BODY_DARK}"/><ellipse cx="70" cy="63" rx="10" ry="13" fill="{BODY_DARK}"/>'
        + double_six(51, 63, 14)
        + head
        + eyes
        + fete
    )


def fond(shape: str) -> str:
    """Fond bleu-vert en dégradé (la couleur d'action du jeu), avec un halo clair derrière Pinta."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Pinta centrée, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{pinta(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Pinta dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Pinta seule, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
