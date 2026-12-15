# Lectura Medidor

App Android para registrar lecturas de medidores (luz, agua, gas).

- Lectura manual con historial por medidor y consumo contra la lectura anterior
- Foto del medidor como evidencia de cada lectura
- "Leer de la foto": OCR sin internet que detecta los números y propone la lectura
- Aviso si la lectura es menor que la anterior
- "Practicar lectura": simulador de carátulas (escribes la lectura y las manecillas se acomodan), práctica con calificación, escáner de foto que detecta las manecillas y las dibuja, guía e historial
- Fecha y hora editables, notas, exportar todo a CSV (Excel)

## Compilar

Sube esta carpeta a un repo de GitHub. El workflow `.github/workflows/build.yml`
compila el APK en cada push: Actions → última ejecución → Artifacts → `LecturaMedidor-apk`.

Requiere Android 8.0 o superior.
