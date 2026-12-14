# Bloqueador de Llamadas y Notificaciones (Android 10+)

Aplicación nativa para **Android 10 en adelante (`minSdk = 29`, `targetSdk = 35`)** desarrollada en **Kotlin** y **Jetpack Compose (Material 3)** para bloquear de forma automática y silenciosa llamadas, videollamadas y notificaciones molestas tanto de la **red telefónica móvil** como de aplicaciones de mensajería y VoIP.

---

## Características principales

- **Bloqueo nativo de red móvil (`CallScreeningService`):** rechaza llamadas entrantes antes de que suenen, vibren o enciendan la pantalla.
- **Soporte multi-aplicación (`NotificationListenerService` + `AccessibilityService`):**
  - WhatsApp y WhatsApp Business
  - Instagram, Facebook, Messenger, Telegram, LINE, WeChat y Viber
- **Bloqueo por número o por nombre de usuario:**
  - Normalización y matching por **Expresiones Regulares (Regex)** para formatos nacionales e internacionales (con/sin `+54`, `9`, `0` interurbano, `15` móvil, espacios, guiones o paréntesis).
  - Configuración de **nombre de usuario por app** (`@usuario`) en Instagram, Facebook, Messenger, Telegram, LINE y WeChat.
- **Limpieza automática de notificaciones:** elimina al instante notificaciones de llamadas entrantes, llamadas perdidas y **mensajes** provenientes de cualquier contacto/usuario bloqueado, sin importar la aplicación.
- **Interruptor Maestro y Mosaico de Ajustes Rápidos (`TileService`):** pausá o reanudá toda la protección con un toque.
- **Modo Disfraz (Nombre e icono):** cambiá el nombre y el icono en el launcher por *Calculadora*, *Notas*, *Block Puzzle* o *Clima* desde **Ajustes**.
- **Exportación de respaldo:** exportá toda tu lista de reglas (números, apps y usuarios) en formato `.json`.
- **100% local y privado:** sin servidores, sin cuentas, sin publicidad y sin permiso de `INTERNET`.

---

## Vistas demostrativas

| Inicio y estado de protección | Reglas multi-app y por usuario | Ajustes, exportación y disfraz |
| :---: | :---: | :---: |
| ![Pantalla de Inicio](docs/images/demo_home.jpg) | ![Nueva regla multi-app](docs/images/demo_multiapp.jpg) | ![Ajustes y disfraz](docs/images/demo_settings.jpg) |

---

## Stack Tecnológico y Arquitectura

- **Lenguaje:** Kotlin 2.2+
- **UI:** Jetpack Compose + Material 3 (tema oscuro/claro de alto contraste)
- **Arquitectura:** MVVM + Clean Architecture (`UI → ViewModel → Repository → Room / DataStore / Services`)
- **Inyección de dependencias:** Hilt (`com.google.dagger:hilt-android`)
- **Persistencia local:** Room (`SQLite` con migraciones) + Jetpack Preferences DataStore
- **Concurrencia:** Kotlin Coroutines + `StateFlow` / `Flow`

### Estructura principal (`com.guillehack.callblocker`)

```text
com.guillehack.callblocker/
├── di/              # Módulos Hilt y base de datos Room
├── data/            # Entidades, DAOs, DataStore y BlockerRepositoryImpl
├── domain/          # Repositorio, PhoneNumberNormalizer (Regex) y ContactResolver
├── service/         # CallScreeningService, NotificationListener, AccessibilityService, TileService
├── ui/              # Theme, Navigation, ViewModel, Screens y Components (Compose M3)
└── util/            # PermissionHelper, AppIconAliasManager, BlockedListExporter
```

---

## Permisos requeridos en el dispositivo

1. **Identificador y bloqueo de llamadas (`RoleManager`):** obligatorio para bloquear llamadas de red móvil.
2. **Acceso a notificaciones:** obligatorio para interceptar llamadas de VoIP y eliminar notificaciones de llamadas/mensajes.
3. **Servicio de accesibilidad *(opcional)*:** respaldo para cortar en pantalla si la app VoIP abre la UI de llamada directamente.
4. **Contactos *(opcional)*:** permite elegir contactos desde la agenda y reconocer llamadas por nombre agendado.

> **Nota para Android 13+ al instalar por APK:** si el sistema bloquea *Acceso a notificaciones* o *Accesibilidad* por *"Configuración restringida"*, abrí **Ajustes → Apps → Bloqueador de Llamadas → menú (⋮) → Permitir configuración restringida**.

---

## Compilación y pruebas

```bash
# Ejecutar pruebas unitarias
./gradlew testDebugUnitTest

# Compilar APK de prueba (debug)
./gradlew assembleDebug

# Compilar App Bundle para Play Store (release con R8/ProGuard)
./gradlew bundleRelease
```

---

## Publicación en Google Play Store

El proyecto incluye los archivos base para preparar el lanzamiento:
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md): Política de Privacidad lista para alojar y enlazar en Play Console.
- [docs/PLAY_STORE_CHECKLIST.md](docs/PLAY_STORE_CHECKLIST.md): guía de metadatos, Data Safety, declaración de permisos sensibles y generación de `.aab`.
- [app/proguard-rules.pro](app/proguard-rules.pro): reglas R8 configuradas para `release`.
