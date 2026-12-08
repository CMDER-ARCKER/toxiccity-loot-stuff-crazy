TOXIC CITIES 1.2.0  (Forge 1.20.1)
==================================
Toxic gas inside Lost Cities. Needs Lost Cities (the gas follows real city chunks).
Works with the Fieldframe M50 gas mask: gas drains its filters.

HOW THE GAS WORKS
- Only city chunks have gas. Wilderness, highways and caves outside cities are clean.
- Every building (all chunks of a big building together), every street chunk, and every floor
  and cellar level rolls its own gas level, fixed by the world seed.
  Default odds for a building: 30% clean, 30% thin, 28% dense, 12% toxic.
  Open streets and rooftops are one step cleaner. Cellars are one step worse.
  Subways are always at least dense.
- Gas shows as green particle clouds and a green fog that gets thicker and closer with the gas level.
- Gas drains mask filters (per 5 s: thin 1, dense 4, toxic 10 units; 2 filters = 300 units).
- No mask, or empty filters: weakness, nausea, hunger, poison, blindness, and damage, scaled by level.
- Gas draws zombies: up to 10 at a time around you (not in Peaceful difficulty).
- LOOT: chests in gas get bonus loot, rolled when the chest is opened (unopened chests in old cities count).
  Thin: pistols, SMGs, basic gear.   Dense: rifles, shotguns, plates, carriers, helmets, optics.
  Toxic: best guns (snipers, MGs, DMRs, AA-12), top ammo, Multicam carriers, SiC plates, NODs
  (GPNVG-18, PVS-31, PVS-14), optics, suppressors, plus whole kits.
  Guns come loaded. Items from a mod that is missing, or guns not in your TACZ packs, are skipped.
  All lists are in the config and editable.

BUILD
1. Install JDK 17 (Eclipse Temurin 17 from adoptium.net).  Check:  java -version  -> shows 17
2. Open a terminal in this folder.
   Windows:  gradlew.bat build
   Mac/Linux: chmod +x gradlew   then   ./gradlew build
   (No Java? Upload this folder to GitHub, open Actions -> "Build mod" -> download the jar.)
3. Your mod is build/libs/toxiccities-1.2.0.jar

INSTALL
Put the jar in your Forge 1.20.1 mods folder. Remove the old toxiccities jar first.

CONFIG  (appears after first launch: config/toxiccities-common.toml)
Gas odds, filter drain, damage, fog and particles on/off, zombie cap and chances.
Change "seedOffset" to re-roll which buildings are gassy.

TEST
 /gamemode survival      (creative and spectator players are immune)
 /difficulty normal      (no gas zombies in Peaceful)
Walk into a city. Hold the Gas Detector (iron, copper, comparator, redstone), right-click for a full readout.
