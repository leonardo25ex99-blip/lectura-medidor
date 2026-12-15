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

## Activación con código de un solo uso

La app pide un código de activación la primera vez. Cada código solo sirve en un teléfono.

1. El cliente abre la app y te manda su **código de equipo** (botón WhatsApp).
2. En la app **Generador CFE** (`GeneradorCFE.apk`) pegas o compartes ese código, eliges la vigencia
   (prueba 7 días, 1/3/6 meses, 1 año o permanente) y tocas **Generar código**.
3. Le mandas el código de 16 caracteres y él lo escribe en la app.

### Configuración (una sola vez)

- En GitHub: Settings → Secrets and variables → Actions → **New repository secret**,
  nombre `ACTIVACION_SECRETO`, valor: tu clave maestra (mínimo 8 caracteres).
- En el Generador escribe la misma clave. La "huella" del generador debe coincidir con la que muestra
  la app abajo en la pantalla de activación.

Opcional: con los secretos `FIRMA_KEYSTORE_B64` y `FIRMA_CLAVE` las APK se firman siempre con la misma llave, así las actualizaciones se instalan encima sin perder la activación.
