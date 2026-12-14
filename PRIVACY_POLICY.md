# Política de Privacidad — Bloqueador de Llamadas

**Última actualización:** 14 de diciembre de 2026  
**Desarrollador:** GuilleHack (`com.guillehack.callblocker`)

Esta Política de Privacidad describe cómo **Bloqueador de Llamadas** trata la información en tu dispositivo Android.

---

## 1. Almacenamiento 100% local (Sin servidores ni telemetría)
La aplicación funciona **íntegramente de forma local en tu dispositivo**:
- **No** recopilamos, transmitimos, vendemos ni compartimos datos personales con servidores propios ni de terceros.
- **No** utilizamos SDKs de analítica, publicidad ni rastreo.
- **No** requiere conexión a Internet ni declara permiso `INTERNET`.

Toda la configuración (números bloqueados, nombres de usuario, reglas por aplicación e historial de bloqueos) se guarda exclusivamente en la base de datos local del dispositivo (`Room` y `DataStore`) y se elimina si desinstalás la aplicación.

---

## 2. Permisos y Servicios del Sistema utilizados

### a) Rol de Identificador y Bloqueo de Llamadas (`CallScreeningService`)
- **Finalidad:** verificar en tiempo real si el número de una llamada entrante de la red móvil coincide con tu lista local de bloqueo y rechazarla antes de que suene.
- **Uso de datos:** el número entrante se compara localmente en memoria y no se envía fuera del teléfono.

### b) Acceso a Notificaciones (`NotificationListenerService`)
- **Finalidad:** detectar notificaciones de llamadas, videollamadas o mensajes entrantes de las aplicaciones configuradas (como WhatsApp, WhatsApp Business, Instagram, Facebook, Messenger, Telegram, LINE, WeChat, Viber u otras apps de mensajería) para rechazar la llamada y/o eliminar la notificación si coincide con un contacto o usuario bloqueado por vos.
- **Uso de datos:** el contenido de las notificaciones se evalúa únicamente en memoria en el instante en que llegan y nunca se almacena ni se transmite, salvo el registro local en el historial cuando una regla coincide.

### c) Servicio de Accesibilidad (`AccessibilityService`) *(Opcional)*
- **Finalidad:** actuar como respaldo para presionar el botón de *Rechazar* en pantalla si una llamada entrante de una app VoIP configurada se muestra directamente sin acción en la notificación.
- **Limitación estricta:** el servicio solo observa ventanas de las aplicaciones soportadas cuando hay una llamada entrante, no registra pulsaciones de teclado, no lee contraseñas ni recopila información personal.

### d) Acceso a Contactos (`READ_CONTACTS`) *(Opcional)*
- **Finalidad:** permitir seleccionar contactos desde tu agenda para agregarlos a la lista de bloqueo y resolver el nombre del contacto cuando una app muestra el nombre agendado en lugar del número en sus notificaciones.
- **Uso de datos:** los contactos nunca salen del dispositivo.

---

## 3. Exportación de datos por el usuario
La aplicación ofrece una función manual para exportar tu lista de reglas a un archivo `.json` en la carpeta que vos elijas mediante el selector de archivos de Android. Ese archivo queda bajo tu exclusivo control.

---

## 4. Contacto
Si tenés dudas sobre esta Política de Privacidad, podés comunicarte a través del repositorio oficial del proyecto en GitHub.
