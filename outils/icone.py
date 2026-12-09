#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Huit du maquis, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Margo, le margouillat mascotte, qui brandit un 8 (mêmes couleurs que
ui/components/Mascot.kt) : pas de texte, lisible à 48 px. La variante de fin d’année (bonnet de fête, ruban sur la carte) est
rendue à côté, dans vitrine/.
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

INK = "#2B1B33"
HEAD = "#F28A2E"
HEAD_DARK = "#C0611A"
CREST = "#E0482B"
BODY = "#3B6FD0"
BODY_DARK = "#274C93"
EIGHT = "#7E3AA0"
ACTION = "#7E3AA0"
ACTION_LIGHT = "#A564C4"
CARD = "#FFFBF3"
CARD_EDGE = "#D9C9AE"


def carte(saison: bool) -> str:
    """Le 8 que Margo brandit, penché, en bas à droite (l'objet signature du jeu)."""
    ruban = ""
    if saison:
        ruban = '<path d="M20 0V34M0 29H24" stroke="#1E9450" stroke-width="3"/>'
    return (
        '<g transform="translate(60 52) rotate(14)">'
        f'<rect x="-1.500" y="-1.500" width="27" height="37" rx="4.500" fill="{CARD_EDGE}"/>'
        f'<rect width="24" height="34" rx="3.500" fill="{CARD}"/>'
        + ruban
        + f'<circle cx="12" cy="11.500" r="4.800" fill="none" stroke="{EIGHT}" stroke-width="2.800"/>'
        f'<circle cx="12" cy="22.500" r="5.600" fill="none" stroke="{EIGHT}" stroke-width="2.800"/>'
        "</g>"
    )


def margo(saison: bool = False) -> str:
    """Le visage de Margo en gros plan (mêmes couleurs que Mascot.kt, humeur joyeuse), dans un repère 100 x 100."""
    crete = "".join(f'<circle cx="{38 + i * 12}" cy="{15 - (3 if i == 1 else 0)}" r="5.400" fill="{CREST}"/>' for i in range(3))
    yeux = "".join(
        f'<circle cx="{x}" cy="40" r="12" fill="{HEAD_DARK}"/><circle cx="{x}" cy="40" r="10" fill="#fff"/>'
        f'<circle cx="{x}" cy="40" r="5.400" fill="{INK}"/><circle cx="{x - 2}" cy="37.800" r="1.900" fill="#fff"/>'
        for x in (26, 74)
    )
    bonnet = ""
    if saison:
        # Fin d'année : un bonnet de fête en pagne, pompon clair, à la place de la crête.
        crete = ""
        bonnet = (
            '<path d="M30 21Q50 -8 76 6L72 22Z" fill="#AE1D24"/>'
            '<path d="M44 12L52 20M56 6L64 16M66 3L70 10" stroke="#FFC53D" stroke-width="2.400" stroke-linecap="round"/>'
            '<circle cx="78" cy="6" r="5.500" fill="#FFF3C4"/>'
            '<rect x="26" y="17" width="50" height="8" rx="4" fill="#FFF3C4"/>'
        )
    return (
        '<ellipse cx="50" cy="93" rx="34" ry="4" fill="#1A0D24" opacity=".22"/>'
        f'<ellipse cx="50" cy="86" rx="26" ry="14" fill="{BODY_DARK}"/>'
        f'<ellipse cx="50" cy="87" rx="23.500" ry="12" fill="{BODY}"/>'
        + crete
        + f'<ellipse cx="50" cy="47" rx="42" ry="33" fill="{HEAD_DARK}"/>'
        f'<ellipse cx="50" cy="46.500" rx="39.500" ry="30.500" fill="{HEAD}"/>'
        '<ellipse cx="38" cy="25" rx="14" ry="4" fill="#fff" opacity=".25"/>'
        + bonnet
        + f'<ellipse cx="17" cy="57" rx="8" ry="5" fill="{CREST}" opacity=".4"/>'
        f'<ellipse cx="83" cy="57" rx="8" ry="5" fill="{CREST}" opacity=".4"/>'
        + yeux
        + f'<path d="M34 58Q50 72 66 58" stroke="{INK}" stroke-width="3.400" fill="none" stroke-linecap="round"/>'
        f'<circle cx="44" cy="49" r="1.400" fill="{HEAD_DARK}"/><circle cx="56" cy="49" r="1.400" fill="{HEAD_DARK}"/>'
        + carte(saison)
        + f'<ellipse cx="54" cy="77" rx="5" ry="4" fill="{BODY}"/>'
    )


def fond(shape: str) -> str:
    """Fond violet (la couleur d'action du jeu) en dégradé, avec un halo clair derrière Margo."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Margo centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{margo(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Margo dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Margo seul, dans le disque central du canevas."""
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

LOGO = ROOT / "outils/icone-vitrine.webp"


def logo_vitrine() -> None:
    """L'icône du lanceur (Android, iOS, vitrine) : le logo peint choisi pour la vitrine, en pleine icône.

    Sur Android, il remplit tout le premier plan adaptatif (108 dp) : le lanceur n'en montre que le centre.
    """
    logo = Image.open(LOGO).convert("RGB")
    for name, k in DENSITIES.items():
        out = RES / f"mipmap-{name}/ic_launcher_foreground.webp"
        logo.resize((round(108 * k),) * 2, Image.LANCZOS).save(out, "WEBP", quality=92, method=6)
    logo.resize((1024, 1024), Image.LANCZOS).save(IOS / "AppIcon.appiconset/AppIcon-512@2x.png", "PNG", optimize=True)
    for size in (512, 48):
        logo.resize((size, size), Image.LANCZOS).save(VITRINE / f"icone-{size}.png", "PNG", optimize=True)


if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    rendre(jobs)
    logo_vitrine()
    print(f"{len(jobs)} images écrites")
