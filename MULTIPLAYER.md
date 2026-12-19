# Multiplayer in DungeonDuol

## Hoe de multiplayer werkt

Twee tot vier spelers spelen elk op hun eigen computer. Alle games verbinden met de
DungeonDuol-server (`85.10.147.114`, poort `24556`, TCP).

```
 game P1  --\                /--  game P3
             >-- server --- <
 game P2  --/                \--  game P4
```

**De server** (`server/`) is een eenvoudige *relay*: hij kent de spelregels niet.

- De ene speler **host**: de server maakt een lobby met een **lobbycode** van 4 tekens
  (bijvoorbeeld `K7QF`). De anderen **joinen** met die code. Zonder code kom je er niet in.
  Een lobby heeft maximaal 4 spelers; ze krijgen een spelernummer (slot 1 t/m 4).
- Zit je 60 seconden alleen in een lobby, dan sluit hij. Rechtsboven zie je de tijd aftellen.
  Komt er iemand bij, dan verdwijnt de teller. (De server verbreekt daarnaast een verbinding
  die 15 seconden helemaal niets stuurt; de game stuurt daarom elke 2 seconden `PING`.)
- In de lobby kiest iedereen op het **karakterscherm** een karakter. Een karakter kan
  maar door één speler gekozen worden: de server weigert een dubbele keuze (`DENIED`).
- De **host** is de speler met het laagste nummer. De host start het spel (ENTER of de
  START-knop) zodra minstens 2 spelers een karakter hebben. Spelers zonder karakter gaan
  dan naar een nieuwe lobby (`BENCHED`).
- Tijdens het spel stuurt de server elk bericht door naar de andere spelers in de lobby,
  met het nummer van de afzender ervoor: `@2 S ...` komt van speler 2.

Berichten van de server: `WELCOME <slot> <lobbycode>`, `NOLOBBY` (code bestaat niet of het spel
is al begonnen), `LOBBYFULL`, `JOIN <slot>`, `LEAVE <slot>`,
`PICKED <slot> <karakter>`, `UNPICKED <slot>`, `DENIED <karakter>`,
`START 1:0 2:1 ...` (slot:karakter), `BENCHED`, `FULL`.
Berichten naar de server: eerst `HOST` of `JOIN <lobbycode>`, daarna `PICK <karakter>`, `UNPICK`,
`START`, `PING`, en alles wat het spel stuurt.

**Het model: elke computer bestuurt zijn eigen speler, de host de wereld.**

Online speel je **dezelfde dungeon als offline**: level 1 t/m 4 met waves, bewakers, kisten,
munten en de poort. Na de uitslag van een level drukt de host op ENTER en gaat iedereen mee.

- Online speelt iedereen met de toetsen van speler 1
  (A/D lopen, W springen, SPATIE of muis aanvallen, B heavy, C/V abilities, Q heal, S block).
  Je eigen speler beweegt dus meteen, zonder vertraging. Kuilen en de rand van het beeld
  regelt ook je eigen computer.
- 30 keer per seconde stuurt je game de toestand van jouw speler (`S ...`):
  positie, kijkrichting, animatie, health, block, stun, heal-effect en pijlen.
  De andere games tekenen daarmee jouw speler.
- **De host rekent de wereld uit**: vijanden, waves, bewakers en hun arena, kisten, munten,
  de cijfers per speler en de poort. 20 keer per seconde stuurt hij alles in één regel naar
  de anderen (`W ...`); die tekenen het alleen. Teksten in beeld gaan mee als `BN` (banner)
  en `FT` (zwevende tekst).
- Raak jij een vijand terwijl je geen host bent, dan stuurt je game de treffer naar de
  host (`MH <vijand> <schade> ...`). De host past de schade toe.
- Raakt een vijand een andere speler, dan stuurt de host de schade naar die speler
  (`D <speler> <schade> <soort> <richting>`, knockback `K <speler> ...`). Over je eigen
  health beslist altijd je eigen computer.
- Wave gehaald (`WC`): elke computer geneest zijn eigen speler, of laat hem herleven bij
  een speler die nog leeft. Gaat een arena dicht (`AR`), dan komen alle spelers binnen.
- Healen (Q) geneest de dichtstbijzijnde andere speler die nog leeft (`H <speler> <hoeveel>`).
  Een pijlenregen gaat als `B ...` mee, zodat de anderen hem ook zien.
- Gaat de host weg, dan wordt de speler met het volgende laagste nummer host en rekent
  hij vanaf daar verder met de vijanden zoals ze op dat moment waren.

**Beperkingen:** valsspelen is niet tegengehouden (elke game vertrouwt de andere).
Het pauzemenu zet online alleen jouw eigen speler stil; de wereld loopt door. Na game over
of "Restart" in het pauzemenu ga je terug naar het karakterscherm in een nieuwe lobby.
Geluiden van vijanden hoor je alleen bij de host.

**Offline** (START in het menu) blijft het twee spelers op één toetsenbord. Eerst kiezen
ze op het karakterscherm wie welk karakter speelt: speler 1 met WASD + SPATIE, speler 2 met
de pijltjes + NUM-1. Ook hier kan een karakter maar door één speler gekozen worden.

### Karakters toevoegen

Het karakterscherm toont 9 karakters. Nu zijn alleen **KNIGHT** en **ARCHER** speelbaar,
de andere 7 staan op **COMING SOON**. Met 2 karakters kunnen dus nog maar 2 spelers
tegelijk meedoen; elk nieuw karakter maakt plaats voor een speler extra (tot 4).

Een nieuw karakter toevoegen:

1. Vervang in `CharacterCatalog.java` een `COMING_SOON` door
   `new Entry("mage", "MAGE", "mageIdle", 6)` (type, naam, idle-spritesheet, aantal plaatjes).
2. Voeg het type toe aan `CharacterStats`, `CharacterAnimator` en `PlayerAssets`
   (net als `knight` en `archer`).
3. Speel je online met spelers die een oudere versie hebben? Iedereen moet dezelfde
   versie spelen, want een karakter wordt verstuurd als nummer (plek in de lijst).

### Belangrijke bestanden

| Bestand | Wat het doet |
|---|---|
| `server/src/main/java/nl/saxion/dungeonduol/server/DungeonServer.java` | de server (lobby's, karakterkeuze, doorsturen) |
| `src/main/java/nl/saxion/game/network/NetConfig.java` | **adres en poort van de server** |
| `src/main/java/nl/saxion/game/network/NetClient.java` | verbinding van de game met de server |
| `src/main/java/nl/saxion/game/network/OnlineLobbyScreen.java` | de online lobby: code intypen, karakter kiezen, aftellen |
| `src/main/java/nl/saxion/game/yourgamename/CharacterCatalog.java` | **de 9 karakters op het karakterscherm** |
| `src/main/java/nl/saxion/game/DugeonDoul/DungeonLevelScreen.java` | de dungeon (alle levels); online: versturen en verwerken van de berichten |
| `src/main/java/nl/saxion/game/network/OnlineSession.java` | het lopende online potje (verbinding, spelers), van level tot level |
| `src/main/java/nl/saxion/game/DugeonDoul/KarakterScreen.java` | het karakterscherm offline (START in het menu) |
| `Player.java`, `Monster.java`, `Rewards.java` | `writeNetworkState` / `applyNetworkState` (en `...DungeonNetworkState`) |

## Online spelen

> De knop ONLINE in het hoofdmenu is tijdelijk losgekoppeld tot het wachtscherm (met de knoppen
> HOST en JOIN) er is. Die knoppen hoeven alleen dit te doen:
> `OnlineLobbyScreen.openAsHost();` en `OnlineLobbyScreen.openAsJoin();`

1. Start de game en kies **ONLINE** in het hoofdmenu. De één kiest HOST en geeft de lobbycode
   (linksboven) door; de anderen kiezen JOIN en typen die code in.
2. Kies op het karakterscherm een karakter (pijltjes/WASD + SPATIE, of klikken).
   Nog eens op je eigen karakter = keuze ongedaan maken. ESC = terug.
3. Wachten tot de anderen ook gekozen hebben. De host (P1, of het laagste nummer)
   drukt op ENTER of START.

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

Terminal 2, 3 (en 4, 5), een game per speler:

```powershell
$env:DUNGEONDUOL_HOST="localhost"; java -jar build/libs/your-game-1.0.0.jar
```

Kies in de ene game HOST en in de andere JOIN met de code, kies karakters en start met ENTER
in de game van P1.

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
