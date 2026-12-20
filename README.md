# Sniffa Hide & Seek

Die Mod für **Marguhls Hide & Seek** auf dem Event-Server von [Sniffa Studio](https://sniffa.studio).
Ohne sie kommst du nicht auf den Server.

Minecraft 26.2, Fabric.

## Installieren

Am einfachsten über [Modrinth](https://modrinth.com) oder das Modpack auf [sniffa.studio/hs](https://sniffa.studio/hs).

Von Hand: [Fabric Loader](https://fabricmc.net/use/installer/) installieren und die Jar zusammen mit Fabric API,
Fabric Language Kotlin, owo-lib und GeckoLib in den `mods`-Ordner legen.

## Was die Mod macht

- Sie zeigt an, was der Event-Server schickt: Fähigkeiten-Rad, Radar, Karte, Border, Intro und Siegerehrung.
- Beim Betreten sagt sie dem Server ihre Version und die Namen deiner Mods, damit Freecam und Cheat-Clients
  draußen bleiben.
- Das Intro-Video lädt sie von der Adresse, die der Server schickt, und prüft es mit SHA-256.
- Auf dem Event-Server schaltet sie Iris-Shader und eigene Ressourcenpakete aus und danach wieder an.
- Sie speichert ihre Einstellungen in `config/hideandseek.properties`.

Auf anderen Servern macht sie nichts.

## Selbst bauen

```
./gradlew build
```

Braucht Java 25.

## Lizenz

MIT, siehe [LICENSE](LICENSE). Das Icon und die Logos von Sniffa und Marguhl sind ausgenommen.
