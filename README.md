# Cobros Escolares (APK)

App Android para cobrar cuotas de eventos escolares (posada, graduación, excursión…).

- **Dos roles:** *Maestra* (registra a su grupo) y *Administrador* (junta los archivos de todas las maestras, con PIN).
- **Cuota distinta para niño y niña** en cada evento.
- Registro de alumnos separados en **niños** y **niñas**: nombre, grado, grupo, mamá, papá, WhatsApp y fecha de inscripción.
- **Anticipos/abonos** con su fecha; muestra pagado, saldo y estado (Pagado / Con anticipo / Sin pago).
- **Comprobante por WhatsApp** con un toque (abre WhatsApp con el mensaje listo).
- **Descargar Excel** (hojas Resumen, Niños, Niñas, Abonos): se guarda en Descargas y se puede compartir.
- **Respaldar / Restaurar** todos los datos en un archivo .json.
- Funciona sin internet; los datos se guardan en el teléfono.

## Compilar
GitHub Actions compila en cada push. El APK sale como artefacto `CobrosEscolares-apk`.

La interfaz está en `app/src/main/assets/index.html`.
