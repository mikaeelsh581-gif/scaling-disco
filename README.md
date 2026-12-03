# StormDuels

Complete Minecraft **1.8.8 / 1.8.9** (`spigot-api:1.8.8-R0.1-SNAPSHOT`) Duels plugin with zero-lag tick-batched arena rollback, per-player Kit Editor, Ranked/Unranked 1v1 & 2v2 queues, automated single-elimination Tournaments, packet-based 1.8.9 BossBar/Titles/ActionBar/Particles, and Top-10 Elo ArmorStand Holograms.

## Build

```bash
mvn clean package
```

The shaded JAR will be generated at `target/StormDuels-1.0.0.jar`.

## Commands
- `/duel <player|accept|deny> [kit]`
- `/queue [ranked|unranked]`
- `/kiteditor <kit>`
- `/spectate [player]`
- `/leaderboard [kit]`
- `/tournament <join|leave|bracket|start|cancel>`
- `/duels <createarena|setpos1|setpos2|setspawn1|setspawn2|setspec|setkit|enable|disable|setleaderboard|reload>`
