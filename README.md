# Círculo

Libreta de contactos social: cada persona mantiene su tarjeta al día y su gente la ve actualizada.

**Stack:** Kotlin 100 % · Jetpack Compose + Material 3 · Navigation (rutas tipadas) · Firebase Auth + Firestore · WorkManager · Glance (widget) · DataStore.
AGP 9.4.1 · Kotlin 2.2.10 · Gradle 9.9.1 · minSdk 26 · targetSdk 36.

## Puesta en marcha (≈10 min)

1. https://console.firebase.google.com → **Crear proyecto** (plan gratuito Spark vale).
2. **Añadir app Android** → paquete `com.circulo.app` → descargar `google-services.json` → copiar a `app/`.
3. **Authentication** → Sign-in method → activar **Correo/contraseña**.
4. **Firestore Database** → Crear base de datos (región `eur3`) → pestaña **Reglas** → pegar `firestore.rules` → Publicar.
5. Abrir la carpeta `Circulo` en Android Studio → Run.

> Sin `google-services.json` el build falla en `processDebugGoogleServices`: es lo esperado.

## Funcionalidades

| Área | Detalle |
|---|---|
| Perfil | Nombre, alias, teléfono, email, redes, estado, cumpleaños, casa, pareja (nombre opcional), trabajo/horario/dirección, mascotas, hobbies, alergias/dieta, ideas de regalo, foto |
| Contactos | Se agregan con código de 6 letras → solicitud → aceptar. Datos en tiempo real |
| Ficha | Teléfono → llamar · Dirección → Google Maps · Cumpleaños → Calendario (evento anual) · SMS · WhatsApp |
| Mi semana | Series/pelis/juegos/libros/podcasts con valoración. Sugerencias de lo que ve tu círculo |
| Novedades | "Tu grupo Familia ha visto Dexter", cambios recientes de tus contactos |
| Notificaciones | Cambios importantes, recomendaciones, cumpleaños (mismo día), pregunta semanal (domingo 19:00) |
| Grupos | Privados (Familia, Amigos…), filtros en la lista |
| Widget | Muestra un grupo con botón de llamada por persona y aviso de cumpleaños próximos |
| Ajustes | Claro/oscuro/sistema, Material You, 6 paletas de color, tamaño de texto |

## Arquitectura

```
data/      Models · Repository (Firestore) · SettingsStore (DataStore) · ServiceLocator
ui/        AppRoot (navegación) · AppViewModel · pantallas por feature · theme
notify/    Notifier · Scheduler · UpdatesWorker (cada 3 h) · WeeklyReminderWorker
widget/    GroupWidget (Glance) · GroupWidgetConfigActivity
util/      Intents (llamar, Maps, calendario), fechas, imágenes
```

**Firestore**
```
users/{uid}                      perfil (foto en base64, ~20 KB → no hace falta Storage ni plan Blaze)
users/{uid}/contacts/{otherUid}  relación aceptada, bidireccional
users/{uid}/groups/{id}          grupos privados
users/{uid}/events/{id}          novedades generadas al guardar el perfil
codes/{code}                     código → uid
requests/{from_to}               solicitudes pendientes
```

**Notificaciones sin servidor:** al guardar el perfil se escriben `events`; cada teléfono los consulta con WorkManager y crea notificaciones locales. Funciona en el plan gratuito. Retardo máximo ≈3 h (configurable en `Scheduler`).

## Siguientes pasos sugeridos

- Push instantáneo con Cloud Functions + FCM (requiere plan Blaze).
- Visibilidad por campo/grupo (p. ej. dirección solo para Familia).
- Agregar por QR o enlace de invitación (Dynamic Links está descontinuado → App Links propios).
- Importar contactos del teléfono y detectar quién ya usa Círculo.
- Búsqueda de títulos con API (TMDB / IGDB / OpenLibrary) para portadas.
- Limpieza periódica de `events` antiguos.
