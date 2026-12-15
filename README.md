# Lectura de Medidores de Luz

App Android (Kotlin + Jetpack Compose) para aprender a leer medidores de carátulas, practicar con un simulador y escanear un medidor real con la cámara.

## Secciones
- **Inicio**: última lectura, consumo desde la anterior y accesos rápidos.
- **Práctica**
  - *Aprender*: reglas de lectura, ejemplo resuelto y reto aleatorio "Ponte a prueba".
  - *Simulador*: 5 carátulas (10,000 · 1,000 · 100 · 10 · 1) con giro alterno; los botones + / − mueven las manecillas con animación.
  - *Escanear foto*: acceso al escáner.
- **Cámara IA**: tomas foto (o eliges de galería), tocas el centro de cada carátula y la app detecta la dirección de cada manecilla, aplica las reglas de lectura y te deja corregir dígitos antes de guardar con la foto como evidencia.
- **Historial**: lecturas guardadas con foto, fecha y consumo entre lecturas (contempla la vuelta de 99999 a 00000).
- **Guía**: explicación, consejos de foto y seguridad.

## Detección de manecillas
Sin servicios externos: desde cada centro se lanzan rayos cada 2° y se elige la dirección más oscura/saturada (la manecilla), con refinamiento sub-paso. Funciona sin internet.

## Compilar
El workflow `.github/workflows/build.yml` compila el APK debug en cada push.
Descárgalo en GitHub → Actions → último run → Artifacts → `medidor-luz-apk`.

Local: `gradle assembleDebug` (Gradle 8.7+, JDK 17, Android SDK 34).
