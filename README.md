# Cobros Escolares (APK)

App Android para cobrar cuotas de eventos escolares (posada, graduación, excursión…).

- **Dos roles:** *Maestra* (registra a su grupo) y *Administrador* (junta los archivos de todas las maestras, con PIN).
- **Cuota distinta para niño y niña** en cada evento.
- Registro de alumnos separados en **niños** y **niñas**: nombre, grado, grupo, tutor, WhatsApp y fecha de inscripción.
- **Subir lista de alumnos en Excel** (nombre, sexo o CURP, tutor, WhatsApp) con revisión y cambio de género antes de guardar. Niñas primero.
- **Anticipos/abonos** con su fecha; muestra pagado, saldo y estado (Pagado / Con anticipo / Sin pago).
- **Comprobante por WhatsApp** con un toque (abre WhatsApp con el mensaje listo).
- **Descargar Excel** (hojas Resumen, Niños, Niñas, Abonos): se guarda en Descargas y se puede compartir.
- **Gastos por evento** (qué se compró, monto, fecha y si fue para niñas, niños o ambos): muestra cobrado, gastado y cuánto queda.
- **Corregir o cancelar abonos** con motivo y aviso de corrección por WhatsApp; queda historial.
- **Borrar = Archivar**: eventos y alumnos borrados van a Archivados; desde ahí se restauran o se borran definitivamente.
- **Archivar eventos** (con sus alumnos y abonos) y, desde Archivados, restaurarlos, bajar su Excel o borrarlos definitivamente.
- **Respaldar / Restaurar** todos los datos en un archivo .json.
- Funciona sin internet; los datos se guardan en el teléfono.

## Compilar
GitHub Actions compila en cada push. El APK sale como artefacto `CobrosEscolares-apk`.

La interfaz está en `app/src/main/assets/index.html`.
