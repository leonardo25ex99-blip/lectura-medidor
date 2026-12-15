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

## Modo en línea (Firebase)

Varias personas registran pagos del mismo grupo (misma cuenta en dos teléfonos, o cuentas distintas con el mismo código de grupo) y el administrador ve todo al momento. Funciona también sin señal: se sincroniza al volver el internet.

### Configurar (una sola vez, el administrador)
1. Entra a https://console.firebase.google.com y crea un proyecto (sin Google Analytics).
2. **Authentication** › Comenzar › Método de acceso › activa **Correo electrónico/contraseña**.
3. **Firestore Database** › Crear base de datos › modo **producción** › región `nam5` o la más cercana.
4. En Firestore › **Reglas**, pega el contenido de `firestore.rules` y toca **Publicar**.
5. ⚙ Configuración del proyecto › Tus apps › icono **Web `</>`** › registra la app › copia el bloque `firebaseConfig`.
6. En la app: **En línea** › pega el `firebaseConfig` › **Crear cuenta** › **Soy el administrador**.
7. **Grupos y códigos** › **+ Grupo** por cada maestra › **Mandar por WhatsApp** (incluye el código de escuela y el código del grupo).

Opcional: pega el `firebaseConfig` en `app/src/main/assets/firebase-config.js` y recompila; así las maestras no tienen que pegar el código de escuela.

### Estructura en Firestore
`config/escuela` (admins), `usuarios/{uid}`, `grupos/{código}`, y `eventos`, `gastos`, `alumnos`, `abonos` (cada documento lleva `grupoId`). Abonos y gastos son documentos propios para que dos personas puedan registrar al mismo tiempo sin pisarse.
