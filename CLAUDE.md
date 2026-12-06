# Círculo — contexto del proyecto

App Kotlin Multiplatform (Android, iOS y Android Auto; Compose Multiplatform + Firebase) para el **concurso de JetBrains**. Mejora la app de contactos convirtiéndola en una pequeña red social privada: cada usuario mantiene su perfil al día y decide qué ve cada **círculo** (Familia, Trabajo, amigos…) y cada contacto.

- Repo: https://github.com/Alekai55/Proyecto-JetBrains (rama `main`)
- Idioma: responder siempre en **español**.

## Flujo de trabajo
- Tras cada avance: commit atómico + push (`.\scripts\commit.ps1 "mensaje" [rutas]` o git directo).
- Mensajes convencionales en español: `feat:`, `fix:`, `chore:`, `docs:`, `style:`, `perf:`.
- Nunca subir `androidApp/google-services.json`, `iosApp/iosApp/GoogleService-Info.plist` ni `local.properties`.
- Comprobar: `./gradlew ktlintCheck :core:testAndroidHostTest :shared:testAndroidHostTest :androidApp:assembleDebug`.
- iOS solo compila en macOS: workflow `.github/workflows/ios.yml` (manual o en `main`).
- Tras cambiar `firestore.rules` o `firestore.indexes.json`: `firebase deploy --only firestore:rules,firestore:indexes` (proyecto `circulo-8ef84`).

## Arquitectura (Kotlin Multiplatform)
- `core/`: dominio puro (`com.circulo.domain`): categorías, `PrivacyResolver`, círculos privados y compartidos, `ProfileChanges`. Tests en Android y simulador iOS.
- `shared/`: `data/` (`CirculoRepository`, `FirebaseRepository` con GitLive, `DemoRepository`, `Repositories`, `SettingsStore`, agenda) y `ui/` (toda la interfaz en Compose Multiplatform, `AppViewModel`, navegación tipada). `androidMain`/`iosMain` solo para selectores del sistema (fotos, agenda, ubicación, compartir, portapapeles).
- `androidApp/`: `MainActivity`, Android Auto (`car/`, categoría CALLING), widget Glance de un círculo, recordatorio de cumpleaños (WorkManager).
- `iosApp/`: proyecto Xcode, Firebase iOS por SPM, `FirebaseApp.configure()` si hay plist.
- Sin configuración de Firebase la app arranca en **modo demo** con datos de ejemplo.
- Directorios sin el prefijo de paquete común (`com/circulo`), según las convenciones de Kotlin; estilo comprobado con ktlint (`intellij_idea`).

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

## Identidad visual
- Logo: persona con órbitas sobre un degradado turquesa → azul marino (`docs/branding/logo-app.jpg`). Icono adaptativo con PNG por densidad e icono monocromo vectorial.
- Paleta por defecto "Turquesa": primario `#0B7F8A`, acento coral `#FF7A59`.
- Iconos de la barra: estrella (Novedades), iconos propios de contactos y "Yo" (`res/drawable/nav_*.xml`), `nav_circles.xml` en el centro, engranaje (Ajustes).

## Entrega del concurso
- Cierre: 7 de diciembre de 2026, 23:59 CET. Entrega individual (Patochos). Licencia MIT, README en inglés con instrucciones por plataforma, ensayo de 300 palabras.
- Puntuación: 40 % creatividad, 40 % uso de KMP / código compartido, 20 % convenciones de Kotlin.
