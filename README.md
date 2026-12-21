# EntityCounting

Eine kleine **Fabric-Client-Mod für Minecraft 26.4.1**, die beim Bauen von Farmen hilft.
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

1. [Fabric Loader](https://fabricmc.net/use/) (0.20.1 oder neuer) für Minecraft 26.4.1 installieren
2. [Fabric API](https://modrinth.com/mod/fabric-api) für 26.4.1 in den `mods`-Ordner legen
3. `entitycounting-<version>.jar` in den `mods`-Ordner legen

## Selbst bauen

Du brauchst Java 25.

```sh
./gradlew build
```

Die fertige Mod liegt danach in `build/libs/entitycounting-<version>.jar`.

### Automatischer Ingame-Test

```sh
./gradlew runClientGameTest
```

Der Test startet Minecraft, baut in einer Superflat-Welt eine kleine Szene auf (Schafe im Freien,
hinter einer Steinwand, hinter Glas, in einer geschlossenen Steinbox, ein angeleintes Schaf und eine
Kuh) und prüft über die echten `/entcount`-Befehle, dass die Zahlen stimmen.

## Lizenz

MIT, siehe [LICENSE](LICENSE).
