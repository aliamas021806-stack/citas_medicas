# 📖 Fuentes y referencias

**Proyecto:** Citas Médicas — aplicación Android de gestión de citas médicas
**Versión:** 6.7

Este documento reúne (1) la documentación técnica consultada, (2) las herramientas que se
usaron y (3) el origen real de los datos que muestra la aplicación.

---

## Índice

1. [Documentación oficial de Android](#1-documentación-oficial-de-android)
2. [Arquitectura y patrones](#2-arquitectura-y-patrones)
3. [Persistencia local: Room](#3-persistencia-local-room)
4. [Red: Retrofit y OkHttp](#4-red-retrofit-y-okhttp)
5. [Firebase (usado por REST)](#5-firebase-usado-por-rest)
6. [Interfaz de usuario](#6-interfaz-de-usuario)
7. [Herramientas de compilación](#7-herramientas-de-compilación)
8. [Pruebas](#8-pruebas)
9. [Integración continua](#9-integración-continua)
10. [Origen de los datos de la aplicación](#10-origen-de-los-datos-de-la-aplicación)
11. [Fuentes de las imágenes y recursos gráficos](#11-fuentes-de-las-imágenes-y-recursos-gráficos)
12. [Declaración sobre el uso de asistentes de IA](#12-declaración-sobre-el-uso-de-asistentes-de-ia)

---

## 1. Documentación oficial de Android

| Fuente | Uso en el proyecto |
|---|---|
| **Android Developers** — <https://developer.android.com/docs> | Documentación general del SDK |
| **Guía de arquitectura de apps** — <https://developer.android.com/topic/architecture> | Base para MVVM + capa de dominio + repositorios |
| **Guía de seguridad de red** — <https://developer.android.com/privacy-and-security/security-config> | Configuración de tráfico HTTPS |
| **`AndroidManifest.xml`** — <https://developer.android.com/guide/topics/manifest/manifest-intro> | Declaración de actividades y permisos |
| **Fragments** — <https://developer.android.com/guide/fragments> | Las 6 pantallas tipo fragmento |
| **`minSdk` / `targetSdk` / `compileSdk`** — <https://developer.android.com/guide/topics/manifest/uses-sdk-element> | Justificación de minSdk 24 y API 34 |
| **Compatibilidad de `java.time` y desugaring** — <https://developer.android.com/studio/write/java8-support-table> | Por qué se activó `coreLibraryDesugaring` para usar `LocalDate` desde Android 7 |

**Decisión derivada de esta documentación:** `minSdk = 24` (Android 7.0). Las clases
`java.time` requieren API 26, así que se habilitó el *desugaring* para no subir el mínimo
y aun así tener fechas modernas.

---

## 2. Arquitectura y patrones

| Fuente | Uso en el proyecto |
|---|---|
| **Guía de arquitectura de apps (Google)** — <https://developer.android.com/topic/architecture/recommended-architecture> | Modelo de capas: UI → ViewModel → dominio → datos |
| **Guía de capa de datos** — <https://developer.android.com/topic/architecture/data-layer> | Patrón repositorio e inversión de dependencias |
| **Guía de estado de UI** — <https://developer.android.com/topic/architecture/ui-layer/state-production> | Clase `Resource<T>` con `LOADING` / `SUCCESS` / `ERROR` |
| **ViewModels y `LiveData`** — <https://developer.android.com/topic/libraries/architecture/viewmodel> <br> <https://developer.android.com/topic/libraries/architecture/livedata> | Reactividad de las pantallas |
| **Offline-first** — <https://developer.android.com/topic/architecture/data-layer/offline-first> | Room como fuente de verdad + sincronización posterior |

**Decisión derivada:** el backend se elige en **un solo archivo** (`RepositoryProvider`),
para que cambiar de Firestore a mock (o al revés) no toque ViewModel ni pantallas.

---

## 3. Persistencia local: Room

| Fuente | Uso |
|---|---|
| **Room — documentación oficial** — <https://developer.android.com/training/data-storage/room> | Base de datos SQLite local |
| **Room: entidades, DAO y base de datos** — <https://developer.android.com/training/data-storage/room/defining-data> | Modelo de la capa local |
| **Migraciones de Room** — <https://developer.android.com/training/data-storage/room/migrating-db-versions> | Cambios de esquema entre versiones |
| **Room 2.6.1 (versión fijada)** — <https://developer.android.com/jetpack/androidx/releases/room> | Versión usada en `build.gradle` |

**Uso concreto:** las citas se guardan en SQLite. Room es la **fuente de verdad de la
pantalla**; Firestore va detrás como sincronización.

---

## 4. Red: Retrofit y OkHttp

| Fuente | Uso |
|---|---|
| **Retrofit — documentación** — <https://square.github.io/retrofit/> | Cliente HTTP para las llamadas REST a Firebase |
| **Retrofit: anotaciones y `@Path`** — <https://square.github.io/retrofit/2.x/retrofit/> | Definición de la interfaz de Firestore |
| **OkHttp** — <https://square.github.io/okhttp/> | Transporte, interceptor de cabeceras e interceptor mock |
| **OkHttp: interceptores** — <https://square.github.io/okhttp/features/interceptors/> | `MockInterceptor` (respaldo sin conexión) y `AuthHeaderInterceptor` |
| **Gson** — <https://github.com/google/gson> | Serialización de los documentos de Firestore |
| **Retrofit 2.9 · OkHttp 4.12 · Gson 2.10.1** | Versiones fijadas en `build.gradle` |

---

## 5. Firebase (usado por REST)

> **Nota clave:** este proyecto **no incluye el SDK de Firebase para Android**. Todo se
> hace con peticiones HTTP directas mediante Retrofit, siguiendo estas referencias.

### 5.1 Authentication (Identity Toolkit)

| Fuente | Uso |
|---|---|
| **Firebase Auth REST API** — <https://firebase.google.com/docs/reference/rest/auth> | Documentación de los endpoints de autenticación |
| **Iniciar sesión con correo y contraseña (REST)** — `accounts:signInWithPassword` | Login |
| **Registrar cuenta (REST)** — `accounts:signUp` | Registro |
| **Intentar renovar el token** — `securetoken.googleapis.com/v1/token` <br> <https://firebase.google.com/docs/reference/rest/auth#section-refresh-token> | Renovación automática de la sesión |
| **Códigos de error de Authentication** — <https://firebase.google.com/docs/auth/admin/errors> | Traducir los errores al español |
| **Firebase Authentication (visión general)** — <https://firebase.google.com/docs/auth> | Conceptos de cuenta y token |

### 5.2 Cloud Firestore (API v1 REST)

| Fuente | Uso |
|---|---|
| **Firestore REST API — referencia** — <https://firebase.google.com/docs/firestore/reference/rest> | Base de todas las consultas |
| **Listar documentos** — `GET /v1/projects/{projectId}/databases/{db}/documents/{collection}` | Cargar catálogos |
| **Obtener un documento** — `GET .../{collection}/{docId}` | Leer `/users/{uid}` |
| **Crear documento** — `POST .../{collection}` | Registrar usuario, crear cita |
| **Actualizar con `updateMask`** — `PATCH .../{collection}/{docId}` <br> <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/patch> | Evita reemplazar el documento entero (fue un error real) |
| **Borrar documento** — `DELETE .../{collection}/{docId}` | Cancelar cita |
| **Consultar con `runQuery`** — `POST .../documents:runQuery` <br> <https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/runQuery> | Agenda del médico filtrada por `doctorId` |
| **`StructuredQuery` y `CompositeFilter`** — <https://firebase.google.com/docs/firestore/reference/rest/v1/StructuredQuery> | Estructura correcta de los filtros |
| **Tipos de valor (`Value`)** — <https://firebase.google.com/docs/firestore/reference/rest/v1/Value> | `stringValue`, `integerValue`, `timestampValue`… |

### 5.3 Reglas de seguridad

| Fuente | Uso |
|---|---|
| **Reglas de seguridad de Firestore** — <https://firebase.google.com/docs/firestore/security/get-started> | Sintaxis de `firestore.rules` |
| **Escribir condiciones** — <https://firebase.google.com/docs/firestore/security/rules-conditions> | Reglas por rol y por propietario |
| **Referencia de reglas** — <https://firebase.google.com/docs/firestore/security/rules-reference> | Funciones y variables disponibles |
| **Emulador de Firestore** — <https://firebase.google.com/docs/emulator-suite/connect_firestore> | Probar las reglas antes de publicarlas |

**Reglas implementadas y probadas:** un paciente solo lee sus citas; un médico solo lee las
citas con su `doctorId`; un paciente no puede ascenderse a médico; solo el administrador
crea fichas de médicos.

### 5.4 Documentación general

- **Firebase — documentación** — <https://firebase.google.com/docs>
- **Consola de Firebase** — <https://console.firebase.google.com/>

---

## 6. Interfaz de usuario

| Fuente | Uso |
|---|---|
| **Material Design 3** — <https://m3.material.io/> | Sistema de diseño de la aplicación |
| **Material Design 3 para Android** — <https://developer.android.com/develop/ui/views/theming/material3> | Temas y componentes |
| **Componentes de Material** — <https://developer.android.com/guide/topics/ui/look-and-feel> | Botones, tarjetas, campos de texto |
| **`CardView`** — <https://developer.android.com/develop/ui/views/layout/cardview> | Tarjetas de médicos y citas |
| **`RecyclerView`** — <https://developer.android.com/develop/ui/views/layout/recyclerview> | Todas las listas |
| **`BottomNavigationView`** — <https://developer.android.com/reference/com/google/android/material/bottomnavigation/BottomNavigationView> | Barra inferior por rol |
| **Guía de diseño adaptable** — <https://developer.android.com/develop/ui/compose/layouts/adaptive> | Layouts alternativos para tablet (`layout-sw600dp`) |
| **Accesibilidad** — <https://developer.android.com/guide/topics/ui/accessibility> | Contraste y tamaños táctiles |
| **Guía de estilo de escritura** — <https://m3.material.io/foundations/content-design/style-guide> | Textos claros y en español |

**Decisión derivada:** los textos de la interfaz están **centralizados** en
`res/values/strings.xml` (230 líneas). Ninguna cadena visible está escrita directamente en
el código Java.

---

## 7. Herramientas de compilación

| Fuente | Uso |
|---|---|
| **Gradle — documentación** — <https://docs.gradle.org/> | Sistema de compilación (versión 8.7) |
| **Android Gradle Plugin 8.5.2** — <https://developer.android.com/build/releases/gradle-plugin> | Plugin de Android |
| **Gradle Wrapper** — <https://docs.gradle.org/current/userguide/gradle_wrapper.html> | Compilación reproducible |
| **Firma de aplicaciones** — <https://developer.android.com/studio/publish/app-signing> | `key.properties` + keystore |
| **Esquemas de firma v1/v2/v3** — <https://source.android.com/docs/security/features/apksigning> | Instalación en Android 7 y superiores |
| **`applicationVariants` (nombre del APK)** — <https://developer.android.com/build/gradle-tips> | Renombrar la salida a `CitasMedicas-v6.7.apk` |
| **Java 17 / JDK 21** — <https://adoptium.net/> | Temurin 21 en CI, bytecode Java 17 |
| **Lint de Android** — <https://developer.android.com/studio/write/lint> | `app/lint.xml` con supresiones documentadas |

---

## 8. Pruebas

| Fuente | Uso |
|---|---|
| **JUnit 4** — <https://junit.org/junit4/> | Framework de pruebas (4.13.2) |
| **Robolectric** — <https://robolectric.org/> | Probar Android sin emulador (4.14.1) |
| **`InstantTaskExecutorRule`** — <https://developer.android.com/reference/androidx/arch/core/executor/testing/InstantTaskExecutorRule> | Hacer que `LiveData` emita en pruebas |
| **Pruebas en Android** — <https://developer.android.com/training/testing> | Guía general |
| **Espresso** — <https://developer.android.com/training/testing/espresso> | Pruebas de interfaz (declarado) |

**Resultado:** 341 pruebas, 0 fallos, 0 errores, 1 omitida (requiere hardware real).

---

## 9. Integración continua

| Fuente | Uso |
|---|---|
| **GitHub Actions — documentación** — <https://docs.github.com/es/actions> | Compilación automática del APK |
| **`actions/checkout`** — <https://github.com/actions/checkout> | Obtener el código |
| **`actions/setup-java`** — <https://github.com/actions/setup-java> | Instalar JDK 21 (Temurin) |
| **`actions/upload-artifact`** — <https://github.com/actions/upload-artifact> | Publicar el APK y el AAB |
| **Android SDK en CI** — <https://github.com/android-actions/setup-android> | Configuración del SDK |
| **Git — documentación** — <https://git-scm.com/doc> | Control de versiones |

El workflow está en [`.github/workflows/android.yml`](../.github/workflows/android.yml) y
lleva **46 ejecuciones**, 45 en verde.

---

## 10. Origen de los datos de la aplicación

Esta es la parte que suele generar dudas en la revisión: **de dónde salen los médicos, los
pacientes y las especialidades** que se ven en la app.

### 10.1 Datos de demostración (mock)

| Qué | Cantidad | Origen |
|---|---|---|
| Especialidades médicas | **8** | Catálogo definido por el equipo a partir de especialidades médicas de uso común |
| Médicos | **10** | **Datos ficticios creados por el equipo** con apoyo de un asistente de IA para la redacción de las reseñas |
| Pacientes | **10** | **Datos ficticios creados por el equipo**, sin correspondencia con personas reales |
| Reseñas de médicos | **10** | **Texto redactado por el equipo** (con apoyo de IA), no copiado de ninguna web |

Los datos viven en `data/mock/MockData.java` y se usan (a) cuando no hay conexión y
(b) mientras no se configure Firebase.

### 10.2 Datos reales

| Qué | Origen |
|---|---|
| Cuentas de usuario | Creadas **por el equipo** en Firebase Authentication, con correos `@example.com` |
| Citas | Creadas **por el equipo** al probar la aplicación |
| Fichas de médicos y expedientes | Creadas **por el equipo** en Cloud Firestore |

> **Ningún dato personal real de terceros** fue usado en el proyecto. Los nombres de
> médicos y pacientes son ficticios y los correos usan el dominio reservado `example.com`,
> que no puede recibir correo.

### 10.3 Nombres de especialidades médicas

La información descriptiva de las especialidades (por ejemplo, «Diagnóstico y tratamiento de
enfermedades del corazón» para Cardiología) es **redacción propia** basada en definiciones
de uso común. Si se quiere citar una fuente formal para esas descripciones, las referencias
adecuadas serían:

- **Organización Mundial de la Salud** — <https://www.who.int/es>
- **Organización Panamericana de la Salud** — <https://www.paho.org/es>
- **National Institutes of Health (NIH)** — <https://www.nih.gov/>
- **MedlinePlus en español** — <https://medlineplus.gov/spanish/>

---

## 11. Fuentes de las imágenes y recursos gráficos

**La aplicación no usa fotografías ni imágenes externas.** Todos los recursos gráficos son
propios y generados por código o por el propio equipo:

| Recurso | Tipo | Origen |
|---|---|---|
| Icono de la aplicación | Vector propio | `res/drawable/ic_launcher_foreground.xml` + `ic_launcher_background.xml` (Adaptive Icon) |
| Fondos de avatar y cabecera | Formas XML | `bg_avatar.xml`, `bg_header.xml`, `bg_badge.xml` |
| Chips y horarios | Formas XML | `bg_chip.xml`, `bg_slot.xml`, `bg_day.xml` |
| Iconos de la interfaz | Emoji del sistema | Se usan caracteres Unicode (⭐ 🏥 📅 🕒 🎂 🩸 ⚠️ 📱 🩺), no imágenes |
| Tipografía | Fuente del sistema | Sin fuentes externas descargadas |
| Paleta de colores | Definida por el equipo | `res/values/colors.xml` |

**Ventaja:** no hay dependencias de licencias de terceros ni riesgo de uso indebido de
imágenes.

---

## 12. Declaración sobre el uso de asistentes de IA

Para que la entrega sea transparente:

- Se utilizó un **asistente de IA (Claude, de Anthropic)** como apoyo para: redactar y
  revisar código, generar los textos de las reseñas ficticias de los médicos, redactar
  parte de la documentación y diagnosticar errores.
- **Todas las decisiones de arquitectura, las reglas de negocio y la validación de la
  aplicación** fueron revisadas y aprobadas por el equipo.
- Los datos de médicos y pacientes son **ficticios** y no representan a personas reales.
- La bibliografía de este documento es verificable: todas las URLs apuntan a documentación
  oficial o a repositorios de los proyectos citados.

Si la asignatura exige declarar el uso de IA, esta sección sirve como declaración.

---

## Ver también

- ⚙️ [FUNCIONALIDADES.md](FUNCIONALIDADES.md) — qué hace la aplicación
- 👥 [INTEGRANTES.md](INTEGRANTES.md) — el equipo
- 📱 [RELACION_IPA.md](RELACION_IPA.md) — relación con el IPA validado en clase
- 🏠 [../README.md](../README.md) — documentación técnica completa
