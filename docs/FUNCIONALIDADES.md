# ⚙️ Funcionalidades de la aplicación

**Citas Médicas** es una aplicación Android nativa para **agendar y gestionar citas médicas**.
Tiene tres tipos de usuario y cada uno ve una aplicación distinta.

---

## Índice

1. [Resumen](#1-resumen)
2. [Los tres roles](#2-los-tres-roles)
3. [Funciones del Paciente](#3-funciones-del-paciente)
4. [Funciones del Médico](#4-funciones-del-médico)
5. [Funciones del Administrador](#5-funciones-del-administrador)
6. [Funciones comunes (transversales)](#6-funciones-comunes-transversales)
7. [Pantallas de la aplicación](#7-pantallas-de-la-aplicación)
8. [Base de datos (Firestore)](#8-base-de-datos-firestore)
9. [Arquitectura del software](#9-arquitectura-del-software)
10. [Funcionamiento sin internet](#10-funcionamiento-sin-internet)
11. [Validaciones implementadas](#11-validaciones-implementadas)
12. [Mensajes de error al usuario](#12-mensajes-de-error-al-usuario)
13. [Seguridad](#13-seguridad)
14. [Tecnologías utilizadas](#14-tecnologías-utilizadas)
15. [Calidad y pruebas](#15-calidad-y-pruebas)
16. [Lo que la aplicación NO hace](#16-lo-que-la-aplicación-no-hace)

---

## 1. Resumen

La aplicación resuelve el problema de **pedir una cita con un médico** sin tener que llamar
por teléfono. Un paciente busca una especialidad, elige un doctor, ve sus horarios libres y
reserva. El médico ve su agenda del día, marca a quién ya atendió y a quién no llegó. El
administrador da de alta a los médicos.

**En una frase:** es un sistema de reserva de citas médicas con tres roles, datos en la nube
y funcionamiento sin conexión.

---

## 2. Los tres roles

Al iniciar sesión, la aplicación **detecta automáticamente** qué tipo de usuario eres y
carga la pantalla correspondiente. No hay un selector manual: el rol viene de la base de datos.

| Rol | Nombre en pantalla | Barra de navegación |
|---|---|---|
| **Paciente** | Paciente | Doctores · Mis Citas · Perfil |
| **Médico** | Médico | Mi Agenda · Perfil |
| **Administrador** | Administrador | Médicos · Perfil |

### ¿Cómo se decide el rol?

Se consulta el documento del usuario en la colección `users` y se aplica este orden de
precedencia: **Administrador → Médico → Paciente**. Si no hay documento o el campo `role`
no existe, el usuario entra como **Paciente** por defecto.

### Cuentas de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin.demo01@example.com` | `123456` |
| Médico | `medico.demo01@example.com` | `MedicoDemo#2026!` |
| Paciente | `paciente.demo01@example.com` | `PacienteDemo#2026!` |

> Existe además la cuenta `medico.demo02@example.com` (contraseña `111111`), que es la que
> se usó para verificar contra la base de datos real el flujo completo del médico
> (`uid` → `role: doctor` → `doctorId: doc_medico_demo02_example_com`).

---

## 3. Funciones del Paciente

El paciente es el usuario principal: pide citas.

### 3.1 Registro y acceso

- **Crear cuenta** con nombre completo, correo, contraseña y **edad**.
- **Iniciar sesión** con correo y contraseña. La contraseña se valida **en el servidor**
  (Firebase Authentication), no en el teléfono.
- La sesión **se mantiene abierta** entre usos: no hay que volver a escribir la contraseña
  cada vez que se abre la app.
- **Cerrar sesión** desde la pestaña Perfil.

### 3.2 Explorar el catálogo médico

- Ver las **8 especialidades** disponibles, cada una con su descripción:

  | Especialidad | Descripción |
  |---|---|
  | Cardiología | Diagnóstico y tratamiento de enfermedades del corazón |
  | Pediatría | Atención médica integral para niños y adolescentes |
  | Dermatología | — |
  | Traumatología | — |
  | Neurología | Trastornos del sistema nervioso central y periférico |
  | Medicina General | Atención primaria y consulta general |
  | Ginecología | Salud reproductiva y femenina |
  | Oftalmología | Cuidado de la visión y enfermedades oculares |

- Ver el **listado de médicos** con estos datos de cada uno:
  - Nombre con tratamiento (**Dr.** o **Dra.** según corresponda)
  - Especialidad
  - **Edad**
  - **Años de experiencia**
  - **Calificación** (nota de 1 a 5)
  - **Hospital** o clínica donde atiende
  - **Tarifa** de consulta
- **Buscar médicos por nombre** con el cuadro de búsqueda del listado.

### 3.3 Reservar una cita

1. Toca un médico para abrir su **ficha detallada**.
2. En la ficha ve su reseña, su trayectoria y las opiniones de otros pacientes.
3. Elige una **fecha** en el selector de días.
4. Elige uno de los **horarios disponibles**.
5. Confirma. La cita queda guardada y aparece en «Mis Citas».

**Horarios que maneja el sistema:** 08:00, 09:00, 10:00, 11:00, 12:00, 15:00, 16:00,
17:00 y 18:00. **Los domingos no hay atención.** Algunos horarios se muestran ocupados
según el día y el médico, para que el catálogo se vea realista.

### 3.4 Gestionar sus citas

- Ver **todas sus citas** en la pestaña «Mis Citas», ordenadas de la más reciente a la más
  antigua.
- Cada cita muestra: médico, especialidad, fecha, hora y **estado**.
- **Cancelar** una cita que todavía no ha ocurrido.
- Una cita pasada **no se puede cancelar** (la app lo impide: ya ocurrió).

**Estados posibles de una cita:**

| Estado | Significado | ¿Se puede cancelar? |
|---|---|---|
| `Pending` | Pendiente de confirmar | Sí |
| `Confirmed` | Confirmada | Sí |
| `Attended` | Atendida (el médico la cerró) | No |
| `Cancelled` | Cancelada por el paciente | No |
| `NoShow` | El paciente no llegó | No |

### 3.5 Perfil y expediente

- Ver y editar sus **datos personales**: nombre, teléfono, edad.
- Ver su **expediente clínico**:
  - Tipo de sangre
  - Alergias
  - Antecedentes / condiciones
  - Estatura y peso
  - **IMC calculado automáticamente** (con un decimal)

### 3.6 Lo que un paciente NO puede hacer

- **No puede convertirse en médico** por su cuenta.
- **No puede leer la agenda** de ningún médico.
- **No puede crear ni modificar fichas de médicos.**

---

## 4. Funciones del Médico

La vista del médico (`Mi Agenda`) está pensada para usarla **durante la consulta**.

### 4.1 Acceso y vinculación de su ficha

El flujo es distinto al del paciente porque el administrador **primero crea la ficha del
médico** y **después** el médico se registra.

1. El administrador da de alta al médico con su **correo electrónico**.
2. El médico se **registra** en la app con **ese mismo correo**.
3. Al entrar, la app **vincula automáticamente** su cuenta con su ficha de médico.
4. A partir de ahí la cuenta tiene rol **Médico** y queda asociada a su agenda.

> Si el médico se registró antes de que existiera su ficha, basta **cerrar sesión y volver
> a entrar** para que la vinculación se aplique.

### 4.2 Ver su agenda

- Ver **solo sus propias citas**, filtradas por su identificador de médico. No ve las de
  otros médicos.
- Las citas aparecen en **dos secciones separadas**:
  - **Pendientes de atender** (citas de hoy y de días anteriores sin cerrar)
  - **Ya atendidas**
- Cada cita muestra: paciente, fecha, hora, estado y el **total de citas** del paciente
  con ese médico.
- La agenda **agrupa las citas por día** con una cabecera por fecha.
- Hay un **filtro por día** para concentrarse en la jornada de hoy.
- Se puede **recargar** la agenda deslizando hacia abajo.

### 4.3 Cerrar una cita

Desde la agenda, el médico puede marcar cada cita con uno de dos botones:

| Botón | Efecto | Estado final |
|---|---|---|
| **Atendida** | El paciente sí acudió a la consulta | `Attended` |
| **No acudió** | El paciente no llegó | `NoShow` |

**Reglas que la app aplica:**

- **Solo se puede cerrar una cita del día de hoy o de una fecha anterior.** No se puede
  marcar como atendida una cita futura (la app oculta los botones en ese caso).
- Al cerrar una cita, **solo se modifica el estado**. El resto del documento en la base de
  datos queda intacto.
- Las citas ya cerradas (`Attended` / `Cancelled` / `NoShow`) **no se vuelven a tocar**.

### 4.4 Perfil del médico

- Editar su propia ficha: teléfono, consultorio, reseña y tarifa.
- El nombre **no se puede cambiar** desde el perfil (lo define el administrador).
- Su ficha guarda además: especialidad, años de experiencia, hospital, calificación y edad.

---

## 5. Funciones del Administrador

El administrador es un rol de gestión: **da de alta a los médicos**.

### 5.1 Ver el listado de médicos

- Ver **todos los médicos** registrados con nombre, especialidad, correo, teléfono,
  hospital y tarifa.
- Distinguir a simple vista las fichas que **están completas** de las que están
  **invitadas** (creadas pero cuyo médico todavía no se ha registrado).

### 5.2 Dar de alta a un médico

Al crear una ficha se piden estos datos:

| Campo | ¿Obligatorio? |
|---|---|
| Nombre completo | Sí |
| Correo electrónico | Sí |
| Especialidad | Sí |
| Teléfono | Opcional |
| Hospital / clínica | Opcional |
| Años de experiencia | Opcional |
| Tarifa | Opcional |
| Reseña / biografía | Opcional |

**El correo es el dato clave:** es lo que después permite que el médico se vincule con su
ficha cuando se registre. Si el correo no coincide, el médico no verá su agenda.

### 5.3 Lo que el administrador NO puede hacer

- **No ve la agenda de los médicos.** Su pantalla es solo de gestión de fichas.
- **No puede pedir citas** como si fuera paciente.

---

## 6. Funciones comunes (transversales)

Estas funciones aplican a los tres roles.

| Función | Descripción |
|---|---|
| **Registro con tipo de cuenta** | Al registrarse se elige **Paciente** o **Médico**. El médico nunca se autoproclama: su ficha tiene que existir antes. |
| **Validación en el servidor** | La contraseña y la existencia de la cuenta se validan contra Firebase Authentication. |
| **Sesión persistente** | Una vez iniciada la sesión, la app recuerda al usuario. |
| **Detección automática del rol** | Según el documento del usuario en `users`, la app arranca en la pantalla correcta. |
| **Perfil editable** | Cada rol edita los campos que le corresponden; los protegidos no se tocan. |
| **Regla del vacío** | Un campo vacío **nunca sobrescribe** un dato que ya existía. Evita que se pierdan datos al iniciar sesión (fue un error real corregido en la v6.4). |
| **Modo sin conexión** | Ver la [sección 10](#10-funcionamiento-sin-internet). |
| **Mensajes en español** | Todos los textos y errores están en español. |
| **Indicador de carga** | Cada pantalla muestra un estado de carga mientras espera datos. |
| **Recarga manual** | Las listas se pueden actualizar deslizando hacia abajo. |

---

## 7. Pantallas de la aplicación

La aplicación tiene **8 pantallas** (2 actividades y 6 fragmentos).

| # | Pantalla | Tipo | Rol | Qué hace |
|---|---|---|---|---|
| 1 | **Login / Registro** | Activity | Todos | Entrar o crear cuenta con validación |
| 2 | **Principal** | Activity | Todos | Contenedor con barra de navegación según el rol |
| 3 | **Doctores** | Fragment | Paciente | Listado + búsqueda de médicos |
| 4 | **Detalle del doctor** | Activity | Paciente | Ficha, reseñas y reserva de horario |
| 5 | **Mis Citas** | Fragment | Paciente | Listado y cancelación de citas |
| 6 | **Mi Agenda** | Fragment | Médico | Citas pendientes y atendidas, cierre de cita |
| 7 | **Médicos (admin)** | Fragment | Admin | Listado y alta de médicos |
| 8 | **Perfil** | Fragment | Todos | Datos personales, expediente o ficha médica |

### Archivos de código de cada pantalla

```
view/
├── auth/LoginActivity.java
├── main/MainActivity.java
├── main/DoctorsFragment.java
├── main/ProfileFragment.java
├── appointment/DoctorDetailActivity.java
├── appointment/CitasFragment.java
├── doctor/AgendaDoctorFragment.java
└── admin/AdminDoctoresFragment.java
```

---

## 8. Base de datos (Firestore)

### 8.1 Colecciones

| Colección | Contenido |
|---|---|
| **`users`** | Una fila por cuenta. Guarda el **rol** y el vínculo con la ficha de médico. |
| **`doctors`** | Fichas de los médicos (nombre, especialidad, tarifa, hospital, reseña…) |
| **`patients`** | Expedientes de los pacientes (tipo de sangre, alergias, peso, estatura…) |
| **`appointments`** | Las citas: paciente, médico, fecha, hora y estado |
| **`specialties`** | Catálogo de las 8 especialidades |

### 8.2 Campos de una cita

Cada cita guarda 11 campos: identificador del paciente, identificador del médico, nombre
del médico, nombre del paciente, especialidad, fecha (`yyyy-MM-dd`), hora (`HH:mm`),
estado, motivo de consulta, fecha de creación y fecha de última actualización.

> Las fechas se guardan como **texto** en formato `yyyy-MM-dd`, lo que permite ordenarlas
> alfabéticamente y obtener el mismo orden que el cronológico. Así funciona en Android 7,
> donde las librerías de fecha modernas todavía no están disponibles.

---

## 9. Arquitectura del software

Se usó **MVVM + Clean Architecture**, con cinco capas y una regla estricta: **cada capa solo
conoce a la de abajo**, y la de abajo nunca conoce a la de arriba.

```
   Vista (Activity / Fragment)
        │  observa LiveData
        ▼
   ViewModel (LiveData = estado de la pantalla)
        │  usa casos de uso
        ▼
   Casos de uso (Java puro, sin Android)
        │  dependen de interfaces, no de clases
        ▼
   Interfaces de repositorio (contratos del dominio)
        │
        ▼
   RepositoryProvider (raíz de composición)
        │
   ┌────┴─────┐
   ▼          ▼
Firestore    Room (SQLite)
(REST)       (offline)
```

### Qué gana el proyecto con esto

- **La pantalla no sabe de dónde vienen los datos.** No importa si es Firebase, un mock o
  la base local: la pantalla funciona igual.
- **Cambiar de backend es tocar un solo archivo** (`RepositoryProvider`). Los ViewModel, los
  casos de uso y las pantallas no se modifican.
- **El código de negocio se prueba sin Android.** Las reglas se validan con pruebas
  automatizadas rápidas.
- **Hay pruebas que congelan la arquitectura:** si alguien intenta importar la base local
  desde la interfaz, o crear un repositorio dentro de un ViewModel, el test falla.

---

## 10. Funcionamiento sin internet

La app está pensada **offline-first**:

| Qué pasa sin conexión | Comportamiento |
|---|---|
| Catálogo de médicos y especialidades | Se sirve desde un **respaldo local** incluido en la app |
| Citas ya guardadas | Se leen de **SQLite** (Room), siempre disponible |
| Citas nuevas | Se guardan en el teléfono y se sincronizan cuando vuelve la conexión |
| Inicio de sesión | Requiere conexión la primera vez; después la sesión se conserva |

> **Room es la fuente de verdad de la pantalla** y Firestore va detrás como capa de
> sincronización. Es el patrón que recomienda Google para aplicaciones que deben funcionar
> sin red.

---

## 11. Validaciones implementadas

Todas se validan **antes** de llamar al servidor, para dar respuesta inmediata.

| Validación | Regla | Mensaje que ve el usuario |
|---|---|---|
| Nombre completo | Mínimo **3 caracteres** | «Ingresa tu nombre completo» |
| Edad | Entre **1 y 120 años** | «Ingresa una edad válida (entre 1 y 120 años)» |
| Correo | Debe tener formato de correo válido | Se marca el campo en rojo |
| Contraseña | La app acepta desde **4 caracteres**, pero **Firebase exige 6** | «La contraseña debe tener al menos 4 caracteres» |
| Teléfono | Mínimo **7 dígitos** | «Escribe un teléfono de contacto válido» (`MIN_PHONE_DIGITS = 7`) |
| Tarifa (alta de médico) | Debe ser numérica | «La tarifa debe ser un número» |
| Cita | No se puede reservar en el pasado | Se bloquea la acción |
| Cierre de cita | Solo hoy o antes | El botón no aparece si es futura |

> Las constantes están centralizadas en `util/AuthValidator.java`:
> `MIN_PASSWORD_LENGTH = 4`, `MIN_AGE = 1`, `MAX_AGE = 120`, `MIN_NAME_LENGTH = 3`,
> `MIN_PHONE_DIGITS = 7`. Ojo con la contraseña: el validador local admite 4 caracteres
> por comodidad en las pruebas, pero **quien manda es Firebase**, que rechaza menos de 6.
> Por eso en las cuentas de prueba se usan contraseñas de 6 o más.

---

## 12. Mensajes al usuario

Todos los textos de la aplicación están **en español** y definidos en un único archivo de
recursos (`res/values/strings.xml`, 230 líneas). Los errores técnicos de Firebase se
traducen antes de mostrarse: el usuario **nunca ve un código HTTP ni un mensaje en inglés**.

### 12.1 Validación de formularios

| Situación | Mensaje que ve el usuario |
|---|---|
| El nombre está vacío o es muy corto | «Ingresa tu nombre completo» |
| La edad no es válida | «Ingresa una edad válida (entre 1 y 120 años)» |
| El teléfono no es válido | «Escribe un teléfono de contacto válido» |
| El nombre del médico falta (alta) | «Escribe el nombre del médico» |
| El correo del médico no es válido | «Escribe un correo válido» |
| La especialidad falta | «Escribe la especialidad» |
| La tarifa no es numérica | «La tarifa debe ser un número» |

### 12.2 Mensajes de éxito

| Situación | Mensaje |
|---|---|
| Registro correcto | «Cuenta creada correctamente» |
| Login correcto | «Bienvenido de nuevo» |
| Cita reservada | «¡Cita agendada correctamente!» |
| Cita cancelada | «Cita cancelada» |
| Ficha del médico guardada | «Ficha actualizada» |
| Médico dado de alta | «Médico registrado. Ya puede entrar con {correo}» |
| Cita marcada como atendida | «Cita marcada como atendida» |
| Paciente marcado como ausente | «Cita marcada como no atendida» |
| Médico vinculado a su ficha | «Cuenta de médico vinculada a la ficha {nombre}» |

### 12.3 Mensajes de error del médico (los más específicos)

La app del médico tiene mensajes propios para explicar exactamente qué falló. Es el área
donde más problemas reales aparecieron durante el desarrollo:

| Situación real | Mensaje que ve el médico |
|---|---|
| Firestore **rechazó** la consulta (HTTP 403) | «No se pudo leer tu agenda» · subtítulo «Firestore no autorizó la consulta» |
| La consulta **no llegó a enviarse** (red, URL) | «No se pudo consultar la agenda en Firestore» |
| No hay ficha de médico con su correo | «Tu cuenta no está vinculada a ninguna ficha de médico» |
| Intenta guardar una ficha que no es suya | «No se pudo guardar: esta cuenta no tiene permiso sobre esa ficha. Pide al administrador que la dé de alta con tu mismo correo.» |
| Falló el cambio de estado de una cita | «No se pudo cambiar el estado de la cita» |
| Se registró como médico sin estar invitado | «Tu cuenta se ha creado, pero no hay ninguna ficha de médico con este correo. Entrarás como paciente: pide al administrador que te dé de alta con este mismo correo y vuelve a iniciar sesión.» |

### 12.4 Mensajes de estado vacío (no son errores)

Un listado vacío se explica con un texto propio, para que el usuario no crea que la app
falló:

| Situación | Mensaje |
|---|---|
| Sin citas agendadas | «No tienes citas agendadas todavía» + «Explora los doctores y agenda una cita» |
| Sin médicos que coincidan con la búsqueda | «No se encontraron doctores» |
| Día sin citas (agenda del médico) | «No tienes citas este día» + «Cuando un paciente agende contigo, aparecerá aquí automáticamente» |
| Día con **todas** las citas canceladas | «Las N citas de este día están canceladas» + «Una cita cancelada no requiere atención, así que no se muestra en la agenda» |
| Todo atendido | «No queda nada pendiente hoy» |
| Sin médicos dados de alta | «Todavía no hay médicos registrados» |
| Error genérico de carga | «Ocurrió un error al cargar los datos» + botón «Reintentar» |

> El caso del día con citas canceladas se añadió porque antes el médico veía «No tienes
> citas este día» y creía que la app había perdido el registro, cuando en realidad la cita
> existía y estaba cancelada.

---

## 13. Seguridad

- **Autenticación real** contra Firebase Authentication (Identity Toolkit).
- **Tokens** con renovación automática: si el token caduca, la app lo renueva sin que el
  usuario tenga que volver a entrar.
- **Reglas de Firestore** en el servidor, no en la app. Se publicaron y se probaron:

  | Regla | Efecto |
  |---|---|
  | Un paciente solo ve sus propias citas | No puede leer las de otros |
  | Un médico solo ve las citas con su `doctorId` | No ve agendas ajenas |
  | Un paciente no puede cambiarse el rol a médico | El servidor lo rechaza con HTTP 403 |
  | Solo el administrador crea fichas de médicos | Alta controlada |
  | Cada usuario solo edita su propio perfil | Sin escrituras cruzadas |

- **La clave de API de Firebase va en el cliente**, pero eso es normal y no es un riesgo:
  esa clave **identifica** el proyecto, no autoriza el acceso. Quien autoriza es el servidor
  con las reglas.

---

## 14. Tecnologías utilizadas

| Componente | Versión |
|---|---|
| Lenguaje | **Java** (bytecode Java 17) |
| JDK de compilación | **21** (Temurin) |
| Gradle | **8.7** |
| Android Gradle Plugin | **8.5.2** |
| `compileSdk` / `targetSdk` | **34** (Android 14) |
| `minSdk` | **24** (Android 7.0) |
| Arquitectura | **MVVM** (ViewModel + LiveData) |
| Red | Retrofit 2.9 + OkHttp 4.12 |
| Base de datos local | **Room 2.6.1** (SQLite) |
| Base de datos en la nube | **Cloud Firestore** (por REST) |
| Autenticación | **Firebase Authentication** (por REST) |
| Interfaz | **Material Design 3**, RecyclerView, CardView |
| Pruebas | JUnit 4.13.2 + Robolectric 4.14.1 |
| Integración continua | **GitHub Actions** |

**Detalle importante:** Firebase se usa **solo por REST** (peticiones HTTP con Retrofit).
**No se incluye el SDK de Firebase para Android.** Esto mantiene la aplicación ligera y
demuestra el manejo directo de la API.

---

## 15. Calidad y pruebas

| Métrica | Valor |
|---|---|
| Pruebas automatizadas | **341** |
| Pruebas fallidas | **0** |
| Pruebas omitidas | 1 (requiere hardware real) |
| Archivos de prueba | 22 |
| Versión final | **6.7** |
| Estado | **Terminado** |

Las pruebas cubren: modelos y validaciones, mapeo a Firestore, reglas de negocio (cierre de
citas, cómputo de edad e IMC), ViewModels, navegación, mock de datos y las reglas de
seguridad.

El proyecto **compila automáticamente en cada cambio** con GitHub Actions, que genera el APK
y el AAB firmados.

---

## 16. Lo que la aplicación NO hace

Para evitar confusiones en la revisión, esto queda **fuera del alcance**:

| No implementado | Por qué |
|---|---|
| Pagos en línea | Fuera del objetivo del proyecto |
| Videollamadas | Fuera del objetivo del proyecto |
| Notificaciones push | No se incluyó el SDK de Firebase (solo REST) |
| Chat entre médico y paciente | Fuera del objetivo del proyecto |
| Historial clínico editable por el médico | El expediente lo mantiene el paciente |
| Recetas electrónicas | Fuera del objetivo del proyecto |
| Versión iOS / `.ipa` | Es una aplicación **Android nativa** (ver [RELACION_IPA.md](RELACION_IPA.md)) |
| Publicación en Google Play | Se entrega el APK y el AAB, no se publica en la tienda |

---

## Ver también

- 🧪 [../PROBAR_APP.md](../PROBAR_APP.md) — cómo probar cada función paso a paso
- 🔥 [../CONECTAR_FIREBASE.md](../CONECTAR_FIREBASE.md) — conectar tu propio Firebase
- 👥 [INTEGRANTES.md](INTEGRANTES.md) — el equipo
- 📖 [FUENTES.md](FUENTES.md) — bibliografía
- 📱 [RELACION_IPA.md](RELACION_IPA.md) — relación con el IPA
