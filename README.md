# Contigo — Nuestro Espacio de Pareja (Android)

Aplicación Android en **Kotlin + Jetpack Compose** con diseño cálido, romántico y editorial pensada para compartir con tu esposo y cuidar la relación día a día.

## Qué incluye esta versión

1. **Inicio y Termómetro Emocional**
   - Cuenta regresiva de aniversario, días totales juntos, años/meses y próximos hitos (100, 365, 500, 1000 días...).
   - Check-in diario: estado de ánimo, nivel de energía afectiva (1 a 5 corazones), necesidad del día y nota de gratitud.
   - Espejo de tu pareja con botón de **abrazo virtual** y **Pregunta del día** compartida.
2. **Conectar (Comunicación Consciente)**
   - **Buzón afectivo** con plantillas de Comunicación No Violenta (*Aprecio*, *Petición con calma*, *Hablemos juntos*, *Reconciliación*), respuestas y estado (*Por leer / Leído / Conversado*).
   - **Acuerdos de pareja** compartidos para aceptar entre los dos.
   - **Guías "Hablemos sin discutir"** y **Temporizador Pausa de Calma** (5 / 15 / 20 min).
3. **Juegos de Pareja**
   - **Cartas profundas** en 5 categorías + notas de recuerdos y cartas personalizadas.
   - **Quiz "¿Qué tanto coincidimos?"** con comparativa automática de respuestas.
   - **Verdad o Reto** por intensidad (*Tierno, Divertido, Profundo, Romántico*) y turnos.
   - **Ruleta visual de mimos** con animación.
4. **Citas y Recuerdos**
   - **Ruleta inteligente de citas** filtrable por lugar, presupuesto y ambiente.
   - **Citas agendadas** exportables a calendario `.ics` y **Lista de deseos** con votos `♥`.
   - **Álbum de recuerdos** para guardar reseñas de las citas vividas.
5. **Fechas y Recordatorios de Aniversario**
   - Aniversario principal con nombre tradicional (*Bodas de Papel, Algodón, Cuero...*).
   - Cumpleaños e hitos con recordatorios configurables (`30d`, `7d`, `1d`, `El mismo día`).
   - Notificaciones locales en segundo plano (`WorkManager`) y exportación directa a **Google Calendar (`.ics`)**.
6. **Actualización automática integrada en la app**
   - Firma persistente (`contigo-release.jks`) y `versionCode` incremental automático (`100 + GITHUB_RUN_NUMBER`) para poder instalar nuevas versiones encima sin desinstalar ni perder datos.
   - Al abrir la app, verifica automáticamente si hay un nuevo release y permite descargar el APK con barra de progreso e instalarlo en 1 toque.

---

## Cómo funcionan las actualizaciones automáticas (sin desinstalar)

1. El flujo [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) compila el APK Release firmado siempre con la misma llave (`contigo-release.jks`), incrementa automáticamente `versionCode` y `versionName`, y publica en **GitHub Releases** dos archivos:
   - `Contigo-v1.0.X.apk`
   - `version.json`
2. La app ya trae incrustado el repositorio de GitHub (`DEFAULT_UPDATE_REPO`) al compilarse. Cada vez que tú o tu esposo abran Contigo:
   - Si existe una versión más reciente, aparece un aviso **“Nueva versión disponible”** con el botón **Actualizar ahora**.
   - La app descarga el `.apk` directamente y abre el instalador de Android encima de la app instalada conservando todos sus datos.
   - La primera vez que actualicen desde dentro de la app, Android pedirá activar una sola vez el permiso **“Instalar aplicaciones desconocidas”** para Contigo.

> **Importante sobre la firma permanente y visibilidad del repo:**
> - **Para actualizaciones sin token:** si el repositorio de código es público (ningún dato privado de ustedes está en el código, todo vive en Supabase bajo su código de pareja), ambos celulares descargan actualizaciones automáticamente sin configurar nada. Si prefieres el repositorio **privado**, puedes pegar un token de solo lectura en *Ajustes → Actualizaciones automáticas → Origen / Repo* o usar una URL directa de `version.json` (por ejemplo en Supabase Storage).
> - **Respaldo permanente de la llave de firma:** la primera vez que corra GitHub Actions, guarda tu llave en caché (`contigo-release-keystore-v1`). Si quieres blindarla para siempre (por ejemplo si pasan meses sin compilar), puedes guardar tu `.jks` en Base64 como secreto `CONTIGO_KEYSTORE_BASE64` en GitHub.

---

## Cómo conectar ambos celulares en la nube (Supabase gratis)

La app funciona **100% desde el primer minuto en modo local**, y cuando quieran sincronizar entre tu teléfono y el de tu esposo:

1. Crea una cuenta gratuita en [supabase.com](https://supabase.com) y abre **New Project**.
2. En el menú izquierdo entra a **SQL Editor → New query**, copia y ejecuta el contenido de [`supabase/schema.sql`](supabase/schema.sql).
3. Ve a **Project Settings → API** y copia **Project URL** y **anon public key**.
4. En la app, toca el chip superior derecho (el código de pareja) → pega tu **Project URL** y **Anon Key** → toca **Probar conexión** y **Sincronizar ahora**.
5. Toca **Enviar invitación** para mandarle el mensaje por WhatsApp a tu esposo. Cuando él abra Contigo y toque **"Tengo invitación"**, al pegar ese texto su teléfono queda conectado automáticamente al mismo espacio.
