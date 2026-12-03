# Círculo — contexto del proyecto

App Android (Kotlin + Jetpack Compose + Firebase) para el **concurso de JetBrains**. Mejora la app de contactos convirtiéndola en una pequeña red social privada: cada usuario mantiene su perfil al día y decide qué ve cada **círculo** (Familia, Trabajo, amigos…) y cada contacto.

- Repo: https://github.com/Alekai55/Proyecto-JetBrains (rama `main`)
- Idioma: responder siempre en **español**.

## Flujo de trabajo
- Tras cada avance: commit atómico + push (`.\scripts\commit.ps1 "mensaje" [rutas]` o git directo).
- Mensajes convencionales en español: `feat:`, `fix:`, `chore:`, `docs:`. Los experimentos de diseño van como `test(ui): …`.
- Nunca subir `app/google-services.json` ni `local.properties` (en `.gitignore`).
- Compilar: `./gradlew :app:compileDebugKotlin` · Tests: `./gradlew :app:testDebugUnitTest`.
- Tras cambiar `firestore.rules` o `firestore.indexes.json`: `firebase deploy --only firestore:rules,firestore:indexes`.

## Arquitectura
- `data/`: `Repository` (Firebase), `Models`, `Privacy` (categorías y permisos), `SettingsStore` (DataStore).
- `ui/`: `AppRoot` (NavHost + HorizontalPager de 5 pestañas), `AppViewModel`, pantallas por carpeta.
- `ui/components/CirculoBottomBar.kt`: barra en cápsula flotante. Pestañas: Novedades · Contactos · **Mis Círculos** (central, más grande) · Yo · Ajustes. El cambio de pestaña es instantáneo (tocar o deslizar por la barra). Usa los colores del tema. Opción en Ajustes para ocultar los nombres.
- `notify/`: WorkManager (novedades cada 3 h, recordatorio semanal) y notificaciones privadas en pantalla de bloqueo.
- `widget/`: widget Glance de un círculo.

## Modelo de privacidad (implementado)
Firestore:
- `users/{uid}`: **Básico** (nombre, alias, foto, estado). Lo ven todos los contactos.
- `users/{uid}/fields/{cat}`: una categoría + `readers` (uids que la pueden leer) + `ownerUid` + `sig`.
- `users/{uid}/private/full` (perfil completo) y `private/privacy` (ajustes): solo el dueño.
- `users/{uid}/events/{id}`: novedades con `category` + `readers`.
- `users/{uid}/groups/{id}`: círculos privados con `memberIds` y `categories`.

Categorías: Contacto, Cumpleaños, Hogar, Trabajo, Pareja, Mascotas, Gustos.

Cómo se decide qué ve un contacto (de más a menos prioridad):
1. Su excepción individual (permitir / ocultar).
2. La unión de las categorías de todos sus círculos: **gana el más generoso**.
3. Si no está en ningún círculo: lo que diga `defaultCategories` (por defecto, solo Contacto).

La app recalcula los `readers` (`Repository.syncShared`, disparado desde `AppViewModel`) y solo escribe lo que cambia. Se lee todo con consultas `collectionGroup` por `readers`. Interfaz: editar círculo (plantillas), ficha de contacto ("Qué ve de ti"), Yo ("Quién ve cada dato" y "Ver mi tarjeta como…"), Ajustes → Privacidad. Tests: `app/src/test/.../PrivacyResolverTest.kt`.

## Círculos compartidos (implementado)
Conviven con los círculos privados (`users/{uid}/groups`, que solo ve su dueño). Modelo en `data/SharedCircles.kt`:
- `circles/{cid}` (`memberIds`, `code`, `activated`), `circles/{cid}/members/{uid}` (solo nombre y foto), `circleCodes/{code}`, `circleInvites/{cid_toUid}`, `users/{uid}/circleSettings/{cid}` (alias y categorías que muestro, privados).
- **Sin administradores:** cualquiera invita y cambia el nombre oficial, nadie expulsa. Salir lo borra solo para ti.
- Queda **pendiente hasta 3 miembros**. Después sigue activo aunque queden 2, y **se borra al quedar 1**.
- Entre miembros que no son contactos solo se ve **nombre y foto**. Entre contactos, lo que cada uno muestre al círculo (la excepción por persona manda).
- Los compartidos activos entran en el cálculo de privacidad a través de `privacyGroups()` (`vm.privacyGroups`).
- Para unirse: invitación desde contactos o código del círculo, aceptando siempre.

## Pantallas (estado actual)
- **Navegación:** solo con la barra inferior (el contenido no desliza entre pestañas: chocaba con el dial).
- **Contactos:** índice lateral A-Z (con Ñ y #), apodo/nombre real, deslizar → llamar / ← eliminar, borrado múltiple.
- **Ficha de contacto:** papelera arriba; botones "Su tarjeta" (lo que te comparte) y "Lo que compartes" (heredar / permitir / ocultar).
- **Acciones de la ficha:** Llamar, Correo y Ubicación. La ubicación es "Próximamente", con la alternativa de enviarla como enlace de Maps.
- **Yo (Mi tarjeta):** foto grande, código tapado hasta tocarlo, tres cajas (teléfono, email y cumpleaños), "Mis datos" con el lápiz para editar y "Quién ve cada dato" en una hoja inferior.
- **Mis Círculos:** vista Dial (por defecto), Tarjetas o Lista; se elige en Ajustes → Apariencia (`AppSettings.circlesView`).
- **Pantalla de un círculo:** foto, acciones de grupo (Ubicación, Llamada grupal, Avisos, Archivos, todas "Próximamente") y opciones (participantes, foto y nombre, qué muestras, invitar, salir).
- **Acceso:** correo o Google (Credential Manager). Apple y Microsoft aparecen como "Próximamente".
- **Novedades:** "Mi día" (`MediaItem.day`, se guardan 7 días) con vista Diario y Resumen semanal; recordatorio diario a las 21:00.
- **Círculos:** compartidos con órbita y puntos, privados con aro discontinuo y candado. Los privados se centran en sus miembros, con "Qué compartes con cada uno".
- **Onboarding** de 6 pantallas (`ui/onboarding`), que se puede volver a ver desde Ajustes → Ayuda.
- Estados predefinidos (`StatusPicker`), alertas en la parte superior y diseño adaptable (alturas mínimas, tamaños que no dependen de la escala de fuente).
- **Funciones futuras:** se muestran con `ComingSoonDialog` / `ComingSoonBadge`. En el concurso valoran más la idea que la ejecución.
- **Pendiente de decidir:** notificaciones push (FCM + Cloud Functions, plan Blaze) y Storage para los archivos.

## Identidad visual
- Logo: persona con órbitas sobre un degradado turquesa → azul marino (`docs/branding/logo-app.jpg`). Icono adaptativo con PNG por densidad e icono monocromo vectorial.
- Paleta por defecto "Turquesa": primario `#0B7F8A`, acento coral `#FF7A59`.
- Iconos de la barra: estrella (Novedades), iconos propios de contactos y "Yo" (`res/drawable/nav_*.xml`), `nav_circles.xml` en el centro, engranaje (Ajustes).

## Pendiente
- **Seguridad:** App Check, verificación de email, borrar la caché de Firestore al cerrar sesión, regenerar el código de amigo, mostrar el nombre real del remitente en las solicitudes, política de contraseñas, restringir la API key, no mostrar errores en crudo, "modo discreto" del widget.
- **Fallos menores:** cumpleaños el 29 de febrero; `saveProfile` regenera el código si falla la lectura.
- **Limitación conocida:** si un contacto te elimina, sigue en tus `readers` hasta que tu app se vuelva a sincronizar.
- Hay un cambio local sin commitear del usuario: `gradle/libs.versions.toml` (AGP 9.5.2 → 9.5.3).
- **Hoja de ruta:** iOS con Kotlin Multiplatform y Compose Multiplatform (compartir `data/` y los ViewModels; Firebase con GitLive). Android Auto / CarPlay como extra: solo mensajería y voz con plantillas.
