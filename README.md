# Minimap Mod (Forge 1.20.1)

- Sol altta dikdortgen minimap (renkli, yukseklik golgeli, su derinligi)
- **M** tusu (Kontroller > Minimap Mod'dan degistirilebilir): buyuk harita
  - Sol tik + surukle: haritada gez
  - Mouse tekerlegi: zoom
  - Sag tik: mor waypoint (ustune tekrar sag tik = sil)
  - Bosluk: oyuncuya don
- Kesfedilen yerler `.minecraft/minimapmod/` klasorune kaydedilir.

## Derleme
GitHub'a yukle -> Actions -> "Build Mod" -> Artifacts -> `minimapmod-jar`.
Cikan jar'i `.minecraft/mods` klasorune at (Forge 1.20.1 - 47.x).
Yerelde: `gradle build` (Java 17).
