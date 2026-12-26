# KF20 Radar (Minecraft Forge 1.8.9)

A client-side BedWars threat radar for PikaNetwork. It scans the players in
your BedWars lobby/match, fetches public BedWars stats (FKDR, final kills,
final deaths), classifies each player into Low / Medium / High / Extreme
threat levels and shows local chat + HUD alerts. Includes Copy Chat and
Copy Alerts clipboard tools.

Not affiliated with or endorsed by PikaNetwork. Third-party mods are used at
your own risk - check PikaNetworks current rules on client modifications
before playing with this installed. This mod never sends chat automatically;
everything it does is local (chat log, HUD, clipboard).

## Features
- Automatic BedWars lobby/match detection (scoreboard + player count heuristics)
- Player scanning (tab list, with NPC-name filtering; falls back to rendered players)
- Public stats lookup: FKDR, final kills, final deaths (wins/beds if the API provides them)
- Threat classification, default thresholds: Medium >= 1.0, High >= 2.0, Extreme >= 5.0 FKDR
- Chat alerts with a configurable alert threshold (default: FKDR above 1.0)
- HUD panel: position, scale, row count, show/hide unverified
- Unverified profiles are shown as "Unverified" - the mod never claims someone is nicked
- Stats cache, duplicate request prevention, request throttling
- /bwconfig settings GUI (also Right Shift), /stats [player] command
- Copy Chat (last N lines) and Copy Alerts (teammate-friendly report) to clipboard

## Stats API (important)
PikaNetwork does not publish an official public stats API. This mod defaults
to the community-documented endpoint:

    https://api.pika-network.net/api/v1/publicAPI/players/{player}

It is unofficial: it may change shape, rate-limit (HTTP 429) or disappear at
any time. If the response cannot be parsed, profiles show as "Unverified" -
no fake statistics are ever displayed. You can change the endpoint, add an
optional API key header, adjust cache TTL and request interval in the GUI
(API & Advanced page).

## Building the JAR
### GitHub Actions (no local tools needed)
1. Create a GitHub repository and upload this project (keep .github/workflows).
2. The workflow builds with JDK 8 + Gradle 6.9.4 + ForgeGradle 2.1 fork.
3. Open the workflow run, download the KF20Radar artifact, put the JAR in .minecraft/mods.

### Locally
- Install JDK 8 and Gradle 6.9.4 (or 7.6.4)
- gradle build   -> build/libs/KF20Radar-1.0.0.jar
- gradle runClient  (test in a development client)

## Usage
- Right Shift or /bwconfig  - settings GUI
- /stats                    - tracked players summary (name, FKDR, FK/FD, threat)
- /stats <player>           - live lookup through the configured API
- Copy Alerts output looks like:
  [KF20 Radar] Player123 | FKDR: 5.42 | High Threat

## License
MIT
