# EntityCounting

Eine kleine **Fabric-Client-Mod für Minecraft 26.4.1 und 1.21.11**, die beim Bauen von Farmen hilft.
Sie zählt die Entities, die du sehen kannst, und zeigt die Zahlen in einem kleinen Overlay an:

- **Angeleint:** wie viele Tiere gerade an dir angeleint sind
- **Im Bereich:** wie viele in einem festgelegten Bereich sind (Kugel um dich oder feste Box)
- **Sichtbar:** wie viele du insgesamt gerade siehst
- bei mehreren Typen zusätzlich eine Aufschlüsselung pro Entity-Typ

Mit einem Filter legst du fest, welche Entity-Typen gezählt werden, zum Beispiel nur Schafe.

![HUD](docs/hud.png)

## Fair Play

Die Mod ist bewusst so gebaut, dass sie keinen unfairen Vorteil verschafft:

- **Nur was du siehst:** Gezählt wird nur, wozu du freie Sicht hast. Was hinter Wänden, in Höhlen
  oder unter Blöcken ist, wird nicht mitgezählt. Durchsichtige Blöcke wie Glas, Laub, Zäune oder
  Gitter blockieren die Sicht nicht. Das gilt auch für angeleinte Tiere.
- **Höchstens 128 Blöcke** Entfernung, unsichtbare Entities zählen nicht.
- **Keine Spieler:** Spieler werden nie gezählt und lassen sich auch nicht zum Filter hinzufügen.
- **Rein clientseitig:** Die Mod schickt keine eigenen Pakete an den Server. Alle `/entcount`-Befehle
  laufen nur bei dir.
- **Keine Automatisierung:** kein Auto-Farming, kein automatisches Anleinen, keine Makros.
- **Kein ESP:** nichts wird hervorgehoben oder durch Wände angezeigt, es gibt nur die Zahlen.

Die Sichtprüfung steckt in
[`LineOfSight.java`](src/main/java/io/github/dukennstyuma/entitycounting/LineOfSight.java).

## Befehle

| Befehl | Wirkung |
| --- | --- |
| `/entcount` | Hilfe anzeigen |
| `/entcount filter add <entity>` | Entity-Typ zum Filter hinzufügen, z. B. `/entcount filter add sheep` |
| `/entcount filter remove <entity>` | Entity-Typ aus dem Filter entfernen |
| `/entcount filter clear` | Filter leeren: dann werden alle Mobs gezählt |
| `/entcount filter list` | Filter anzeigen |
| `/entcount area radius <blöcke>` | Bereich = Kugel um dich (1–128 Blöcke) |
| `/entcount area pos1` / `/entcount area pos2` | Ecke einer Box an deiner aktuellen Position setzen |
| `/entcount area box x1 y1 z1 x2 y2 z2` | Box per Koordinaten festlegen |
| `/entcount area off` | Bereich ausschalten |
| `/entcount area` | aktuellen Bereich anzeigen |
| `/entcount hud` / `/entcount hud on` / `/entcount hud off` | Anzeige umschalten |
| `/entcount hud corner <top_left\|top_right\|bottom_left\|bottom_right>` | Ecke der Anzeige wählen |
| `/entcount status` | aktuelle Zahlen im Chat ausgeben |

`/entitycounting` funktioniert genauso wie `/entcount`. Unter *Optionen → Steuerung → Tastenbelegung →
EntityCounting* kannst du eine Taste zum Ein- und Ausblenden der Anzeige festlegen (standardmäßig
nicht belegt). Die Einstellungen werden in `config/entitycounting.json` gespeichert.

## Installation

Es gibt eine `.jar` pro Minecraft-Version. Die Versionsnummer steht im Dateinamen:

| Minecraft | Datei | Java |
| --- | --- | --- |
| 26.4.1 | `entitycounting-<version>+mc26.4.1.jar` | 25 |
| 1.21.11 | `entitycounting-<version>+mc1.21.11.jar` | 21 |

Die fertigen Dateien liegen im Ordner [`downloads/`](downloads). Datei öffnen und rechts oben auf das Download-Symbol klicken.

1. [Fabric Loader](https://fabricmc.net/use/) (0.20.1 oder neuer) für deine Minecraft-Version installieren
2. [Fabric API](https://modrinth.com/mod/fabric-api) für dieselbe Version in den `mods`-Ordner legen
3. Die passende `entitycounting-…jar` in den `mods`-Ordner legen

## Selbst bauen

Zum Bauen brauchst du Java 25 (auch für die 1.21.11-Version).

```sh
./gradlew build collectJars
```

Die fertigen Mods für beide Versionen liegen danach in `build/libs/`.

### Aufbau des Projekts

| Ordner | Inhalt |
| --- | --- |
| `src/common` | gemeinsamer Code für alle Versionen: Zählen, Sichtprüfung, Befehle, Einstellungen, HUD-Layout |
| `src/commonGametest` | gemeinsamer Ingame-Test |
| `versions/26.4.1`, `versions/1.21.11` | nur das Versionsabhängige: Einstiegspunkt (Taste, HUD-Zeichnen), `Compat`, `fabric.mod.json` |

### Automatischer Ingame-Test

```sh
./gradlew :mc-26.4.1:runClientGameTest
./gradlew :mc-1.21.11:runClientGameTest
```

Der Test startet Minecraft, baut in einer Superflat-Welt eine kleine Szene auf (Schafe im Freien,
hinter einer Steinwand, hinter Glas, in einer geschlossenen Steinbox, ein angeleintes Schaf und eine
Kuh) und prüft über die echten `/entcount`-Befehle, dass die Zahlen stimmen.

## Lizenz

MIT, siehe [LICENSE](LICENSE).
