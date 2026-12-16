# Multiplayer in DungeonDuol

## Hoe de multiplayer werkt

Twee spelers spelen elk op hun eigen computer. Beide games verbinden met de
DungeonDuol-server (`85.10.147.114`, poort `24556`, TCP).

```
 game A (knight)  <--TCP-->  server  <--TCP-->  game B (archer)
```

**De server** (`server/`) is een eenvoudige *relay*: hij kent de spelregels niet.

- De eerste speler die verbindt krijgt **slot 1 = knight**, de tweede **slot 2 = archer**.
  Samen zitten ze in een "kamer". Een derde en vierde speler krijgen een nieuwe kamer.
- Elk bericht is één regel tekst. Wat speler A stuurt, stuurt de server door naar
  speler B, en andersom.
- De server stuurt zelf alleen `WELCOME <slot>`, `PEER_JOINED` (de ander is er),
  `PEER_LEFT` (de ander is weg) en `FULL`.

**Het model: elke computer bestuurt zijn eigen speler.**

- Jij bestuurt alleen je eigen held, met de toetsen van speler 1
  (A/D lopen, W springen, SPATIE of muis aanvallen, B heavy, C/V abilities, Q heal, S block).
  Je eigen speler beweegt dus meteen, zonder vertraging.
- 30 keer per seconde stuurt je game de toestand van jouw speler (`S ...`):
  positie, kijkrichting, animatie, health, block, stun, heal-effect en pijlen.
  De andere game tekent daarmee jouw speler en schuift hem soepel naar de nieuwe plek.
- **De knight-speler (slot 1) is de host voor de vijanden.** Alleen die game rekent de
  skeletons uit en stuurt ze 20 keer per seconde naar de archer (`E ...`).
- Raak jij als archer een skeleton, dan stuurt je game de treffer naar de host
  (`SH <skeleton> <schade> ...`). De host past de schade toe.
- Raakt een skeleton op de host de archer, dan stuurt de host de schade naar de archer
  (`D <schade> <soort> <richting>`, plus knockback `K ...`). De archer rekent zijn eigen
  health uit, dus over je eigen health beslist altijd je eigen computer.
- Healen (Q) geneest de andere speler: daarvoor gaat `H <hoeveel>` naar de ander.
  Een pijlenregen gaat als `B ...` mee, zodat de ander hem ook ziet.

Zo hoeft niemand op het netwerk te wachten voor zijn eigen bewegingen, en is er toch
één plek (de host) die bepaalt wat de vijanden doen.

**Beperkingen:** valsspelen is niet tegengehouden (elke game vertrouwt de andere).
Het pauzemenu pauzeert alleen jouw eigen speler; pauzeert de host, dan staan de
skeletons ook stil. Na game over of via het pauzemenu wordt de verbinding gesloten;
"Restart" in het pauzemenu zoekt opnieuw een medespeler.

### Belangrijke bestanden

| Bestand | Wat het doet |
|---|---|
| `server/src/main/java/nl/saxion/dungeonduol/server/DungeonServer.java` | de server |
| `src/main/java/nl/saxion/game/network/NetConfig.java` | **adres en poort van de server** |
| `src/main/java/nl/saxion/game/network/NetClient.java` | verbinding van de game met de server |
| `src/main/java/nl/saxion/game/network/OnlineLobbyScreen.java` | wachtscherm na "ONLINE" in het menu |
| `src/main/java/nl/saxion/game/yourgamename/YourGameScreen.java` | versturen en verwerken van de berichten |
| `Player.java`, `GreatswordSkeleton.java` | `writeNetworkState` / `applyNetworkState` |

## Online spelen

1. Start de game en kies **ONLINE** in het hoofdmenu.
2. De game verbindt met de server en wacht op een tweede speler.
3. Zodra de tweede speler ook op ONLINE drukt, begint het spel.

### Lokaal testen (zonder de echte server)

Het adres staat in `NetConfig.java` (`DEFAULT_HOST`). Zonder iets te veranderen kun je
ook een ander adres meegeven met `-Ddungeonduol.host=localhost` of de omgevingsvariabele
`DUNGEONDUOL_HOST=localhost`.

In PowerShell, vanuit de projectmap:

```powershell
./gradlew build
```

Terminal 1, de server:

```powershell
java -jar server/build/libs/dungeonduol-server.jar
```

Terminal 2 en 3, twee games:

```powershell
$env:DUNGEONDUOL_HOST="localhost"; java -jar build/libs/your-game-1.0.0.jar
```

Kies in beide games **ONLINE**.

## De server op 85.10.147.114 zetten (stap voor stap)

Je logt in als `game` via SSH op poort **24656**. Het wachtwoord typ je zelf in;
zet het nergens in code of bestanden.

### Stap 1: inloggen

```bash
ssh -p 24656 game@85.10.147.114
```

### Stap 2a: de code ophalen met git clone

Op de server:

```bash
git clone -b "Input&Cooldown" <url-van-jullie-repository> dungeonduol
cd dungeonduol
```

Een privé-repository vraagt om je GitHub-naam en een *personal access token*.
Later bijwerken gaat met `git pull` in deze map.

### Stap 2b (in plaats van 2a): kopiëren met scp

Op je eigen computer, vanuit de map waar het project in staat:

```bash
scp -P 24656 -r DungeonDuol-1 game@85.10.147.114:~/dungeonduol
```

Let op: `scp` gebruikt een hoofdletter `-P` voor de poort, `ssh` een kleine `-p`.
Je hoeft alleen `server/`, `gradle/`, `gradlew`, `build.gradle` en `settings.gradle`
mee te sturen. De map `build/` en de plaatjes zijn niet nodig.

### Stap 3: installeren

Op de server, in de projectmap:

```bash
cd ~/dungeonduol
sudo bash server/install.sh
```

Het script:

1. bouwt de server met de Gradle-wrapper (`./gradlew :server:jar`); de eerste keer downloadt
   Gradle zichzelf, dat duurt een paar minuten,
2. maakt de systeemgebruiker `dungeonduol` (de server draait dus **niet** als root),
3. zet de jar in `/opt/dungeonduol/`,
4. maakt de service `dungeonduol` met `Restart=always` en `java -Xmx256m`,
5. zet de service aan, zodat hij ook na een herstart van de server vanzelf start.

Na een update (`git pull`) voer je hetzelfde commando opnieuw uit.

### Stap 4: controleren dat hij draait

```bash
ss -tuln | grep 24556
```

Je moet een regel zien met `tcp LISTEN ... 0.0.0.0:24556`. Er staat geen `udp`-regel,
want de server gebruikt alleen TCP.

```bash
systemctl status dungeonduol
journalctl -u dungeonduol -f
```

In het logboek zie je `DungeonDuol server luistert op 0.0.0.0:24556` en een regel per speler
die verbindt of weggaat. Stoppen met kijken: `Ctrl+C`.

Andere handige commando's:

```bash
sudo systemctl restart dungeonduol   # herstarten
sudo systemctl stop dungeonduol      # stoppen
journalctl -u dungeonduol --since "1 hour ago"
```

### Als het niet werkt

- **`ss` laat niets zien:** kijk met `journalctl -u dungeonduol -n 50` naar de foutmelding.
- **Bouwen stopt met "out of memory":** de server heeft maar 768 MB. Stop andere programma's,
  of maak tijdelijk een swapbestand:
  `sudo fallocate -l 1G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile`
- **De game zegt "Verbinden mislukt":** controleer dat de service draait en dat poort 24556
  open is. Staat `ufw` aan, dan zet `install.sh` de poort zelf open.
