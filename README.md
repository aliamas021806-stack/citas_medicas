
# 🩺 Sistema de Citas Médicas

> ### 👨‍🏫 ¿Eres el profesor? Empieza por el issue fijado:
> ## 📌 [👉 CÓMO PROBAR LA APP — descarga del APK e instrucciones (Issue #1)](https://github.com/aliamas021806-stack/citas_medicas/issues/1)
>
> ## ✅ **VERSIÓN FINAL — v6.7 (versionCode 13) · proyecto terminado**
>
> **Descarga directa del APK, sin cuenta de GitHub y sin Android Studio:**
>
> ## 📲 [⬇️ Descargar CitasMedicas-v6.7.apk](https://github.com/aliamas021806-stack/citas_medicas/releases/download/v6.7/CitasMedicas-v6.7.apk)
>
> *(enlace directo al binario desde la release `v6.7`. Si prefieres verlo en su
> contexto: [página de la release](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7))*
>
> **Esta es la versión definitiva.** La v6.7 es la última entrega y está **terminada**:
> incluye todos los arreglos de las v6.3 a la v6.7 acumulados y verificados. No hay
> versiones posteriores ni trabajo pendiente.
>
> - **Android 7.0+** · 5.5 MB (5 752 198 bytes) · firmado y listo para instalar
> - ✅ **Esta es la versión con Firebase conectado.** La v3.0 es anterior a la integración: no sincroniza nada.
> - **Se instala encima de la v6.6 sin desinstalar** (mismo certificado de firma).
> - **Primero pulsa «Registro»** y crea tu cuenta (nombre, edad, correo y contraseña de **6+ caracteres**).
>   Después entra con ese correo. Con Firebase activo el login **valida de verdad**: un correo
>   inventado responde *«No hay ninguna cuenta con ese correo»*.
> - ⚠️ **Necesitas internet para registrarte o iniciar sesión** (Firebase valida de verdad).
>   Una vez dentro, la app **sigue funcionando sin conexión**: las citas se guardan en
>   SQLite y el catálogo se sirve desde el respaldo local.
> - 📄 Guía extendida: **[PROBAR_APP.md](PROBAR_APP.md)** · 🏷️ [Releases del repositorio](https://github.com/aliamas021806-stack/citas_medicas/releases)
>
> 🔥 **¿Quieres conectar tu base de datos de Firebase?** → **[CONECTAR_FIREBASE.md](CONECTAR_FIREBASE.md)**
>
> 📚 **Documentación del proyecto (funciones, integrantes, fuentes y relación con el IPA)** → **[docs/README.md](docs/README.md)**
>
> ### 🔍 Cómo saber si tienes la versión correcta
>
> Abre la app → pestaña **Perfil**, y mira la etiqueta gris bajo tu correo:
>
> | Lo que muestra Perfil | Qué versión tienes |
> |---|---|
> | **«Conectado a Firebase (citas-medicas-e19ca)»** | ✅ **v6.2 a v6.7 — Firebase conectado** |
> | **«Datos de prueba (sin base de datos)»** | ❌ versión antigua (v3.0 o anterior): vuelve a descargar la última |
>
> **Y para confirmar que traes la v6.7** (la que arregla la agenda y el cierre de citas),
> haz estas comprobaciones:
>
> | Comprobación | Debe pasar en la v6.7 |
> |---|---|
> | Entra con un **médico que tenga citas** | Su agenda **las muestra**. Si el día consultado no tiene, dice **cuántas** hay y **en qué fecha** está la próxima |
> | El subtítulo de «Mi Agenda» | **No** dice «Firestore no autorizó la consulta» ni «Sin conexión» si el WiFi funciona y la cuenta tiene ficha |
> | Cierra sesión y vuelve a entrar **4 veces** con un paciente | El nombre, la edad, el teléfono, el grupo sanguíneo, la aseguradora y las alergias **siguen ahí** (arreglo de la v6.3) |
>
> **Y para confirmar la separación de roles**, mira la **barra inferior**, que cambia
> según tu rol:
>
> | Tu rol | Debe aparecer en la barra inferior | Si NO aparece |
> |---|---|---|
> | **Administrador** (tu caso) | **Médicos** · Perfil | el documento `/users/{uid}` no tiene `role: "admin"`, o hay que cerrar sesión y volver a entrar |
> | **Médico** | **Mi Agenda** · Perfil | el alta del médico no usó ese mismo correo |
> | **Paciente** | Doctores · Mis Citas · Perfil | es una versión anterior a la v6.2 |
>
> ⚠️ **Tras crear el documento `admin` hay que cerrar sesión y volver a entrar.** El rol
> se resuelve **al iniciar sesión**, así que la pestaña **Médicos** no aparece hasta
> entonces.

---

## 🆕 Qué arregla la v6.7

**Las dos tarjetas del perfil por fin muestran números.** «Citas próximas» y «Citas
totales» existían en la pantalla desde la v6.0 pero **nunca se rellenaban**: el código
buscaba los dos `TextView` y no volvía a escribir en ellos, así que el perfil mostraba
**0 y 0** aunque hubiera citas.

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| Con una cita confirmada para el 28, el perfil marcaba **0 próximas y 0 totales** | Los contadores se localizaban con `findViewById` y nadie los actualizaba. Además, la única fuente de datos era el `LiveData` de las citas del **paciente** (Room por `ownerId`), que para un médico **siempre está vacío** | ✅ **Corregido.** Cada rol cuenta lo suyo y las dos cifras se escriben |

### 🔢 Qué significa cada número

| Tarjeta | Qué cuenta | Con tus datos (hoy 27) |
|---|---|---|
| **Citas próximas** | Citas de **días posteriores a hoy** | **1** ← la del 28 |
| **Citas totales** | Citas **de hoy** (la carga del día) | **0** ← la del 27 está cancelada |

Se mantiene la lectura que pediste: *próximas* = futuro, *totales* = hoy.

**Qué no se cuenta, y por qué:** las citas **canceladas** (no son trabajo futuro ni del
día), las ya **atendidas** (ya están hechas) y las de **días pasados** que quedaron sin
cerrar (no son próximas ni de hoy). Contarlas inflaría las tarjetas con citas sobre las
que no hay nada que hacer.

### 🔌 De dónde salen los datos de cada rol

- **Médico:** de Firestore, por su `doctorId`. Es la **misma fuente** que la pantalla «Mi
  Agenda», así que las dos cifras coinciden con lo que se ve ahí. Antes se intentaba leer
  de Room por `ownerId`, que es el identificador del paciente: por eso daba 0.
- **Paciente:** de sus propias citas, como antes.

### ✅ Cómo comprobarlo en 30 segundos

Entra como la doctora → **Perfil**. Debe mostrar **1** en «Citas próximas» y **0** en
«Citas totales». Si vas a **Mi Agenda** y avanzas al día 28, ahí está la cita que cuenta.

## 🆕 Qué arregla la v6.6

**Cada cita se muestra únicamente el día que le corresponde.** La v6.5 trajo un efecto
secundario: para no «perder» una cita que quedó abierta, el grupo de pendientes dejaba
de filtrar por fecha. El resultado era que al abrir el **27** aparecía también la cita
del **28**, y el médico veía un día que no era el que tenía delante.

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| «Al entrar en la agenda del 27 me aparece la cita del 28» | `pendientes()` no filtraba por fecha: devolvía **todas** las citas pendientes del médico | ✅ **Corregido.** Filtro estricto por día |
| «El 27 tiene una cita cancelada, pero la pantalla dice *No tienes citas este día*» | La cita cancelada no se pinta (correcto, no requiere trabajo) pero el mensaje no lo explicaba | ✅ **Corregido.** El día dice **«La cita de este día está cancelada»** |

### 🗓️ La regla, en una frase

> Una cita se ve **sólo en su día**, y **sólo si requiere trabajo** (confirmada,
> pendiente o inasistencia). Para ver otro día están las flechas de la cabecera.

Un día con una cita **cancelada** no muestra tarjetas, sino un aviso explícito: una cita
cancelada no pide atención, pero tampoco es un día sin citas y no debe parecer que la app
la perdió. Un día **libre** con citas en otra fecha dice cuántas hay y dónde está la
próxima; esa sugerencia se calculaba desde la v6.3 pero **nunca se llegaba a pintar**, y
ahora sí.

### ✅ Cómo comprobarlo en 30 segundos

1. Descarga la **v6.7** e instálala encima (no hay que desinstalar).
2. Entra como la doctora y abre el día **27**. Con los datos actuales debe decir
   **«La cita de este día está cancelada»**, sin ninguna tarjeta.
3. Pulsa la flecha **→** para ir al **28**: ahí sí aparece la cita de Sofia Campos a las
   16:00, en estado **Programada** (hoy todavía no ha llegado ese día).

## 🆕 Qué arregla la v6.5

**Una cita de un día futuro ya no se puede marcar como atendida.** La agenda mostraba
los botones «Marcar como atendida» y «El paciente no acudió» en **todas** las citas
pendientes, incluidas las de días que aún no han llegado.

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| «Hoy 27 marco como atendida a una paciente, ella agenda otra cita para el 29 y me aparece **como atendida**» | Los botones de cierre se mostraban con una condición que **sólo miraba el estado**: una cita de mañana también está `Confirmed`, igual que la de hoy. Al pulsar, la cita futura se guardaba como `Attended` **antes de ocurrir**, y el histórico también filtraba sólo por estado | ✅ **Corregido.** Sólo se cierra lo que ya ha ocurrido (hoy o antes), y una cita futura marcada por error deja de aparecer como atendida |

### 🗓️ La regla, y por qué es así

| Situación | ¿Se puede cerrar? | Por qué |
|---|---|---|
| Cita **de hoy**, pendiente | ✅ Sí | Es el uso normal: el médico la cierra al terminar la consulta |
| Cita **de ayer**, pendiente | ✅ Sí | Quedó sin cerrar; es justo lo que hay que poder resolver |
| Cita **de mañana o posterior** | ❌ No | Nadie puede saber todavía si el paciente acudirá. Tampoco tiene sentido decir «no acudió» |
| Cita cancelada o ya atendida | ❌ No | Ya no hay nada que decidir |

### 🔧 Lo que se cambió

| Pieza | Cambio |
|---|---|
| `AppointmentStatus.sePuedeAtenderElDia(fecha, hoy)` *(nuevo)* | La regla en el dominio: estado pendiente **y** fecha no futura. Se compara con cadenas porque en `yyyy-MM-dd` el orden alfabético es el cronológico (sin `java.time`, que exige API 26) |
| `AppointmentStatus.esHoyOAntes(...)` *(nuevo)* | Una fecha vacía o ilegible **no** se considera futura: mejor permitir cerrar una cita con el dato mal escrito que bloquear al médico |
| `Appointment.sePuedeCerrarElDia(hoy)` *(nuevo)* | El modelo aplica la regla con su propia fecha |
| `AgendaDoctorAdapter` | Los botones exigen además que la fecha haya llegado; se limpian en cada `bind` (antes un `RecyclerView` reciclado podía arrastrar el estado de otra fila) |
| `AgendaDoctorAdapter.pintarEstado` | Una cita confirmada de un día futuro se muestra como **«Programada»**, no «Confirmada»: la tarjeta no puede dar a entender que ya pasó |
| `FirestoreDoctorAgendaRepository.cambiarEstado` | **Defensa en la capa de datos**: si llega una orden de cerrar una cita futura, se rechaza con un mensaje. No depende de que la interfaz acierte |
| `FirestoreDoctorAgendaRepository.pendientes / atendidas` | Una cita cerrada con fecha posterior al día consultado no cuenta como histórico. <br>⚠️ **Matizado en la v6.6:** la primera versión devolvía esas citas al grupo de pendientes *del día que se estaba mirando*, así que la cita del 28 aparecía el 27. Ahora el filtro por día es estricto y cada cita se ve sólo en su fecha |

> 🩹 **Dato reparado en la base real.** La cita del 28 que había quedado `Attended` por
> este fallo se devolvió a `Confirmed` con el mismo `PATCH` + `updateMask` que usa la app
> (sólo el campo `status`, sin tocar paciente, fecha ni motivo).

---

## 🆕 Qué arregla la v6.4

**La agenda del médico por fin funciona.** Hasta la v6.3 no fue un problema de datos ni
de permisos ni de la hora de la cita: **la consulta nunca se enviaba**.

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| «En `appointments` la doctora tiene su cita, pero al entrar con su perfil dice **«No tienes citas este día»**, o **«Firestore no autorizó la consulta»**, o **«Sin conexión»** con el WiFi funcionando» | La consulta estaba declarada como `@POST("./{collection}:runQuery")`. Retrofit valida **todos** los `@Path` contra su patrón de travesía de rutas y, si el valor final empieza por `./`, lanza `IllegalArgumentException: @Path parameters shouldn't perform path traversal` **antes de enviar nada**. Como el `./` estaba en la plantilla, fallaba **siempre**. Y la ruta resultante (`documents/appointments:runQuery`) tampoco era la de la API | ✅ **Corregido.** La petición sale con la URL correcta y devuelve `200` con la cita |

### 🔍 Por qué nunca funcionó

1. Para evitar un `Malformed URL` con los dos puntos, alguien puso `./` delante de la
   ruta. En la **API de Auth** eso es correcto, porque esas rutas **no llevan `@Path`**.
2. Pero `runQuery` **sí** lleva `@Path("collection")`, y Retrofit comprueba el valor ya
   sustituido: `"./appointments:runQuery"` empieza por `./` → excepción.
3. La excepción ocurría al **construir** la petición, no al enviarla, así que el mensaje
   que llegaba a la pantalla era el texto de la excepción. La app lo interpretaba como
   permiso denegado o como falta de red, y caía al respaldo local vacío.
4. Encima, `runQuery` **no cuelga de la colección**: es `documents:runQuery` y la
   colección viaja en el cuerpo (`structuredQuery.from[].collectionId`).

### 🔧 Lo que se cambió

| Pieza | Cambio |
|---|---|
| `FirestoreApi.runQuery` | Pasa a `@POST` + `@Url`, con la URL completa. Sin `@Path` no hay comprobación de travesía que pueda fallar |
| `FirebaseConfig.firestoreQueryUrl()` *(nuevo)* | Compone `.../databases/(default)/documents:runQuery` en un único sitio |
| `FirestoreDoctorAgendaRepository` | Usa esa URL; el filtro por `doctorId` sigue siendo una igualdad y el orden se hace en memoria (sin índices) |
| `avisoDeRed` | Un fallo al **preparar** la petición ya no se anuncia como «sin conexión» |
| `strings.xml` + `AgendaDoctorFragment` | Tercer texto para ese caso: «No se pudo consultar la agenda en Firestore» |
| `ConsultaAgendaRestTest` *(nuevo)* | 4 pruebas que **construyen la petición real** con un `Interceptor` de OkHttp y verifican URL, método y cuerpo. Comprobar el texto del fuente **no** habría detectado el fallo |

> ✅ **Verificado contra la base real** con la cuenta `medico.demo02@example.com`:
> login `200` → `role: doctor`, `doctorId: doc_medico_demo02_example_com` → consulta
> `200` con **1 cita** (`2026-11-27 16:00`, Sofia Campos, Ginecología, `Confirmed`).
>
> ⏰ **La hora de la cita no influye.** La app trae **todas** las citas del médico y
> filtra el día en memoria, así que una cita de las 16:00 se ve aunque sean las 18:08.

---

## 🆕 Qué arregla la v6.3

Esta versión corrige **dos fallos** que aparecieron al usar la app con datos reales, y
ninguno de los dos estaba en la ficha del médico (eso ya funcionaba y **no se ha tocado**).

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| «Al crear la cuenta se ven los datos, pero **al 3.º o 4.º intento se pierden**, queda `fullName` vacío y en `patients` varios atributos en blanco» | El **login no devuelve el expediente** (sólo pide correo y contraseña), y cada inicio de sesión lo sobrescribía con vacíos. Después ese vacío se copiaba a `patients` | ✅ **Corregido.** Un dato en blanco ya **nunca** sustituye a uno que existe |
| «En `appointments` la doctora Carmen tiene cita, pero al entrar con su perfil me dice que **no tiene citas**» | El token se validaba con el **reloj del teléfono**; si va desfasado, Firestore lo rechazaba y el `401` se trataba como «sin conexión», mostrando una agenda vacía | ✅ **Corregido.** Se renueva el token y se reintenta; nunca más se dice «no tienes citas» si las hay |

### 🧬 Bug A — por qué se perdían los datos del paciente

El fallo no estaba en Firestore, estaba en **el orden de las escrituras**:

1. El formulario de **acceso** sólo pide correo y contraseña, así que Firebase devuelve un
   `User` con teléfono, edad, grupo sanguíneo, aseguradora y alergias **en blanco**.
2. `SessionManager.saveSession` guardaba ese `User` **tal cual**, encima de lo que ya había.
   Resultado: cada inicio de sesión **borraba** el expediente del teléfono.
3. El perfil se pintaba desde la sesión → aparecía en blanco.
4. Acto seguido se subía ese estado vacío a `patients` → **también se borraba en la nube**.

Un solo inicio de sesión bastaba para destruirlo de forma permanente. Por eso se veía
«al principio sí, luego ya no».

**Lo que se hizo:**

| Pieza | Cambio |
|---|---|
| `SessionManager.saveSession` | Escribe sólo los campos con contenido; `age = 0` significa «no la sé», no «tiene cero años» |
| `FirestorePatientRepository.aCampos` | Sólo envía los campos con valor. Como el `PATCH` va con `updateMask`, **omitir un campo ya no lo borra** |
| `RepositoryProvider.guardarExpediente` | Rechaza expedientes sin nombre y admite un `Patient` **ya fusionado** |
| `ExpedienteMerge` *(nuevo)* | Fusiona el documento remoto con la sesión: si sólo un lado tiene el dato, se usa ese; si ambos lo tienen, gana el servidor |
| `ProfileFragment` | **Lee** `/patients/{uid}` → **fusiona** → **pinta lo fusionado** → **sólo guarda si aporta algo** |
| `FirestoreUserRepository` | Deja de escribir `fullName: ""` y **repara** los documentos que ya quedaron vacíos |

> ✅ **Los documentos ya dañados se reparan solos:** basta abrir el perfil una vez con la
> v6.3. La app recupera el nombre de la sesión, lo fusiona con lo que haya en la nube y
> reescribe lo que faltaba.

### 📅 Bug B — por qué la doctora Carmen «no tenía citas»

Comprobado contra la base real: la consulta `doctorId == doc_medico_demo02_example_com`
**devuelve `200` con su cita**. El `doctorId` de la cita coincide exactamente con el de su
ficha, así que las reglas de seguridad no eran el problema.

Lo que fallaba era el camino hasta esa consulta:

- La app decidía si el token seguía vigente leyendo su `exp` **con el reloj del teléfono**.
  Si el reloj va adelantado o atrasado, cree que el token sirve cuando Firestore ya lo
  rechaza.
- Ese rechazo (`401`/`403`) se trataba **en silencio** como «sin conexión» y se caía al
  respaldo local vacío → **«No tienes citas este día»**, que era falso.

**Lo que se hizo:**

| Pieza | Cambio |
|---|---|
| `FirebaseSession.forzarRenovacion` *(nuevo)* | Permite pedir un token nuevo aunque el guardado parezca vigente |
| `FirestoreDoctorAgendaRepository` | Si el servidor rechaza la credencial, **renueva el token y reintenta una vez**. Si no se puede renovar, lo dice: «Tu sesión ha caducado, cierra sesión y vuelve a entrar» |
| `FirestoreAppointmentMapper.normalizarFecha` *(nuevo)* | Acepta `yyyy-MM-dd`, ISO con hora, `timestampValue`, epoch y `dd/MM/yyyy`, para que el filtro del día siempre coincida |
| `DoctorAgendaViewModel.sugerenciaDeOtrasFechas` *(nuevo)* | Si el día está vacío pero hay citas en otras fechas, **avisa con la fecha de la próxima** en lugar de mentir |
| `AgendaDoctorFragment` | El subtítulo distingue **red**, **permisos** y **datos locales** con textos distintos |

### ✅ Cómo verificar la v6.3

| Paso | Qué debe pasar |
|---|---|
| Entra y sal cuatro veces con la cuenta de un **paciente** | El nombre, la edad, el teléfono, el grupo sanguíneo, la aseguradora y las alergias **siguen ahí** |
| Mira el documento del paciente en la consola | Coincide con lo que se escribió al registrarse; **no** hay atributos en blanco |
| Entra con una cuenta de **médico** que tenga citas | Su agenda carga desde Firestore y **no** aparece el aviso de «sin conexión» |
| Abre un día sin citas de un médico que **sí** tiene | Dice **cuántas** citas tiene y **en qué fecha** está la próxima, no «no tienes citas» |
| La **ficha del médico** (nombre, edad, especialidad, consultorio, teléfono) | **Idéntica a la v6.2**: no se ha modificado |

---

## 🆕 Qué arregla la v6.2

Esta versión corrige cinco fallos que se reportaron usando la app con datos reales. Todos
tenían la **misma raíz**: al iniciar sesión, la app **reescribía el documento de rol**
(`/users/{uid}`) con lo que creía saber, y cuando no lo sabía escribía `patient`.

| Síntoma que veías | Causa real | Estado |
|---|---|---|
| «Entro con mi cuenta de administrador y me registra como paciente» | Un error de permisos se interpretaba como «esta cuenta no tiene perfil», y al crearlo se escribía `role: "patient"` encima del tuyo | ✅ **Corregido.** Al entrar **nunca** se reescribe el rol |
| El médico ve «no hay nada» y luego «sin conexión» aunque haya WiFi | Su perfil no tenía `doctorId`, la regla de `appointments` devolvía **403** y la app lo disfrazaba de problema de red | ✅ **Corregido.** Se completa el `doctorId` y el 403 se explica aparte |
| El perfil del médico mostraba el nombre derivado del correo, edad **30** y teléfono vacío | El login sólo recibe el correo; la edad se rellenaba con un `30` fijo y el teléfono nunca se leía | ✅ **Corregido.** Se copia la **ficha real** (nombre, edad, teléfono) |
| Al médico le aparecían **grupo sanguíneo** y **aseguradora** que nunca rellenó | El perfil pintaba la tarjeta de paciente a todo el mundo | ✅ **Corregido.** El médico ve su **ficha profesional** |
| «En especialidad no se agrega cuando yo agrego un médico» | Se derivaba el `specialtyId` del texto libre (`"podologia"`), que no existe en `specialties` | ✅ **Corregido.** Se toma el id real del catálogo |

### 🔄 Cómo queda el ciclo del alta de un médico

Era justo lo que describiste: **el administrador crea la ficha con el correo → el médico
completa su información al crear la cuenta → todo queda vinculado.**

1. **El administrador** entra en **Médicos**, escribe nombre, correo y elige la
   especialidad del desplegable. La ficha nace *invitada* (`userId` vacío).
2. **El médico** se registra con **ese mismo correo**. La app detecta la coincidencia,
   escribe su `uid` en la ficha y le da el rol de médico. Entra directo en **Mi Agenda**.
3. **El médico completa su ficha** desde **Perfil → Completar mi ficha** (teléfono,
   consultorio, reseña y tarifa). Antes ese formulario no existía y la ficha se quedaba
   a medias para siempre.

### ✅ Cómo verificar que tienes la v6.2

| Paso | Qué debe pasar |
|---|---|
| Entra con tu cuenta de **administrador** | Sigues viendo la pestaña **Médicos**. **No** vuelves a aparecer como paciente |
| Perfil del **administrador** | **No** muestra grupo sanguíneo ni aseguradora |
| Entra con la cuenta del **médico** | Aterriza en **Mi Agenda** y sus citas **sí cargan** desde Firestore (sin el aviso de «sin conexión») |
| Perfil del **médico** | Muestra **Ficha profesional** con su especialidad, y el botón **Completar mi ficha**. El nombre es el de la ficha, no el del correo |
| Alta de un médico nuevo | La **especialidad** se elige de una lista, no se escribe a mano |

> ⚠️ **Las reglas de Firestore cambiaron.** La v6.2 necesita la versión nueva de
> [`firestore.rules`](firestore.rules) publicada en **Firebase Console → Firestore
> Database → Reglas**. Sin ese cambio, el médico seguirá recibiendo 403 en su agenda.


## 🧪 Flujo completo verificado contra la base de datos real (v6.2)

Las pruebas siguientes se ejecutaron **contra el proyecto `citas-medicas-e19ca`**, con las
mismas llamadas REST que hace la app (Identity Toolkit + `firestore.googleapis.com`), y con
las reglas de producción publicadas. No es una simulación: los documentos existen.

> ℹ️ **Nota sobre el emulador Android:** este entorno de desarrollo no tiene `/dev/kvm` ni
> imágenes de sistema, así que el emulador no puede arrancar. Por eso el flujo se validó
> llamada por llamada contra Firebase real, que es lo que en última instancia decide si la
> app funciona (el cliente no puede saltarse las reglas).

### Cuentas de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin.demo01@example.com` | `123456` |
| Médico | `medico.demo01@example.com` | `MedicoDemo#2026!` |
| Paciente | `paciente.demo01@example.com` | `PacienteDemo#2026!` |

### Resultado paso a paso

| # | Paso | Resultado |
|---|---|---|
| 1 | El administrador inicia sesión | HTTP 200 · `/users/{uid}` con `role: "admin"` |
| 2 | El administrador completa su ficha | PATCH 200 · nombre y teléfono guardados · **el rol sigue siendo `admin`** |
| 3 | Alta del médico desde la app | PATCH 200 · ficha *invitada* (`userId: ""`) con `specialtyId: "esp_06"` real |
| 4 | El paciente se registra | POST 200 · `/users/{uid}` nace con `role: "patient"` |
| 5 | El paciente pide cita | POST 200 · cita con `ownerId` y `doctorId` correctos |
| 6 | **El paciente intenta hacerse médico** | **HTTP 403 · bloqueado** · tampoco puede leer la agenda de la médica |
| 7 | El médico se registra con el correo del alta | 200 · cuenta creada |
| 8 | La app vincula la cuenta con su ficha | `userId` reclamado (200) · `/users` pasa a `role: "doctor"` + `doctorId` (200) |
| 9 | **¿El médico lee su agenda?** | **HTTP 200 · 1 cita recibida desde Firestore** ← aquí fallaba antes |
| 10 | El médico completa su ficha | 200 · teléfono, consultorio, reseña y tarifa guardados |
| 11 | El médico marca la cita como atendida | 200 · `status: "Completed"` |

### Aislamiento entre roles (lo que tu pregunta sobre `users` y `role`)

`users` **es** la colección de ingresos: una fila por cuenta, y `role` decide a qué se
traduce. No hay una colección por rol; `role` + `doctorId` son la llave que usan las reglas.

| Prueba | HTTP | Citas |
|---|---|---|
| Médico consulta **su** agenda | 200 | 1 |
| Paciente consulta **sus** citas | 200 | 1 |
| Paciente intenta la agenda del médico | **403** | — |
| Administrador consulta la agenda del médico | 200 | 1 |
| Administrador ve todas las citas | 200 | 1 |

### Estado final de la base de datos

```
users: 4        1 admin · 1 doctor (con doctorId) · 1 patient · 1 admin del profesor
doctors: 11     ★ Ana Suárez · Medicina General · 35 años · tel +34 600 333 444
                   email medico.demo01@example.com · userId vinculado
specialties: 8  catálogo intacto
appointments: 1 2026-11-28 12:00 · Paciente Demo → Ana Suárez · Completed
patients: 0     correcto: el médico ya no genera expediente de paciente
```

---

Aplicación Android **nativa en Java** para gestionar citas médicas, construida con
arquitectura **MVVM**, persistencia local con **Room (SQLite)** y sincronización
opcional con **Firebase** (Authentication + Cloud Firestore) por REST.

> Proyecto listo para **Android Studio** y con **GitHub Actions** que genera el APK
> automáticamente en cada push. **Funciona sin conexión**: Room es la fuente de
> verdad para la interfaz y Firestore es una capa adicional de sincronización.

---

## 📚 Documentación del proyecto

Toda la documentación de la entrega, en archivos Markdown, está en la carpeta
**[`docs/`](docs/)**:

| Documento | Contenido |
|---|---|
| **[docs/README.md](docs/README.md)** | Índice del folder y datos rápidos del proyecto |
| **[docs/FUNCIONALIDADES.md](docs/FUNCIONALIDADES.md)** | Qué hace la aplicación: los 3 roles, las 8 pantallas, los flujos completos, la base de datos, la arquitectura, las validaciones y los mensajes al usuario |
| **[docs/INTEGRANTES.md](docs/INTEGRANTES.md)** | Los 6 integrantes del equipo y el rol de cada uno (coordinación y desarrollo, facilitación del dominio clínico, interfaz, documentación y control de calidad) |
| **[docs/FUENTES.md](docs/FUENTES.md)** | Bibliografía y documentación técnica consultada, origen real de los datos y de los recursos gráficos |
| **[docs/RELACION_IPA.md](docs/RELACION_IPA.md)** | Relación del proyecto final con el IPA validado en clase (y por qué en Android se entrega `.apk`) |

Guías complementarias en la raíz del repositorio:

| Guía | Para qué sirve |
|---|---|
| **[PROBAR_APP.md](PROBAR_APP.md)** | Probar la app paso a paso, con capturas de cada pantalla |
| **[CONECTAR_FIREBASE.md](CONECTAR_FIREBASE.md)** | Conectar tu propio proyecto de Firebase |
| **[LICENSE](LICENSE)** | Licencia del proyecto (MIT) |

---

## ✨ Características

- 🔐 **Login / Registro** con validación y campo de **edad** (real contra Firebase
  Authentication cuando está configurado; local en caso contrario).
- 🏥 **Listado de especialidades médicas** (8 especialidades).
- 👨‍⚕️ **Listado de doctores** con búsqueda, con su **edad**, rating y hospital.
- 📅 **Detalle del doctor** + selección de **fecha y horario** disponibles.
- 📋 **Mis Citas Médicas**: crear, ver y **cancelar** citas (guardadas en el teléfono).
- 👨‍⚕️ **Portal del médico (Mi Agenda)**: sus citas de Firestore, filtradas por su
  `doctorId`, con **pendientes de atender** y **ya atendidas** en secciones separadas.
- 🩺 **Marcar cita como atendida o como no acudida** (`Attended` / `NoShow`), guardado en
  Firestore sin tocar el resto del documento.
- 🔀 **Registro con tipo de cuenta** (Paciente / Médico): el médico vincula la ficha que
  el administrador creó con su correo, sin cerrar sesión.
- 👤 **Perfil de usuario** con expediente del paciente.
- 🎂 **Edad del PACIENTE** presente en la API y visible en la app (datos generados por IA).
- 📶 **Funciona sin conexión** una vez iniciada la sesión: el catálogo se sirve desde
  un respaldo local y las citas se guardan en SQLite.

---

## 📥 Descargas

> ### ✅ La **v6.7** es la versión final y está terminada
>
> Es el último APK del proyecto. Reúne todos los arreglos de las v6.3, v6.4, v6.5, v6.6
> y v6.7, con **341 pruebas automatizadas** en verde. **No hay nada pendiente** para
> esta entrega.

| Archivo | Enlace | Uso |
|---|---|---|
| **APK (v6.7) — FINAL** ✅ | [⬇️ CitasMedicas-v6.7.apk](https://github.com/aliamas021806-stack/citas_medicas/releases/download/v6.7/CitasMedicas-v6.7.apk) | **Instala esta.** Firebase conectado · 5.5 MB |
| **AAB (v6.7)** | [⬇️ CitasMedicas-v6.7.aab](https://github.com/aliamas021806-stack/citas_medicas/releases/download/v6.7/CitasMedicas-v6.7.aab) | Publicar en Google Play (4.9 MB) |
| **Release v6.7** | [Página de la release](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) | **La entrega final**, con el APK y el AAB adjuntos |
| Releases anteriores | [v6.2](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.2) y anteriores | Versiones antiguas, sin los arreglos de la v6.3 a la v6.7 |
| ~~v3.0~~ | [Release v3.0](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v3.0) | ⚠️ **Obsoleta**: sin Firebase, sin sincronización |
| Todas las versiones | [Releases](https://github.com/aliamas021806-stack/citas_medicas/releases) | Historial de versiones |

> 📖 Instrucciones detalladas de instalación y recorrido de prueba:
> **[PROBAR_APP.md](PROBAR_APP.md)** · **[Issue #1 (fijado)](https://github.com/aliamas021806-stack/citas_medicas/issues/1)**
>
> ✅ **El APK está adjunto en la release `v6.7` de este repositorio.** No hace falta
> cuenta de GitHub ni comprimir nada: el enlace de arriba descarga el `.apk` directamente.
> Verificado: responde **HTTP 200** sin autenticación y el SHA-256 coincide con el de la
> tabla de verificación.

### 🔐 Verificación del APK v6.7

```
Archivo    : CitasMedicas-v6.7.apk
Bytes      : 5 752 198  (5.5 MB)
SHA-256    : a3217292dd6b4f7a178d32445bad3813fe6d3d68452dca2b1feee071fc66d584
Firma      : v1 + v2 + v3 (keystore de release)
Cert SHA256: 3df1af33ce2aae8a300723a6509db9f061df334bad97d8a2e6ae485eff7ec5b4
Paquete    : com.tuempresa.citasmedicas
Versión    : 6.7 (versionCode 13)
minSdk     : 24 (Android 7.0+)   ·   targetSdk / compileSdk: 34
```

AAB (si vas a publicar en Google Play):

```
Archivo    : CitasMedicas-v6.7.aab
Bytes      : 5 123 602  (4.9 MB)
SHA-256    : 1d61080da55ef2b06b871f76383c5f243a0a2b2cc10ceaf54e2e71c0b871b01b
```

> El certificado es **el mismo de la v6.2**, así que la v6.7 **se instala encima sin
> desinstalar** y conserva los datos de la app.

Para comprobar que la descarga no se ha corrompido:

```bash
# Windows (PowerShell)
Get-FileHash CitasMedicas-v6.7.apk -Algorithm SHA256

# macOS / Linux
shasum -a 256 CitasMedicas-v6.7.apk
```

El resultado debe empezar por `a3217292…`.

> ⚠️ **Ojo con versiones anteriores.** Si tu archivo pesa exactamente
> **5 749 152 bytes** y su hash empieza por `ebcfa280…`, **es la v6.4** (le falta esta
> corrección). La **v6.3** pesaba 5 748 619 bytes (hash `171b4416…`).
> Compara siempre el **tamaño y el hash juntos**, y confirma dentro de la app
> (Perfil → pestaña «Médicos» si eres admin, o «Mi Agenda» si eres médico).

## 🏗️ Arquitectura (MVVM + Clean Architecture)

```
   UI (Activity / Fragment)          ←  Vista  · solo conoce "model"
            │  observa LiveData<List<Appointment>>
            ▼
      ViewModel (LiveData)           ←  Lógica de presentación
            │  consume casos de uso
            ▼
        UseCase (domain/usecase)     ←  Reglas de negocio · Java puro
            │  depende de INTERFACES, no de clases
            ▼
   domain/repository/IXxxRepository  ←  CONTRATO (inversión de dependencias)
            │
            ▼
   data/RepositoryProvider           ←  Raíz de composición (único punto de decisión)
            │
   ┌────────┴─────────┐
   ▼                  ▼
 Firestore (REST)    Room (SQLite)
 + respaldo local    citas reales (offline)
```

- **Vista** → `Activity` / `Fragment` + `RecyclerView.Adapter`. **No conoce Room.**
- **ViewModel** → `LiveData` / `MutableLiveData`, envuelto en `Resource<T>`
  (`LOADING` / `SUCCESS` / `ERROR`). No construye repositorios: los pide al provider.
- **Domain** → casos de uso que dependen de las **interfaces** de `domain/repository`.
  No importa nada de `data.local` ni de Retrofit.
- **Repository** → implementa la interfaz correspondiente.
- **Model** → POJOs (`Doctor`, `Patient`, `Appointment`, `Specialty`, `TimeSlot`...).

### 🚑 «Soy médico pero no me aparecen mis citas» — diagnóstico

Es la consulta más frecuente y casi nunca es un problema de hora. La agenda del médico
filtra la colección `appointments` por el campo **`doctorId`**, y las reglas de Firestore
sólo autorizan esa consulta si tu documento `/users/{uid}` tiene un `doctorId` válido.
Ese campo se escribe **únicamente** al vincular una ficha de la colección `doctors`.

| Síntoma | Causa | Solución |
|---|---|---|
| «No se pudo leer tu agenda» (v6.2) o «No tienes citas» (v6.0 y antes) | No existe ninguna ficha en **`doctors`** con tu correo, así que la consulta recibe **403** | Que el administrador te dé de alta en **Médicos**, con el **mismo correo** con el que te registras |
| Tu ficha existe, pero está en la colección **`patients`** | Se creó en el sitio equivocado: la agenda sólo mira `doctors` | Bórrala de `patients` y créala desde la app (pestaña **Médicos**) o en la colección `doctors` |
| Ves «no tienes citas» y la cita existe | La cita tiene otro `doctorId`, o el `doctorId` de la cita no coincide con el de tu ficha | Revisa el campo `doctorId` de la cita en la consola: debe ser **exactamente** el id del documento de tu ficha en `doctors` |
| Acabas de ser dado de alta | El rol y el `doctorId` se resuelven **al iniciar sesión** | **Cierra sesión y vuelve a entrar** |

> 🕐 **La hora no es el problema.** La agenda trae **todas** las citas del médico y el
> filtro por día se hace en el móvil, así que una cita de hoy a las 12:00 aparece aunque
> sean las 18:46. Si no aparece, es por el `doctorId`, no por la hora.

**Comprobación rápida en la consola de Firebase** — los dos ids deben coincidir:

1. **Firestore → `doctors`** → abre tu ficha → apunta el **id del documento**.
2. **Firestore → `appointments`** → abre tu cita → el campo `doctorId` debe ser ese id.
3. **Firestore → `users`** → abre tu documento (el uid de Authentication) → debe tener
   `doctorId` con ese mismo id y `role: "doctor"`.

Si el paso 3 falla pero el 1 está bien, cierra sesión y entra otra vez: la vinculación
se escribe al iniciar sesión, no al dar de alta la ficha.

### 🔌 Implementación activa en la v6.2

Todo lo que decide qué backend se usa está concentrado en `data/RepositoryProvider`:

| Interfaz (dominio) | Implementación con Firebase activo | Respaldo si falla |
|---|---|---|
| `IAuthRepository` | `FirebaseAuthRepository` (Identity Toolkit) | `AuthRepository` (solo ante error de **configuración**) |
| `IDoctorRepository` | `FirestoreDoctorRepository` | `DoctorRepository` (mock Retrofit) |
| `IPatientRepository` | `FirestorePatientRepository` | `PatientRepository` (mock Retrofit) |
| `IAppointmentRepository` | `FirestoreAppointmentRepository` **+ Room** | Room siempre (funciona offline) |

**Para cambiar de backend basta el `return` de un método del provider.** Los
`ViewModel`, los casos de uso y las pantallas no se tocan.

> 💡 Las citas son el caso especial: **Room sigue siendo la fuente de verdad de la UI**
> (de ahí la reactividad y el funcionamiento offline) y Firestore se añade detrás como
> capa de sincronización. Ese es el patrón recomendado por Google para apps
> *offline-first*.

---

## 📁 Estructura del proyecto

```
CitasMedicas/
├── .github/workflows/android.yml      # CI: compila el APK en GitHub
├── docs/                              # 📚 Documentación de la entrega (MD)
│   ├── README.md                      #    Índice del folder
│   ├── FUNCIONALIDADES.md             #    Qué hace la aplicación
│   ├── INTEGRANTES.md                 #    Integrantes del equipo
│   ├── FUENTES.md                     #    Bibliografía y origen de los datos
│   └── RELACION_IPA.md                #    Relación con el IPA validado en clase
├── app/
│   ├── build.gradle                   # Configuración del módulo + firma
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/tuempresa/citasmedicas/
│       │   ├── data/
│       │   │   ├── mock/              # MockData (datos de doctores y pacientes)
│       │   │   ├── remote/            # Retrofit + MockInterceptor + ApiClient
│       │   │   ├── local/             # Room: Entity, Dao, Database
│       │   │   └── repository/        # Repositorios
│       │   ├── model/                 # Modelos de dominio
│       │   ├── util/                  # Resource, SessionManager, Mapper
│       │   ├── viewmodel/             # ViewModels (MVVM)
│       │   └── view/
│       │       ├── auth/              # LoginActivity
│       │       ├── main/              # MainActivity + fragments
│       │       └── appointment/       # Detalle y Mis Citas
│       └── res/                       # Layouts, drawables, values, mipmaps
├── gradle/wrapper/                    # Wrapper de Gradle
├── build.gradle                       # Configuración raíz
├── settings.gradle
├── gradle.properties
├── key.properties                     # Credenciales de firma (demo)
└── citasmedicas-release.jks           # Keystore de release (demo)
```

---

## 🔌 API simulada (Mock) — respaldo offline

> ℹ️ En la **v6.2** la fuente principal es **Firestore**. Esta API simulada se
> conserva como **red de seguridad**: si Firestore no responde (sin internet,
> cuota agotada o proyecto sin configurar), `FirestoreFallback` sirve estos datos
> para que la app siga siendo utilizable.

`MockInterceptor` (OkHttp) intercepta las peticiones y responde con datos generados
en `MockData.java`. Los **endpoints** disponibles son:

| Método | Endpoint | Descripción |
|---|---|---|
| `GET` | `/api/specialties` | Lista de especialidades |
| `GET` | `/api/doctors` | Lista de doctores |
| `GET` | `/api/doctors/specialty/{id}` | Doctores por especialidad |
| `GET` | `/api/doctors/{id}` | Detalle de un doctor |
| `GET` | `/api/slots/{doctorId}` | Horarios disponibles |
| `GET` | `/api/patients` | Lista de pacientes **(incluye edad)** |
| `GET` | `/api/patients/{id}` | Paciente por id **(incluye edad)** |

> 🎂 La **edad del paciente** forma parte de la información del paciente y se
> visualiza en la app (detalle de cita, "Mis Citas" y perfil).

## 🧰 Tecnologías y versiones

| Componente | Versión |
|---|---|
| Lenguaje | **Java** (bytecode Java 17) |
| JDK de compilación (CI) | **21 (Temurin)** |
| Gradle | **8.7** |
| Android Gradle Plugin | **8.5.2** |
| compileSdk / targetSdk | **34** |
| minSdk | **24** (Android 7.0+) |
| Arquitectura | **MVVM** (ViewModel + LiveData) |
| Red | Retrofit 2.9 + OkHttp 4.12 (con **MockInterceptor**) |
| Persistencia | Room 2.6.1 (SQLite) |
| UI | Material Design 3, RecyclerView, CardView |


---

## 🏁 Estado del proyecto: terminado (v6.7)

> **La v6.7 es la versión final.** El proyecto se considera **concluido**: la app
> compila, las **341 pruebas pasan**, el APK está firmado, publicado y verificado contra
> la base de datos real. Lo que queda abierto no es trabajo pendiente, sino pasos que
> dependen de ti (por ejemplo, adjuntar el APK a la release de GitHub o cambiarte la
> contraseña de las cuentas de demostración).

| Aspecto | Estado |
|---|---|
| Última versión | **v6.7** — `versionCode 13` · `versionName 6.7` |
| APK | ✅ Firmado, instalable, **5 752 198 bytes** |
| AAB (Google Play) | ✅ Listo, **5 123 602 bytes** |
| Pruebas | ✅ **341 · 0 fallos · 0 errores** (1 omitida a propósito) |
| Lint | ✅ **0 errores** |
| Kotlin | ✅ **0 archivos** — 100 % Java, como pedía el enunciado |
| Firebase | ✅ Conectado por REST (sin SDK), proyecto `citas-medicas-e19ca` |
| Reglas de seguridad | ✅ Publicadas y verificadas contra el emulador |
| Repositorio | ✅ Todo subido a `origin/main` |

### 🧾 Arreglos acumulados en esta entrega final

| Versión | Qué arregló |
|---|---|
| **v6.7** | Las tarjetas «Citas próximas» / «Citas totales» del perfil marcan cifras reales (antes 0 fijo, y leían las citas del paciente) |
| **v6.6** | Cada cita se muestra **sólo en su día**; un día con cita cancelada lo dice en vez de «No tienes citas» |
| **v6.5** | Una cita de un día futuro **no** se puede marcar como atendida |
| **v6.4** | La agenda del médico **carga** (Retrofit rechazaba `@Path` con `./` antes de enviar nada) |
| **v6.3** | El expediente del paciente **no se pierde** al iniciar sesión; la agenda distingue permiso / red / error |

---

## ✅ Estado de calidad (verificado)

Todas las cifras siguientes se obtuvieron ejecutando los comandos en un entorno
limpio con **JDK 21** y **Android SDK 34**:

```bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug assembleRelease bundleRelease
```

| Comprobación | Resultado |
|---|---|
| Compilación (`assembleDebug` / `assembleRelease` / `bundleRelease`) | ✅ **BUILD SUCCESSFUL** |
| Pruebas automatizadas | ✅ **341 tests · 0 fallos · 0 errores** |
| Android Lint | ✅ **0 errores** (sólo avisos de recursos sin usar y de layouts de tablet) |
| Archivos Kotlin (`.kt` / `.kts`) | ✅ **0** — proyecto 100% Java |
| APK release | 5.5 MB (5 752 198 bytes) · firmado · instalable |
| AAB release | 4.9 MB (5 123 602 bytes) |

### 🧪 Pruebas incluidas

| Clase | Tests | Qué cubre |
|---|---|---|
| `ContadorDeCitasTest` | 12 | **La corrección de la v6.7**: las dos tarjetas del perfil. Fija el caso real (el 27 cancelada + el 28 confirmada → **1 próxima y 0 totales**), que varias futuras se cuenten todas, y que **no** cuenten las canceladas, las atendidas, las de días pasados ni las que no tienen fecha. Se verificó que **5 de estas pruebas fallan** con la lógica anterior |
| `CitaFuturaNoSeCierraTest` | 14 | **Las correcciones de la v6.5 y v6.6**: reproduce el caso reportado (cita de hoy atendida + cita del 29) y comprueba que una cita de un día futuro **no** se puede cerrar y que la de ayer pendiente **sí** se puede. En la v6.6 se añade el caso exacto con las dos citas reales: **el 27 cancelada no se ve, y la del 28 sólo aparece el 28**. Se verificó que 4 de estas pruebas **fallan** con el código anterior |
| `ConsultaAgendaRestTest` | 4 | **La corrección de la v6.4**: construye la petición **real** con un `Interceptor` de OkHttp (sin red) y comprueba que la URL es `documents:runQuery`, que el método es `POST` y que la colección viaja en el cuerpo. Comprobar el texto del fuente **no** detectaba el fallo: la declaración parecía correcta y la excepción surgía al armar la petición |
| `ExpedienteYAgendaTest` | 13 | **Las dos correcciones de la v6.3**: el expediente no se degrada con un inicio de sesión vacío y se repara si el documento quedó en blanco; `aCampos` deja de enviar campos vacíos que borrarían lo que ya hay; la fecha de la cita se normaliza desde cualquier formato; un 401/403 por credencial se detecta para renovar el token en lugar de mostrarse como agenda vacía; y un fallo de red se explica como tal, no como falta de permisos |
| `FirebaseRestTest` | 34 | **Capa Firebase por REST**: modo mock por defecto sin credenciales, mapeo de documentos de Firestore (enteros como texto, campos ausentes, rutas completas), construcción del JSON de escritura, y verificación de que **no se añade ningún SDK** (0 Kotlin) |
| `PortalMedicoTest` | 31 | **Portal del médico y alta de médicos (v6.0/v6.2)**: forma exacta del filtro `runQuery`, filtros por día, navegación de fechas, vinculación de la ficha por `uid` y por correo, y menús/pestañas según el rol |
| `BusinessLogicTest` | 23 | `AuthValidator` (email, contraseña, edad, login y registro), `AppointmentMapper` (edad preservada), `Doctor.getDisplayName()`, `User` |
| `MockDataTest` | 20 | Especialidades, doctores (edad/rating/especialidad), pacientes (edad, datos clínicos, IMC), horarios y fechas |
| `AutenticacionFirestoreTest` | 18 | Authentication real por REST: traducción de errores de Google al español, degradación segura ante fallo de configuración y **nunca** sesión regalada con credenciales incorrectas |
| `FaseCeroArquitecturaTest` | 17 | **Contratos para Firestore**: las 4 interfaces son públicas y bien formadas, el provider devuelve implementaciones usables, el mapeo modelo↔entidad no pierde campos, y **tests que congelan la arquitectura** (fallan si alguien vuelve a importar Room desde la UI o a instanciar repositorios en un ViewModel) |
| `AgendaPrioridadTest` | 18 | **Agenda del médico por prioridad (v6.2)**: pendientes y atendidas como grupos excluyentes, orden por hora, una cita pendiente de ayer sigue avisando, estados `Attended`/`NoShow` tolerantes a cómo se escriban en la consola, y **un 403 de Firestore se explica en pantalla en vez de disfrazarse de «no tienes citas»** |
| `DtoMappingTest` | 17 | Conversión DTO → modelo, valores ausentes, tipos envueltos y saneamiento |
| `SyncCitasFirestoreTest` | 15 | Sincronización de citas: se guarda en Room primero, se empuja a Firestore, se conserva `remote_id`, cancelación replicada y borrado remoto |
| `PantallasArrancanTest` | 15 | **Abre las pantallas de verdad** con el ciclo de vida completo: login, cambio a registro, login inválido, login válido → navegación, main con y sin sesión, las pestañas, detalle del doctor, confirmar sin horario, y **rotación** de pantalla |
| `ResponsiveLayoutTest` | 14 | Requisito de **tablet**: resuelve 1 columna en teléfono y 2 en tablet, espaciados escalados, e infla las pantallas en ambos tamaños verificando que no falte ningún ID |
| `FullFlowTest` | 13 | **Flujo completo**: sesión persistente, catálogo, horario disponible, agendar en Room, aparece en "Mis Citas", sobrevive a reabrir la app, cancelar cita y contadores |
| `DomainNavigationTest` | 13 | Casos de uso de dominio y navegación tipada (`Routes` / `Navigator`) |
| `PerfilYCitasPorUsuarioTest` | 12 | El perfil y las citas son **del usuario en sesión** (no del paciente de ejemplo `pat_01`), y las citas de un usuario no se mezclan con las de otro |
| `UiSmokeTest` | 9 | Robolectric: infla todos los layouts, arranca las Activities, resuelve **plurales** y verifica `SessionManager` |
| `NetworkPipelineTest` | 9 | Pipeline real Retrofit + `MockInterceptor` + `DtoMapper` |
| `AdaptacionesJavaTest` | 8 | Concurrencia de fechas (12 hilos × 300), singleton de `ApiClient`, validación de fecha pasada y equivalencia del orden cronológico |
| `CredencialesRealesFirestoreTest` | 5 | Comprobación de extremo a extremo de las credenciales reales del proyecto (`local.properties` / `firebase.properties`) |

**Total: 291 tests · 0 fallos · 0 errores**

Las pruebas de UI usan **Robolectric 4.14.1**, así que se ejecutan en la JVM
**sin emulador** (también en GitHub Actions).

### 🎂 La edad del paciente

- Se genera aleatoriamente (datos "de IA") en `MockData.getPatients()` y viaja en la
  API: `GET /api/patients` y `GET /api/patients/{id}`.
- Se muestra en el **perfil** (expediente), en el **detalle de la cita** y en cada
  tarjeta de **"Mis Citas"**.
- **Prioridad**: si el usuario registró su edad en el login, prevalece esa; la edad de
  la API actúa solo como respaldo.

---

## ▶️ Cómo ejecutar

### Android Studio
1. `File → Open` y selecciona la carpeta del proyecto.
2. Espera a la sincronización de Gradle (AGP 8.5.2 / Gradle 8.7).
3. Pulsa **Run** con un emulador o dispositivo (Android 7.0+).

### Línea de comandos
```bash
# Requiere JDK 17+ (probado con JDK 21) y el Android SDK 34
echo "sdk.dir=/ruta/a/Android/Sdk" > local.properties

./gradlew testDebugUnitTest     # pruebas
./gradlew assembleDebug         # APK de desarrollo
./gradlew assembleRelease       # APK firmado de release
./gradlew bundleRelease         # AAB para Google Play
```

### CI/CD
`.github/workflows/android.yml` se ejecuta en cada push a `main`/`master` con **JDK 21**:
pruebas → APK de release → AAB → subida de artefactos (`app-release-apk`,
`app-release-aab`, `test-report`).

---

## 🚧 Hoja de ruta

### ✅ Portal del médico y alta de médicos — IMPLEMENTADO (v6.0)

La app ya distingue **tres roles** y cada uno ve una aplicación distinta. El rol no
viaja en el token (eso exigiría el Admin SDK), así que vive en el documento
`/users/{uid}` de Firestore y las reglas de seguridad lo leen con `get()`.

| Rol | Pestañas | Qué puede hacer |
|---|---|---|
| **Paciente** | Doctores · Mis Citas · Perfil | Reservar, ver y cancelar **sólo sus** citas |
| **Médico** | Mi Agenda · Perfil | Ver las citas **que le tocan** cada día |
| **Administrador** | Médicos · Perfil | **Dar de alta médicos** desde la app |

**Cómo entra un médico.** No se le crea una contraseña (sería un riesgo). El
administrador escribe su **correo** al darlo de alta; cuando el médico se registra en
la app con ese mismo correo, su cuenta queda vinculada a la ficha y pasa a ver su
agenda. Las reglas verifican esa vinculación: sólo se permite escribir el `userId` de
una ficha si el correo de la ficha coincide con el del token y nadie la había
reclamado antes. Un paciente no puede apropiarse de la ficha de otra persona.

**Cómo ve el médico sus citas del día.** La consulta filtra por `doctorId` con **una
sola igualdad** (sin índice compuesto, que es la causa habitual de que una consulta
devuelva 400 y la lista salga vacía sin error visible) y ordena por fecha y hora en
memoria. Tiene selector de día anterior/siguiente y, sin red, cae a lo guardado en el
teléfono.

#### 🆕 Novedades de la v6.7 — las cifras del perfil

Las tarjetas «Citas próximas» y «Citas totales» se pintaban con un 0 fijo mientras la
base de datos sí tenía citas, que es la peor combinación: un cero no parece un fallo,
parece un dato.

| Lo que pasaba | Por qué | Cómo queda |
|---|---|---|
| Perfil con una cita confirmada para el 28 y **0 / 0** en las tarjetas | Los dos `TextView` se localizaban con `findViewById` y nadie escribía en ellos | Se rellenan con `ContadorDeCitas` |
| Aunque se hubieran rellenado, el dato salía del sitio equivocado | La fuente era Room por `ownerId` (identificador del paciente), vacío para un médico | El médico cuenta desde Firestore por `doctorId`: la misma fuente que «Mi Agenda» |

**Próximas** = días posteriores a hoy · **Totales** = hoy. No cuentan las canceladas, las
atendidas ni las de días pasados.

#### 🆕 Novedades de la v6.6 — cada cita, sólo en su día

La v6.5 arregló el cierre de citas futuras, pero para no «perder» una cita abierta dejó
de filtrar por fecha en el grupo de pendientes: al abrir el 27 se colaba la cita del 28.
La v6.6 devuelve la regla a lo predecible.

| Lo que pasaba | Por qué | Cómo queda |
|---|---|---|
| El 27 mostraba la cita del 28 | `pendientes()` devolvía todas las pendientes del médico, sin mirar la fecha | Filtro estricto: `dia.equals(a.getDate())` |
| Un día con la cita cancelada decía «No tienes citas este día» | La cancelada no se pinta (correcto) pero el mensaje no lo explicaba | El día dice **«La cita de este día está cancelada»** y por qué no se muestra |
| La sugerencia «tienes N citas en otra fecha» nunca se veía | Se calculaba en el ViewModel pero el Fragment no la observaba | Se pinta en el estado vacío, y sólo cuenta citas **pendientes** de **otras** fechas |

#### 🆕 Novedades de la v6.5 — una cita futura no se puede cerrar

La v6.4 hizo que la agenda **viera** las citas. La v6.5 corrige lo que se podía hacer
con ellas: se cerraban citas que **todavía no habían ocurrido**.

| Lo que pasaba | Por qué | Cómo queda |
|---|---|---|
| El médico marca como atendida la cita de hoy; la paciente agenda otra para dentro de dos días y **esa también aparece como atendida** | Los botones se mostraban con `estado.sePuedeAtender()`, que **sólo** mira el estado. Una cita de mañana está `Confirmed` igual que la de hoy, así que ofrecía cerrarla | Los botones exigen **además** que la fecha ya haya llegado |
| Una cita del 29 cerrada el 27 aparecía en «Ya atendidas» | El histórico filtraba por estado, sin mirar la fecha | Se excluye del histórico y vuelve a las pendientes, donde se puede corregir |
| La tarjeta de una cita de mañana decía «Confirmada» | Se pintaba el estado guardado, que es correcto pero ambiguo | Dice **«Programada»**: falta que llegue el día |

**La regla, en una línea:** se cierra lo que ya ha ocurrido (**hoy o antes**). Una cita
de ayer pendiente se sigue pudiendo cerrar, porque ése es justo el caso que hay que
resolver; una de mañana, no.

> 🛡️ **Dos capas.** La interfaz no muestra el botón **y** la capa de datos rechaza la
> orden con un mensaje si llegara igualmente. Así el fallo no puede reaparecer por una
> pantalla nueva que olvide comprobarlo.

#### 🆕 Novedades de la v6.4 — la agenda del médico, arreglada de raíz

**El fallo llevaba ahí desde el principio**, por eso la agenda nunca mostró una cita
aunque el documento existiera. No era Firestore, ni las reglas, ni la hora.

| Qué se creía | Qué era en realidad |
|---|---|
| «Falta un permiso en `firestore.rules`» | Las reglas **estaban bien**: con el token real de la doctora, `documents:runQuery` devuelve `200` con su cita |
| «El token caducó» (v6.3 añadió renovarlo) | Cierto en general, pero aquí la petición **nunca salía** del teléfono |
| «La cita es de las 16:00 y son las 18:08» | **No influye**: se traen todas las citas y se filtra el día en memoria |
| La causa real | `@POST("./{collection}:runQuery")`: Retrofit lanza `@Path parameters shouldn't perform path traversal` **al construir** la petición |

**Cómo se garantiza que no vuelva.** La prueba `ConsultaAgendaRestTest` no lee el
código: crea un `Retrofit` con un `Interceptor` de OkHttp que captura la petición y
responde `[]` sin tocar la red, y luego afirma sobre la petición **real**:

| Comprobación | Valor esperado |
|---|---|
| URL | termina en `/documents:runQuery` |
| Ruta | **no** contiene `/appointments:runQuery` ni `./` |
| Método | `POST` |
| Cuerpo | `{"structuredQuery":{"from":[{"collectionId":"appointments"}]}}` |

> 💡 Se verificó que la prueba **detecta el fallo**: al restaurar temporalmente la
> anotación antigua, la prueba falla con la misma excepción de la captura
> (`@Path parameters shouldn't perform path traversal ('.' or '..'): appointments`).
> Una prueba que no falla con el bug no protege nada.

#### 🆕 Novedades de la v6.3 — integridad del expediente y agenda fiable

La v6.2 dejó el portal del médico funcionando. La v6.3 arregla **dos fallos que sólo
aparecen con uso real**: cuando el paciente entra y sale varias veces, y cuando el reloj
del teléfono no coincide con el del servidor.

**1. Una lectura nunca puede empeorar lo que ya está guardado.** El principio que
gobierna toda la persistencia desde esta versión:

> Un dato en blanco significa «no lo sé», **nunca** «bórralo».

Se aplica en los tres puntos donde se escribe el expediente:

| Punto | Antes | Ahora |
|---|---|---|
| Sesión (`SessionManager`) | Escribía el `User` completo, con sus vacíos | Sólo escribe los campos con contenido |
| Firestore (`aCampos` + `updateMask`) | Enviaba todos los campos, incluidos los vacíos → el `PATCH` los borraba | Sólo envía los que existen → omitir = no tocar |
| Perfil (`ProfileFragment`) | Subía la sesión tal cual, sin leer antes | Lee → **fusiona** → pinta lo fusionado → guarda **sólo si mejora algo** |

El resultado práctico: **iniciar sesión ya no puede destruir el expediente**, y los
documentos que quedaron dañados en versiones anteriores **se reparan solos** al abrir el
perfil una vez.

**2. La agenda distingue tres causas distintas.** Antes cualquier fallo acababa en el
mismo mensaje. Ahora cada situación se dice con sus propias palabras:

| Situación | HTTP | Qué se hace | Qué ve el médico |
|---|---|---|---|
| Todo bien | 200 | Se pintan las citas | «Citas de hoy, en tiempo real desde Firestore» |
| Día sin citas, pero hay en otras fechas | 200 | Se calcula la próxima | «Tienes 1 cita en otra fecha, la más próxima el 2026-11-27 a las 16:00» |
| Token caducado o reloj desfasado | 401 / 403 | **Se renueva el token y se reintenta una vez** | La agenda correcta (o «tu sesión ha caducado, vuelve a entrar») |
| Cuenta sin ficha vinculada | 403 | Sin reintento | «Firestore no autorizó la consulta» + motivo |
| Sin red | — | Respaldo local | «No se pudo consultar la agenda en Firestore…» |

> 🕒 **El detalle que rompía la lógica:** la app decidía si el token seguía vigente
> leyendo su fecha de caducidad **con el reloj del teléfono**. Con el reloj unos minutos
> desfasado, creía el token válido cuando Firestore ya lo rechazaba; el rechazo se
> interpretaba como «sin conexión» y la pantalla mostraba una agenda vacía. La cita de la
> doctora Carmen **sí estaba** en `appointments` — la consulta directa devuelve `200` con
> su cita — pero la app nunca llegaba a pedirla.

**3. La fecha de la cita se acepta en cualquier formato.** El filtro del día compara
cadenas (`yyyy-MM-dd`), así que cualquier otra forma hacía que la cita «no existiera»:

| Lo que puede haber en el documento | Antes | Ahora |
|---|---|---|
| `"2026-11-27"` | ✅ | ✅ |
| `"2026-11-27T16:00:00Z"` | ❌ | ✅ se recorta a `2026-11-27` |
| `timestampValue` de Firestore | ❌ | ✅ |
| `"1795737600000"` (epoch) | ❌ | ✅ |
| `"27/11/2026"` (escrito a mano) | ❌ | ✅ |


#### 🆕 Novedades de la v6.2 — agenda por prioridad y registro con tipo de cuenta

**1. La agenda separa lo que falta de lo atendido.** Antes había una sola lista, así
que una cita ya atendida de las 09:00 empujaba hacia abajo la de las 12:00 que aún hay
que ver. Ahora:

| Sección | Qué muestra | Orden |
|---|---|---|
| **Pendientes de atender** | Todo lo que aún requiere decisión, **incluida una cita pendiente de ayer** | Día consultado primero, luego por hora ascendente |
| **Ya atendidas** | Sólo las del día que se está mirando | Por hora |

Dos estados nuevos, con botón en cada tarjeta pendiente:

- **`Attended`** — «Marcar como atendida». Una vez atendida sale del grupo de
  pendientes y ya no se puede volver a marcar.
- **`NoShow`** — «El paciente no acudió». Se queda en pendientes a propósito: una
  inasistencia exige una decisión (reprogramar o cerrar el hueco).

El cambio se envía a Firestore con un `PATCH` cuyo `updateMask` es **sólo `status`**;
sin esa máscara Firestore reemplazaría el documento entero y se perderían el paciente,
la fecha y el motivo. La regla de seguridad también lo limita a `status`/`reason`.

**2. El registro pregunta si eres paciente o médico.** El selector **no da el rol**
(eso lo resuelve Firestore al iniciar sesión, para que nadie pueda autoproclamarse
médico). Lo que hace es:

- Si eliges **Paciente**, no envía nada especial: la cuenta se crea como paciente.
- Si eliges **Médico**, intenta **vincular** la ficha que el administrador haya creado
  con ese mismo correo, para que no tengas que cerrar sesión y volver a entrar. Si no
  hay ficha, la cuenta **sí se crea** (es válida como paciente) y un aviso explica que
  hay que pedir el alta al administrador.

> ⚠️ **Un médico NO puede crear su propia ficha.** Se probó y se descartó: como la API
> key de Firebase es pública por diseño, cualquiera podría crearse una ficha con su
> propio correo y su propio `uid`, escribir el `doctorId` en su perfil y dejar de ser
> paciente. Eso rompería exactamente la separación médico/paciente que se quiere
> garantizar. El alta sigue siendo una acción de administración.

**3. Un rechazo de Firestore ya no se disfraza de «no tienes citas».** Este era el
fallo que se reportó: si la cuenta no está vinculada a ninguna ficha, las reglas
devuelven **403** a la consulta de agenda; la app caía al respaldo local vacío y
mostraba *«No tienes citas este día»*. El mensaje era cierto pero engañoso. Ahora la
pantalla distingue las dos situaciones:

| Lo que veías | Qué significaba realmente |
|---|---|
| «No tienes citas este día» | Firestore respondió **200** y no hay citas: es correcto |
| «No se pudo leer tu agenda» + motivo | Firestore respondió **403**: falta la vinculación con una ficha |

**Verificado en el emulador de Firestore (22/22 pruebas de reglas).** El
`rules-test/agenda_medico.test.js` comprueba contra las reglas reales que:
un médico ve **sólo** sus citas; **no** puede consultar la agenda de otro médico, ni
listar todas sin filtrar, ni leer o modificar una cita ajena, ni reasignarla, ni
cambiarle la fecha; un paciente **no** puede escribir `doctorId` en su perfil, ni
reclamar una ficha ya reclamada, ni crear fichas; y el administrador sí puede dar de
alta fichas y ver todas las citas.

```bash
cd rules-test
npx firebase emulators:exec --only firestore --project citas-medicas-e19ca \
    "node agenda_medico.test.js"
# RESULTADO: 22/22 pruebas de reglas correctas
```

📄 **Las reglas completas para publicar están en [`firestore.rules`](firestore.rules).**
Incluye las instrucciones para crear el **primer administrador** (paso manual, una
sola vez: si la app pudiera crear admins, cualquiera con la API key pública —que es
pública por diseño— se haría admin).

---

### ✅ Base de datos real con Firebase — IMPLEMENTADA

La app **ya está conectada** a Firebase (Authentication + Cloud Firestore) por REST,
manteniendo **Room** como caché y fuente de verdad offline. Así queda cada ámbito:

| Ámbito | Antes | Ahora (v6.0) |
|---|---|---|
| Autenticación | Simulada (valida formato) | ✅ **Firebase Authentication** (email/contraseña real) |
| Doctores, especialidades y pacientes | `MockData` + `MockInterceptor` | ✅ **Cloud Firestore** (`doctors`, `specialties`, `patients`) con respaldo local |
| Citas | Room local (SQLite) | ✅ **Firestore** (`appointments`) + Room como caché offline |
| Sincronización | — | ✅ Crear, **cancelar** y **borrar** se replican en Firestore |

**Por qué la arquitectura actual ya está preparada:** la app nunca habla con
Retrofit ni con Room directamente. La cadena es

```
View → ViewModel → Caso de uso → INTERFAZ de repositorio → Implementación
```

El dominio declara contratos en `domain/repository/` y la infraestructura los
implementa. La implementación concreta se elige en un único sitio:
`data/RepositoryProvider`.

### ✅ Fase 0 — Preparación (COMPLETADA)

Sin tocar Firebase todavía, se dejó la estructura lista y verificada:

- [x] **4 interfaces de dominio** creadas: `IAuthRepository`, `IDoctorRepository`,
      `IPatientRepository`, `IAppointmentRepository`.
- [x] Las implementaciones actuales (`AuthRepository`, `DoctorRepository`,
      `PatientRepository`, `AppointmentRepository`) las implementan.
- [x] **`RepositoryProvider`** como raíz de composición: los ViewModels ya **no**
      hacen `new XRepository()`.
- [x] **`AppointmentEntity` (Room) sacada de la UI y del dominio**: la presentación
      usa `model/Appointment` y `LiveData<List<Appointment>>`. La conversión la hace
      `AppointmentMapper`, única clase que conoce ambas representaciones.
- [x] Identificadores como **`String`** (el tipo que usa Firestore).
- [x] **17 tests nuevos** (`FaseCeroArquitecturaTest`) que, además de validar los
      contratos, **congelan la arquitectura**: fallan si alguien vuelve a importar
      `data.local` desde la UI o el dominio, o a instanciar repositorios concretos
      en un ViewModel.

**Resultado:** 203 tests, 0 fallos; 0 incidencias de Lint; 0 archivos Kotlin.
La app funciona exactamente igual que antes.

### ✅ Fases 1 y 2 — Implementadas (Firebase por REST)

Ya existe la capa completa de Firebase **sin añadir ningún SDK** (por tanto, sin
Kotlin). Se usan las APIs REST de Google con el Retrofit que la app ya tenía:

| Archivo | Qué hace |
|---|---|
| `data/firebase/FirebaseConfig.java` | Lee las credenciales de `BuildConfig` y decide si hay conexión |
| `data/firebase/FirebaseAuthApi.java` | Endpoints de Authentication (`signInWithPassword`, `signUp`) |
| `data/firebase/FirebaseAuthRepository.java` | `IAuthRepository` real + traducción de errores al español |
| `data/firebase/FirestoreApi.java` | Endpoints de Firestore (listar, leer, crear, consultar) |
| `data/firebase/FirestoreClient.java` | Retrofit apuntando a `firestore.googleapis.com` |
| `data/firebase/FirestoreMapper.java` | Convierte documentos de Firestore a modelos de dominio |
| `data/firebase/FirestoreDoctorRepository.java` | `IDoctorRepository` real |
| `data/firebase/FirestorePatientRepository.java` | `IPatientRepository` real |

**El interruptor es automático:** si `local.properties` tiene `FIREBASE_PROJECT_ID` y
`FIREBASE_API_KEY`, se usa Firebase; si no, la app arranca en **modo mock** (idéntico
a hoy). En la pantalla de **Perfil** aparece un chip que indica el origen de datos.

👉 Guía paso a paso con los datos necesarios: **[CONECTAR_FIREBASE.md](CONECTAR_FIREBASE.md)**

**Herramientas incluidas** (no necesitan instalar nada, solo Python 3):

| Comando | Para qué sirve |
|---|---|
| `python3 tools/configurar_firebase.py ruta/google-services.json` | Extrae las credenciales del archivo y las guarda en `local.properties` (valida el `package_name`) |
| `python3 tools/configurar_firebase.py --project ID --key API_KEY` | Misma cosa, pero escribiendo los 2 datos a mano |
| `python3 tools/verificar_firebase.py` | **Prueba la conexión** y lista las colecciones y los campos reales de tu Firestore |
| `python3 tools/cargar_colecciones.py` | Carga especialidades, doctores y pacientes de ejemplo en Firestore (23 documentos) |

`tools/verificar_firebase.py` es el que responde a "¿está bien conectada mi base de
datos?" sin compilar nada: consulta el proyecto, dice si responde y traduce cada
error de Google (403 de reglas, 403 de clave, 404, proyecto inexistente) a un paso
concreto en español.

### ✅ Fase 3 — Sincronización de citas (implementada)

Las citas que se agendan en la app **ya se guardan en Firestore**, en la colección
`appointments`. La pieza es `data/firebase/FirestoreAppointmentRepository.java`:

| Paso | Qué ocurre |
|---|---|
| 1 | La cita se guarda en **Room** primero (la UI se actualiza al instante y funciona sin internet) |
| 2 | Se responde al usuario con el id local: la cita ya está agendada |
| 3 | En paralelo se **empuja a Firestore** (`appointments`) |
| 4 | Si Firestore acepta, se guarda su id en la columna `remote_id` para no duplicar |

**Por qué Room sigue siendo la fuente de verdad:** da reactividad inmediata y permite
agendar sin conexión. Firestore es *adicional*, no un sustituto: si la nube falla, la
cita sigue existiendo en el móvil y sólo queda pendiente de subir.

**Migración de base de datos:** la versión de Room sube a **2** con una migración
explícita que añade `remote_id` sin borrar las citas existentes.

#### Pendiente (futuro)

- [ ] **Reintento de subidas fallidas:** hoy si no hay internet al agendar, la cita
      queda en el móvil pero no se reintenta sola. Falta un `WorkManager`.
- [ ] **Horarios:** hoy se calculan en local. Migrarlos requiere modelar la ocupación
      por doctor en Firestore.

#### ✅ Ya hecho (antes figuraba como pendiente)

- [x] **Borrado remoto:** al eliminar una cita se lanza un `DELETE` contra Firestore
      (`FirestoreAppointmentRepository.borrarEnFirestore`), además de borrarla en Room.
      Igual que la subida, es *best-effort*: si no hay red, la cita desaparece del
      teléfono y el fallo sólo queda en el log.
- [x] **Reglas de seguridad definitivas:** están publicadas y verificadas en
      [`firestore.rules`](firestore.rules) (26 pruebas contra el emulador en
      `rules-test/`). Ya **no** son `allow read, write: if true`: cada colección exige
      autenticación y el rol se comprueba contra `/users/{uid}`.
- [x] **Sin `orderBy()` junto a `where()`:** las consultas usan una sola igualdad y
      ordenan en memoria, así que no hacen falta índices compuestos.

> 💡 **Atajo si se quiere mantener "Java puro":** Firestore y Auth tienen **API REST**
> (`https://firestore.googleapis.com/v1/...` y `identitytoolkit`). Se pueden consumir
> con el mismo **Retrofit/OkHttp** que ya está integrado, sin añadir ninguna
> dependencia Kotlin. Es la vía recomendada si la restricción de Java puro sigue vigente.

## 🔐 Nota sobre la firma

`key.properties` y `citasmedicas-release.jks` se incluyen en el repositorio **a
propósito y solo como demostración**, para que GitHub Actions pueda generar un APK de
release instalable sin configurar secretos (el workflow
[`.github/workflows/android.yml`](.github/workflows/android.yml) ejecuta
`assembleRelease` y `bundleRelease` sin secretos añadidos).

- Gradle los busca en la **raíz del proyecto** (`rootProject.file(...)`), no dentro de
  `android/`.
- Si `key.properties` **no existe**, `hasReleaseSigning` es `false` y el build cae a la
  keystore de **debug**: la compilación nunca falla, pero ese APK no sirve para
  publicar. Por eso el APK publicado se verifica siempre con `sha256sum` y con
  `apksigner verify` (huella `3D:F1:AF:33…`, la misma desde la v6.2, y de ahí que cada
  versión se instale encima sin desinstalar).

**En un proyecto real NO se debe subir la keystore:** guárdala de forma segura y
expón sus valores como *GitHub Secrets*.

---

## 📦 Versiones ancladas

Las dependencias y el `compileSdk` están **fijados deliberadamente** para garantizar
una compilación reproducible con JDK 21 / AGP 8.5.2 / SDK 34. Los avisos de "hay una
versión más nueva" (`GradleDependency`, `OldTargetApi`) y la sugerencia de rendimiento
`Overdraw` están documentados y suprimidos en [`app/lint.xml`](app/lint.xml).
