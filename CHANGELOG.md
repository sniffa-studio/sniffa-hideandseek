# Changelog

## 1.2.5

### Added

- Waiting room in front of the gate with your own place number and the time until it opens. Early players get in first.
- A place in the line is kept for three minutes after a disconnect.
- The mod tells its version while connecting, so outdated versions are turned away before they wait.

### Changed

- New wide logo on the title screen, in the waiting room and in the credits.

## 1.2.4

The final christmas edition for the event on 27 December, for Minecraft 26.2.

### Added

- New seeker intro with a video, a phone scene, its own music and a reveal of the seeker.
- The event map in 3D with real block colours. Hiders open it as well.
- New abilities: grinch, reinforcement, snow curtain and more, with a mistletoe trap model of its own.
- Reworked deco models and calm block textures for the event map.
- Christmas credits after the winner ceremony, gift buttons on the title, disconnect and caught screens.
- The remaining lantern time and the finale are shown in the round corner.

### Changed

- The border has a finer ice wall, light rays from the ground and a clear dome. The sky has a fuller aurora.
- Prices, cooldowns and ability texts come from the server, so they can be balanced without a mod update.
- Own resource packs are switched off during the event and come back afterwards.
- Props, lanterns, the ice scan and the frost along the border cost far less frame time.

### Fixed

- The game no longer freezes at the start of the intro.
- The intro video is downloaded again after a failed attempt.
- Shaders avoid undefined maths that graphics drivers handle differently.
- Border, snow storm and fog are drawn correctly with the Vulkan backend.
- Aurora, border and shooting stars no longer shine through blindness.

## 1.1.0

The christmas edition, for Minecraft 26.2.

### Added

- All deco of the Sniffa building mod is bundled, so the event map looks the same as on the build server. Deco
  textures unlock on Sniffa servers.
- A winter look for the event: snow, fog, sky, aurora, frozen border and footprints.
- A new seeker intro: title card with Jingle Bells, a sled brings the seeker onto the gold pedestal, drumroll, flash
  and a red hologram rim around the pedestal.
- A new winner ceremony on the podium map: camera rides from a set start, drumroll, gifts that open, spotlights,
  fireworks and hologram rims in gold, silver and bronze.
- An admin menu on H for operators: the evening in order, presets, quests, presents, vouchers, round, border and
  players.
- Quests, presents and vouchers can be placed exactly where the admin stands.

### Changed

- The border line on the ground follows block tops and steps instead of cutting through slopes.
- The mod jar is smaller: libraries are no longer bundled twice.

### Fixed

- A black screen on some NVIDIA drivers caused by the footprint shader.

## 1.0.6

### Changed

- The border shrinks and grows smoothly. It used to be redrawn in quarter-block steps, which made it and its pattern
  jump while it moved.
- With Iris installed, shaders are switched off while you are on the event server and back on when you leave, with a
  short note in chat. The event's border, radar and camera do not work under shader packs.
- When the server makes every use of an ability cost points, the wheel always shows the price and when the ability is
  ready again, instead of "gekauft".

## 1.0.5

### Added

- After a disconnect from the event a "Zurück zum Event" button takes you straight back in.
- The mod tells the event server which mods are loaded, so it can turn away the ones the event does not allow.

- A Discord button next to Options on the title screen opens discord.sniffa.studio.

### Changed

- The title screen shows the state of the event the server reports: when it opens, how many seats are left or that
  it is full. It asks again every 20 seconds.
- The ability wheel opens with Z (Y on a German keyboard) instead of G, which vanilla uses for Quick Actions. Both
  keys sit in their own Hide & Seek category in the controls.
- Menu buttons follow the game language, "Event beitreten" in German.
- One word for one thing: GEFUNDEN when caught, "erfasst" when a radar spots you, "Fähigkeiten-Rad" everywhere,
  "1 Block" instead of "1 Blöcke", "Sucher" in the role card.
- The radar result sits above the action bar instead of on it, and the role card hides while F3 is open.
- The wheel only mentions Q / E when there is a second page and explains itself in plainer words.

### Fixed

- After a reconnect the wheel knows which abilities were already bought (needs the event server from 2026-11-04).
- The wheel no longer pretends to buy while the round is paused.
- The wheel no longer lays itself out again on every frame.

## 1.0.4

### Added

- At round start the camera orbits the platform and shows the seeker, and big moments of the finale play behind
  letterbox bars.
- The danger zone is drawn in the honeycomb of the border, beats and turns white hot at the end, with embers rising
  along its wall.
- The role card in the top left is a sliding glass panel with a phase chip, a glowing clock and live counters.

### Changed

- The border shows a calm aurora from afar and the honeycomb only near you.
- Heat vision draws bodies as player-sized capsules with an outline and a scanning line.
- The scan wave has a bright leading fringe and echo rings, and fades out past its range.
- The ability wheel grows the focused wedge and flashes when an ability is bought; icons keep their size on hover.
- Smoother compass, range, hot and cold, and map visuals.

### Fixed

- The own hand no longer shows while the camera flies.

## 1.0.3

### Added

- At the end of a round the camera flies over the podium behind letterbox bars.

## 1.0.2

### Changed

- The rank and role badges in the tab list and above heads come with the mod, so the event server no longer sends a
  resource pack and joining is faster.
- Protocol 2: the event server only lets in 1.0.2 and newer.

## 1.0.1

### Added

- When you are caught the screen greys out with a big GEFANGEN, who caught you and your place, before the server
  lets you go.
- After teleporting, swapping or any other jump of more than twelve blocks the screen stays black for a moment and
  slowly splits open from the middle.
- The crew opens the teleporter to the hiders with R (Teleporter öffnen in the controls).
- A small panel in the top left shows your role and which key opens your wheel, or the teleporter for the crew.
- The crew and spectators see every hider glowing green and every seeker glowing red, with their names.
- The top left panel shows the phase, how much hiding time is left or how long the hunt runs, a progress bar,
  how many hiders and seekers are left, and your points.
- The ability wheel shows your points in its middle, also while you point at an ability.

### Changed

- The elytra costs 15 points once and stays for the whole round; buying it again only refills two rockets for 4 points.
- The wheel shows abilities you already bought as bought instead of their full price.
- The "Hide & Seek · connected" line in the top left is gone.
- The boss bar and the bottom right readout are gone, everything is in the top left panel.
- Radar marks keep glowing for eight seconds after the wave reaches them.
- The round card in the top left is cleaner: your role as a pill next to the phase, a big clock, a slim progress
  bar, hiders, seekers and points on one line, and the key for your wheel as a small hint below the card.
- The border is a glowing blue hex wall with smaller cells that twinkle and a light that sweeps up it.
  It turns pink while it shrinks and green while it grows, on the map as well.
- The border builds itself up cell by cell when a round starts or when it first comes into view.
- The border lights up the closer you get to it, and sends a wave through its cells where anyone touches it.
- While the border shrinks, its light runs calmly down the wall and the whole wall breathes slowly.
- The border shows only within about 96 blocks of you and fades out from 48 blocks, instead of across the whole map.
- The danger zone wall shows moving warning stripes with glowing edges, a ground line, fades out with distance
  like the border and pulses faster in its last ten seconds.
- The red warning edge on screen is a soft rounded glow with a honeycomb rim, and it pulses inside the danger zone.
- The range bar has a sheen running along it, the compass needle a soft halo and a rolling ping, heat bodies a
  bright outline with thermal scanlines, and the hot edge of the hot and cold frame flickers like flames.
- A glowing line runs along the ground where the border meets the terrain.

### Fixed

- The map opens again after a spot the server refuses, without the three second wait, and the pick
  circle on it now matches what the server accepts for a teleport.
- The title screen no longer stalls while it looks up the event server.
- The danger zone screen edge shows only for hiders.
- The border wall is no longer rebuilt every frame while it moves.
- The border turns blue again once it has finished shrinking or growing.
- Scan marks fade with their wave, and cooldowns start fresh with every round.
- The map texture is released when you leave the server.

## 1.0.0 - 2026-09-24

First release, for Minecraft 1.21.11 on Fabric.

### Added

- Handshake with the event server. Without the mod the server does not let you in.
- Ability wheel and shop for seekers and hiders, with points and cooldowns.
- Eleven seeker abilities: Radar, Tempo, Wärmebild, Heiß / Kalt, Entfernungsmesser, Kompass,
  Aufleuchten, Elytra, Teleport, Tausch and Gefahrenzone.
- Three hider abilities: Sprint, Störsender and Frühwarnung.
- Teleport map of the whole arena, drawn as a paper sheet with a compass rose. Clicks are ignored for
  the first three seconds, so a held wheel click cannot carry through.
- Danger zone: the seeker places a circle on the map, and hiders still inside when the countdown ends
  are out. The zone is drawn as a red wall, previewed at true size on the map, and shown to the hiders
  standing in it as a red screen edge with a countdown.
- Arena border drawn as a honeycomb wall that is blue at rest, red while closing and green while
  opening.
- Round HUD, titles and eleven event sounds.
- Title screen with a "Join Event" button and a live player count for the event server.
- `config/hideandseek.properties` with `ping_event_server`, to stop the title screen from
  contacting the event server.

### Bundled

- Fabric API 0.141.6+1.21.11
- Fabric Language Kotlin 1.13.13+kotlin.2.4.10
- GeckoLib 5.4.2
- owo-lib 0.13.0+1.21.11
