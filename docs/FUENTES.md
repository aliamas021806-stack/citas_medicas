# 📖 Fuentes y referencias

**Proyecto:** Citas Médicas — aplicación Android de gestión de citas médicas
**Versión:** 6.7

Este documento reúne la documentación técnica consultada, las herramientas empleadas y el
origen real de los datos que muestra la aplicación. Las fuentes están escritas **en texto
plano con su enlace**, sin formato de citación académica (APA u otro), para que cualquiera
pueda abrirlas y verificarlas.

---

## 1. Documentación oficial de Android

- Android Developers — documentación general del SDK
  <https://developer.android.com/docs>

- Guía de arquitectura de aplicaciones — base del modelo MVVM + capas de dominio y datos
  <https://developer.android.com/topic/architecture>

- Arquitectura recomendada para apps Android
  <https://developer.android.com/topic/architecture/recommended-architecture>

- Guía de la capa de datos y patrón repositorio
  <https://developer.android.com/topic/architecture/data-layer>

- Guía del estado de la interfaz (state production)
  <https://developer.android.com/topic/architecture/ui-layer/state-production>

- Guía offline-first — Room como fuente de verdad y sincronización posterior
  <https://developer.android.com/topic/architecture/data-layer/offline-first>

- ViewModel y LiveData
  <https://developer.android.com/topic/libraries/architecture/viewmodel>
  <https://developer.android.com/topic/libraries/architecture/livedata>

- Fragments — las 5 pantallas tipo fragmento
  <https://developer.android.com/guide/fragments>

- AndroidManifest.xml — declaración de actividades y permisos
  <https://developer.android.com/guide/topics/manifest/manifest-intro>

- Elemento uses-sdk (minSdk, targetSdk, compileSdk)
  <https://developer.android.com/guide/topics/manifest/uses-sdk-element>

- Compatibilidad de Java 8+ y desugaring — por qué se puede usar java.time desde API 24
  <https://developer.android.com/studio/write/java8-support-table>

- Guía de seguridad de red
  <https://developer.android.com/privacy-and-security/security-config>

**Decisión derivada:** se fijó `minSdk = 24` (Android 7.0). Las clases `java.time` requieren
API 26, así que se activó el *desugaring* para no subir el mínimo y aun así tener fechas
modernas.

---

## 2. Persistencia local: Room

- Room — documentación oficial
  <https://developer.android.com/training/data-storage/room>

- Room: definir entidades, DAO y base de datos
  <https://developer.android.com/training/data-storage/room/defining-data>

- Room: migraciones de esquema entre versiones
  <https://developer.android.com/training/data-storage/room/migrating-db-versions>

- Notas de la versión Room 2.6.1 (versión fijada en el proyecto)
  <https://developer.android.com/jetpack/androidx/releases/room>

**Uso concreto:** las citas se guardan en SQLite. Room es la fuente de verdad de la pantalla;
Firestore actúa detrás como capa de sincronización.

---

## 3. Red: Retrofit, OkHttp y Gson

- Retrofit — documentación oficial
  <https://square.github.io/retrofit/>

- Retrofit 2.x — referencia de anotaciones y `@Path`
  <https://square.github.io/retrofit/2.x/retrofit/>

- OkHttp — documentación oficial
  <https://square.github.io/okhttp/>

- OkHttp — interceptores
  <https://square.github.io/okhttp/features/interceptors/>

- Gson — serialización JSON de Google
  <https://github.com/google/gson>

**Uso concreto:** `MockInterceptor` (respaldo sin conexión), `AuthHeaderInterceptor`
(cabeceras de autenticación) y las llamadas REST a Firebase. Versiones fijadas: Retrofit
2.9, OkHttp 4.12, Gson 2.10.1.

---

## 4. Firebase (usado por REST)

> **Nota:** el proyecto **no incluye el SDK de Firebase para Android**. Toda la comunicación
> se hace con peticiones HTTP directas mediante Retrofit.

### 4.1 Firebase Authentication (Identity Toolkit)

- Firebase Auth REST API — referencia de los endpoints
  <https://firebase.google.com/docs/reference/rest/auth>

- Iniciar sesión con correo y contraseña (`accounts:signInWithPassword`)
  <https://firebase.google.com/docs/reference/rest/auth#section-sign-in-email-password>

- Registrar una cuenta nueva (`accounts:signUp`)
  <https://firebase.google.com/docs/reference/rest/auth#section-create-email-password>

- Renovar el token de sesión (securetoken)
  <https://firebase.google.com/docs/reference/rest/auth#section-refresh-token>

- Códigos de error de Authentication — usados para traducir los mensajes al español
  <https://firebase.google.com/docs/auth/admin/errors>

- Firebase Authentication — conceptos generales
  <https://firebase.google.com/docs/auth>

### 4.2 Cloud Firestore (API REST v1)

- Firestore REST API — referencia completa
  <https://firebase.google.com/docs/firestore/reference/rest>

- Listar documentos
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/list>

- Obtener un documento
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/get>

- Crear un documento
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/createDocument>

- Actualizar un documento con `updateMask`
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/patch>

  > Sin `updateMask` la petición PATCH **reemplaza el documento entero** y borra los campos
  > que no se envían. Fue un error real durante el desarrollo y está documentado en el
  > [README](../README.md).

- Borrar un documento
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/delete>

- Consultar con `runQuery` — usada para la agenda del médico filtrada por `doctorId`
  <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/runQuery>

- Estructura `StructuredQuery` y `CompositeFilter` — forma correcta de los filtros
  <https://firebase.google.com/docs/firestore/reference/rest/v1/StructuredQuery>

- Tipos de valor (`Value`): stringValue, integerValue, timestampValue…
  <https://firebase.google.com/docs/firestore/reference/rest/v1/Value>

### 4.3 Reglas de seguridad

- Reglas de seguridad de Firestore — introducción y sintaxis
  <https://firebase.google.com/docs/firestore/security/get-started>

- Escribir condiciones en las reglas (por rol y por propietario)
  <https://firebase.google.com/docs/firestore/security/rules-conditions>

- Referencia del lenguaje de reglas
  <https://firebase.google.com/docs/firestore/security/rules-reference>

- Emulador de Firestore — probar las reglas antes de publicarlas
  <https://firebase.google.com/docs/emulator-suite/connect_firestore>

**Reglas implementadas y probadas:** un paciente solo lee sus propias citas; un médico solo
lee las citas con su `doctorId`; un paciente no puede ascenderse a médico; solo el
administrador crea fichas de médicos.

### 4.4 Documentación general

- Firebase — documentación
  <https://firebase.google.com/docs>

- Consola de Firebase
  <https://console.firebase.google.com/>

### 4.5 Estructura de `google-services.json`

- Estructura del archivo de configuración `google-services.json` (bloques `client` por
  plataforma)
  <https://firebase.google.com/docs/android/setup#config-file>

> **Única referencia a iOS en el repositorio:** el script
> `tools/configurar_firebase.py` tiene un comentario que menciona que el bloque `client` de
> `google-services.json` puede contener varias apps (`android`, `ios`, `web`). Es solo una
> nota sobre el formato del archivo de configuración de Firebase, **no** una referencia a
> una aplicación iOS de este proyecto. Ver [RELACION_IPA.md](RELACION_IPA.md).

---

## 5. Interfaz de usuario

- Material Design 3 — sistema de diseño
  <https://m3.material.io/>

- Material Design 3 en Android — temas y componentes
  <https://developer.android.com/develop/ui/views/theming/material3>

- Componentes y estilos de Material
  <https://developer.android.com/guide/topics/ui/look-and-feel>

- CardView
  <https://developer.android.com/develop/ui/views/layout/cardview>

- RecyclerView
  <https://developer.android.com/develop/ui/views/layout/recyclerview>

- BottomNavigationView — barra inferior que cambia según el rol
  <https://developer.android.com/reference/com/google/android/material/bottomnavigation/BottomNavigationView>

- Diseño adaptable y layouts alternativos para tablet
  <https://developer.android.com/develop/ui/views/layout/supporting-multiple-screens>

- Accesibilidad
  <https://developer.android.com/guide/topics/ui/accessibility>

- Guía de estilo de contenido de Material 3 — redacción de textos claros
  <https://m3.material.io/foundations/content-design/style-guide>

**Decisión derivada:** todos los textos visibles están centralizados en
`res/values/strings.xml` (230 líneas). Ninguna cadena de la interfaz está escrita
directamente en el código Java.

---

## 6. Herramientas de compilación

- Gradle — documentación oficial (versión 8.7)
  <https://docs.gradle.org/>

- Gradle Wrapper — compilación reproducible
  <https://docs.gradle.org/current/userguide/gradle_wrapper.html>

- Android Gradle Plugin — notas de la versión 8.5.2
  <https://developer.android.com/build/releases/gradle-plugin>

- Firma de aplicaciones Android
  <https://developer.android.com/studio/publish/app-signing>

- Esquemas de firma de APK v1, v2 y v3
  <https://source.android.com/docs/security/features/apksigning>

- Consejos de Gradle (renombrado de la salida del APK)
  <https://developer.android.com/build/gradle-tips>

- Lint de Android — reglas y supresiones documentadas
  <https://developer.android.com/studio/write/lint>

- Eclipse Temurin (JDK 21)
  <https://adoptium.net/>

---

## 7. Pruebas

- JUnit 4 — framework de pruebas (versión 4.13.2)
  <https://junit.org/junit4/>

- Robolectric — ejecutar Android sin emulador (versión 4.14.1)
  <https://robolectric.org/>

- `InstantTaskExecutorRule` — hacer que LiveData emita en pruebas
  <https://developer.android.com/reference/androidx/arch/core/executor/testing/InstantTaskExecutorRule>

- Pruebas en Android — guía general
  <https://developer.android.com/training/testing>

- Espresso — pruebas de interfaz
  <https://developer.android.com/training/testing/espresso>

**Resultado:** 341 pruebas, 0 fallos, 0 errores, 1 omitida (requiere hardware real).

---

## 8. Integración continua

- GitHub Actions — documentación
  <https://docs.github.com/es/actions>

- `actions/checkout`
  <https://github.com/actions/checkout>

- `actions/setup-java`
  <https://github.com/actions/setup-java>

- `actions/upload-artifact` — publicar el APK y el AAB
  <https://github.com/actions/upload-artifact>

- Git — documentación
  <https://git-scm.com/doc>

El workflow está en [`.github/workflows/android.yml`](../.github/workflows/android.yml).

---

## 9. Origen de los datos de la aplicación

Esta es la parte que suele generar dudas en la revisión: de dónde salen los médicos, los
pacientes y las especialidades que se ven en la app.

### 9.1 Datos de demostración (mock)

Todos los datos de demostración están en `data/mock/MockData.java` y se usan cuando no hay
conexión o cuando Firebase no está configurado.

- **Especialidades médicas — 8.** Catálogo definido por el equipo a partir de especialidades
  médicas de uso común. Las descripciones son redacción propia.

- **Médicos — 10.** Datos **ficticios creados por el equipo**, con apoyo de un asistente de
  IA para la redacción de las reseñas. Los nombres no corresponden a profesionales reales.

- **Pacientes — 10.** Datos **ficticios creados por el equipo**: nombre, edad, grupo
  sanguíneo, alergias, condiciones crónicas, estatura, peso y contacto de emergencia. No
  corresponden a personas reales.

- **Reseñas de médicos — 10.** Texto **redactado por el equipo** con apoyo de IA. No está
  copiado de ninguna página web ni de ninguna plataforma de opiniones.

- **Horarios de consulta.** 08:00, 09:00, 10:00, 11:00, 12:00, 15:00, 16:00, 17:00 y 18:00.
  Los domingos no hay atención. La ocupación de cada horario se calcula de forma
  determinista, para que la app muestre siempre los mismos datos de demostración.

### 9.2 Datos reales

- **Cuentas de usuario:** creadas por el equipo en Firebase Authentication, usando correos
  con el dominio reservado `example.com` (que no puede recibir ni enviar correo).

- **Citas:** creadas por el equipo durante las pruebas de la aplicación.

- **Fichas de médicos y expedientes:** creadas por el equipo en Cloud Firestore.

> **No se usó ningún dato personal real de terceros.** Los nombres de médicos y pacientes son
> ficticios, y los correos usan un dominio reservado para documentación.

### 9.3 Fuentes formales sobre especialidades médicas

Si se requiere citar una fuente institucional para las descripciones de las especialidades,
las referencias adecuadas serían:

- Organización Mundial de la Salud
  <https://www.who.int/es>

- Organización Panamericana de la Salud
  <https://www.paho.org/es>

- National Institutes of Health (NIH)
  <https://www.nih.gov/>

- MedlinePlus en español
  <https://medlineplus.gov/spanish/>

---

## 10. Origen de los recursos gráficos

**La aplicación no usa fotografías ni imágenes externas.** Todos los recursos son propios y
generados por código XML o por el propio equipo:

- **Icono de la aplicación:** vector propio (`res/drawable/ic_launcher_foreground.xml` y
  `ic_launcher_background.xml`), con Adaptive Icon.

- **Fondos y formas:** archivos XML propios (`bg_avatar.xml`, `bg_header.xml`, `bg_badge.xml`,
  `bg_chip.xml`, `bg_slot.xml`, `bg_day.xml`).

- **Iconos de la interfaz:** emoji del sistema operativo (⭐ 🏥 📅 🕒 🎂 🩸 ⚠️ 📱 🩺 📌 ✅ ❌).
  Son caracteres Unicode, no imágenes.

- **Tipografía:** fuente del sistema. No se descargaron fuentes externas.

- **Paleta de colores:** definida por el equipo en `res/values/colors.xml`.

**Ventaja:** no hay dependencias de licencias de terceros ni riesgo de uso indebido de
imágenes.

---

## 11. Declaración sobre el uso de asistentes de IA

Para que la entrega sea transparente:

- Se utilizó un **asistente de IA (Claude, de Anthropic)** como apoyo para: redactar y
  revisar código, generar los textos de las reseñas ficticias de los médicos, redactar parte
  de la documentación y diagnosticar errores.

- **Todas las decisiones de arquitectura, las reglas de negocio y la validación de la
  aplicación** fueron revisadas y aprobadas por el equipo.

- Los datos de médicos y pacientes son **ficticios** y no representan a personas reales.

- Todas las fuentes de este documento son verificables: los enlaces apuntan a documentación
  oficial o a los repositorios de los proyectos citados.

---

## Ver también

- ⚙️ [FUNCIONALIDADES.md](FUNCIONALIDADES.md) — qué hace la aplicación
- 👥 [INTEGRANTES.md](INTEGRANTES.md) — el equipo y sus roles
- 📱 [RELACION_IPA.md](RELACION_IPA.md) — relación con el IPA validado en clase
- 🏠 [README.md](README.md) — índice de la documentación
