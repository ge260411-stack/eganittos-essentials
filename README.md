# Eganitto's Essentials (Minecraft 1.21.11 – Fabric)

Eine moderne, saubere **Fabric-Client-Mod für Minecraft 1.21.11** mit zeitgemäßem Neon-/Glassmorphism-Menü, Live-Suchleiste, frei wählbarer Öffnen-Taste, eingebautem **Texturen-Paket-Designer („Texturen-Studio“)**, Drag-&-Drop HUD-Editor, Quick-Commands und legitimen PvP-/QoL-Modulen.

---

## Features

### 1. Modernes Menü mit Live-Suche & frei wählbarem Keybind
- **Standard-Taste:** `Rechts-Shift` (jederzeit änderbar direkt im Tab **Design & Tasten** oder in den Minecraft-Steuerungseinstellungen – unterstützt Tastatur & Maustasten).
- **Fallback-Befehle im Chat:** `/eganitto` oder `/ee`.
- **Globale Live-Suchleiste:** Filtert in Echtzeit Module, Textur-Ziele, Vorlagen und Quick-Commands.
- **6 Akzentfarben:** *Cyber Cyan*, *Neon Purple*, *Emerald Mint*, *Sunset Orange*, *Crimson Rose* und *Solar Gold* + anpassbare Menü-Deckkraft.

### 2. Integriertes Texturen-Studio (Texturen-Paket-Designer)
Inspiriert von Style-Managern wie *Bauloo Styles* – komplett eingebaut im Menü:
- **Interaktiver Pixel-Editor:**
  - Unterstützt **16×16** und **32×32** Auflösung mit Transparenz-Schachbrett, Pixel-Raster und Live-Vorschau.
  - Werkzeuge: **Pinsel**, **Radierer**, **Fülleimer**, **Pipette** (auch Rechtsklick), **Linie**, **Spiegel-Modus** (horizontale Symmetrie), **Rückgängig/Wiederholen** (`Strg+Z` / `Strg+Y`), **Vanilla-Textur laden** und **Leeren**.
  - RGB- & Alpha-Farbregler + 16 Schnell-Farbfelder.
- **5 komplette Style-Packs (1-Klick-Vorlagen):**
  - *Neon Cyber*, *Crimson PvP*, *Emerald Royal*, *Galaxy Amethyst*, *Minimal Clean* (inkl. Kurzschwertern, Katanas, Totems, Enderperlen, Endkristallen, Seelenankern, umrandeten Erzen, Clean Glas & Low-Fire).
- **12 sofort nutzbare Einzelvorlagen** zum Weiterpixeln direkt auf der Leinwand.
- **Eigene fertige `.png`-Texturen importieren:**
  - Einfach eine `.png`-Datei per **Drag & Drop** ins Minecraft-Fenster ziehen, oder Dateien in `config/eganittos_essentials/imports/` ablegen.
- **Live Resource-Pack Builder:**
  - Speichert alles als vollwertiges Minecraft-1.21.11-Resource-Pack (`pack.mcmeta` mit `min_format`/`max_format: 75`) in `resourcepacks/`.
  - **„Anwenden & Live-Reload“** aktiviert das Pack sofort im Spiel.
  - **„ZIP Export“** erstellt eine teilbare `.zip`-Datei im `resourcepacks`-Ordner.

### 3. Legitime PvP- & QoL-Module (serverkonform)
- **HUD-Widgets** (alle frei verschiebbar im interaktiven **HUD-Editor**):
  - **FPS & Ping HUD** (inkl. Sprint-Indikator)
  - **Koordinaten & Biom HUD** (inkl. Blickrichtung & Overworld/Nether-Umrechnung)
  - **Keystrokes & Live-CPS HUD** (WASD, LMB/RMB CPS, Space)
  - **Rüstungs- & Haltbarkeits-HUD** (mit farbiger Prozent-Anzeige)
  - **Trank-Effekte HUD** (mit Restzeit)
  - **Ziel-Info HUD** (Name & Lebensbalken für anvisierte Ziele im Sichtfeld)
  - **Uhrzeit & Ingame-Tag HUD**
- **Visual & Komfort:**
  - **Low Fire Overlay** (einstellbare Höhe für klare Sicht im PvP)
  - **Fullbright** (per Taste `G` oder im Menü umschaltbar)
  - **No Hurt Cam** (entfernt Kamera-Wackeln bei Schaden)
  - **Custom Crosshair** (Kreuz, Kreuz+Punkt, Punkt, Kreis, Dynamisch)
  - **Time Changer** (lokale visuelle Tageszeit: Morgen, Mittag, Sonnenuntergang, Mitternacht, Morgengrauen)
  - **Toggle Sprint** (Taste `I`)
  - **Smooth Zoom** (Taste `C` halten, Mausrad ändert Zoomstufe)
- **Quick-Commands** (inspiriert von *Invsee QuickCmd*):
  - 6 frei konfigurierbare Schnellbefehle (Standard: `/invsee {player}`, `/tpa {player}`, `/msg {player} Hey!`, `/spawn`, `/home`, `/ec`), 4 davon direkt auf Tasten legbar.
  - `{player}` wird automatisch durch den Spieler im Fadenkreuz ersetzt.

---

## Installation

1. Installiere **Minecraft 1.21.11** mit **Fabric Loader** (`>= 0.18.1`) und **Fabric API** (`0.141.6+1.21.11`).
2. Lege die gebaute `.jar`-Datei aus `build/libs/eganittos-essentials-1.0.0.jar` in deinen `.minecraft/mods`-Ordner.
3. Optional kannst du deine anderen Mods (z. B. *Bauloo Styles*, *Invsee QuickCmd*, *Keymacro*, *Mod Menu*, *Sodium*) einfach parallel im `mods`-Ordner lassen – **Eganitto's Essentials** erkennt sie im Menü unter *Design & Tasten*.

---

## Selbst bauen

Voraussetzung: **Java 21 (JDK 21)**

```bash
./gradlew build
```

Die fertige Mod-JAR liegt anschließend unter:
`build/libs/eganittos-essentials-1.0.0.jar`

---

## Lizenz

MIT License – siehe [LICENSE](LICENSE).
