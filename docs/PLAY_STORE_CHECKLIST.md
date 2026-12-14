# Checklist de Publicación en Google Play Store

Guía paso a paso para preparar y subir `com.guillehack.callblocker` a **Google Play Console**.

---

## 1. Generar el Android App Bundle (`.aab`) firmado
Google Play exige formato **`.aab`** (no `.apk`) para nuevas aplicaciones.

1. En Android Studio: **Build → Generate Signed App Bundle or APK...**
2. Seleccioná **Android App Bundle** → **Next**.
3. Creá o seleccioná tu archivo `.jks` de firma (**guardalo en un lugar seguro con respaldo; nunca lo subas a Git**).
4. Elegí **release** (ya tiene `isMinifyEnabled = true`, `isShrinkResources = true` y reglas en `app/proguard-rules.pro`) y tocá **Create**.
5. El archivo final se generará en `app/release/app-release.aab`.

---

## 2. Textos sugeridos para la Ficha de Play Store

- **Nombre de la app (máx. 30 caracteres):**
  `Bloqueador de Llamadas`
- **Descripción breve (máx. 80 caracteres):**
  `Bloquea llamadas y notificaciones de red móvil, WhatsApp, Instagram y más.`
- **Descripción completa:**
  > Bloqueá al instante llamadas no deseadas, videollamadas y notificaciones molestas tanto de la red telefónica móvil como de WhatsApp, WhatsApp Business, Instagram, Facebook, Messenger, Telegram, LINE, WeChat y Viber.
  >
  > **Características principales:**
  > • Bloqueo nativo silencioso en Android 10+ (sin encender la pantalla ni sonar).
  > • Normalización inteligente por Regex (reconoce formatos con/sin +54, 9, 0, 15, espacios o guiones).
  > • Bloqueo por número de teléfono o por nombre de usuario configurable por aplicación.
  > • Limpieza automática de notificaciones de llamadas y mensajes de contactos bloqueados.
  > • Interruptor maestro y mosaico de Ajustes Rápidos.
  > • Exportación de tu lista de bloqueo en formato JSON.
  > • 100% offline y privado: sin servidores, sin cuentas, sin publicidad.

---

## 3. Declaraciones obligatorias en Play Console

### A. Política de Privacidad
- Subí `PRIVACY_POLICY.md` a GitHub (o GitHub Pages) y pegá la URL pública en **Contenido de la aplicación → Política de privacidad**.

### B. Seguridad de los datos (Data Safety)
- **¿La app recopila o comparte datos del usuario?** → **No** (la app no tiene permiso `INTERNET` y todo se procesa localmente en el dispositivo).

### C. Declaración de `AccessibilityService` (Muy importante)
Google Play revisa manualmente todas las apps que usan `AccessibilityService`:
- Si la mantenés en el manifiesto, debés completar el formulario en **Contenido de la aplicación → Permisos sensibles → API AccessibilityService** y adjuntar un **video corto en YouTube (no listado)** mostrando:
  1. Cómo el usuario activa manualmente el permiso desde la pantalla de configuración de la app.
  2. La pantalla de divulgación destacada explicando exactamente para qué se usa.
  3. Cómo el servicio presiona *Rechazar* en una llamada entrante de WhatsApp/VoIP bloqueada.
- **Alternativa si Google rechaza `AccessibilityService`:** podés quitar `WhatsAppAccessibilityService` del `AndroidManifest.xml`; el bloqueo seguirá funcionando mediante `CallScreeningService` (red móvil) y `NotificationListenerService` (notificaciones y acciones de rechazo en WhatsApp y demás apps).

### D. Recursos gráficos necesarios en Play Console
- **Icono de alta resolución:** `512 × 512 px` (PNG).
- **Gráfico de funciones (Feature Graphic):** `1024 × 500 px` (PNG/JPEG).
- **Capturas de pantalla:** al menos 2 capturas de teléfono (`1080 × 1920 px` o similar) mostrando Inicio, Bloqueados, Historial y Ajustes.
