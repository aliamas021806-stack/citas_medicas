# 👥 Integrantes del equipo

**Proyecto:** Citas Médicas — aplicación Android de gestión de citas médicas
**Versión entregada:** 6.7

---

## Integrantes y roles

| # | Apellidos y nombres | Rol en el equipo |
|---|---|---|
| 1 | **Alvarado Suarez, Alissa Milagro** | **Coordinadora y programadora principal** |
| 2 | **Cabeza Molina, Alejandra Constanza** | **Segunda desarrolladora** y **facilitadora de la información del funcionamiento de la clínica** |
| 3 | **Caro Saldaña, Joel Renato** | **Documentador** y **tester** |
| 4 | **Gonzales Quintanilla, Jesús Abdel** | **Documentador** y **tester** |
| 5 | **Mozombite Pérez, Erick Limber** | **Desarrollador de interfaz de usuario** y **soporte al desarrollo** |
| 6 | **Rimarachin Ortiz, Yuli Estefani** | **Aseguramiento de calidad (QA)** y **validación de datos y textos** |

---

## Descripción de cada rol

### Alissa Milagro Alvarado Suarez — Coordinadora y programadora principal

Responsable de la coordinación del equipo y del desarrollo del núcleo de la aplicación:
la arquitectura (MVVM + Clean Architecture), la integración con Firebase por REST, la
capa de persistencia local con Room y el portal del médico. También se encargó de la
integración continua y de la publicación de las versiones del APK.

### Alejandra Constanza Cabeza Molina — Segunda desarrolladora y facilitadora de la información de la clínica

Desarrollo de la aplicación y **enlace con el dominio del negocio**: aportó la información
sobre cómo funciona una clínica real (flujo de atención, especialidades, horarios de
consulta, qué datos maneja un expediente, cómo se cierra una cita), que es la base sobre la
que se diseñaron las reglas de negocio y los datos de demostración de la aplicación.

### Joel Renato Caro Saldaña — Documentador y tester

Documentación del proyecto (README, guías de uso y este folder `docs/`) y **pruebas
manuales** de la aplicación: recorrido de los tres roles, verificación de los flujos de
reserva y cancelación de citas, y reporte de los fallos encontrados en cada versión.

### Jesús Abdel Gonzales Quintanilla — Documentador y tester

Documentación del proyecto y **pruebas manuales** de la aplicación: instalación del APK en
distintos dispositivos Android, pruebas de funcionamiento sin conexión, verificación de los
mensajes al usuario y validación de las versiones publicadas.

### Erick Limber Mozombite Pérez — Desarrollador de interfaz de usuario y soporte al desarrollo

Desarrollo de la **capa visual** de la aplicación: maquetación de los layouts, aplicación de
la guía de Material Design 3, definición de la paleta de colores y la tipografía, adaptación
a pantallas de tablet y ajuste de la barra de navegación según el rol del usuario. Además dio
**soporte al desarrollo**: apoyo en la corrección de fallos, revisión de los cambios antes de
integrarlos y mantenimiento de los recursos gráficos (`drawables`, estilos y textos).

### Yuli Estefani Rimarachin Ortiz — Aseguramiento de calidad (QA) y validación de datos y textos

**Control de calidad** de la aplicación: diseño y ejecución de los casos de prueba de los tres
roles, verificación de los estados de las citas (pendiente, confirmada, atendida, cancelada y
no acudió), comprobación de las validaciones de formulario y de los mensajes de error, y
registro de los defectos encontrados. También se encargó de la **validación de datos y
textos**: revisión de la coherencia de los datos de demostración (médicos, pacientes,
especialidades y horarios) y de que todos los textos de la interfaz estén en español y sean
correctos.

---

## Áreas de trabajo del proyecto

Para referencia de la revisión, el proyecto se dividió en estas áreas:

| Área | Qué incluye |
|---|---|
| **Arquitectura** | Capas MVVM + Clean Architecture, `RepositoryProvider`, navegación entre pantallas |
| **Autenticación** | Login, registro, manejo de sesión, validaciones de formulario |
| **Integración con Firebase** | Conexión por REST a Authentication y Firestore, mapeo de documentos |
| **Base de datos local** | Room (SQLite), sincronización, funcionamiento sin conexión |
| **Interfaz de usuario** | Layouts, Material Design 3, adaptación a tablet, barra de navegación por rol |
| **Rol de médico** | Agenda, cierre de citas como atendida o ausente, vinculación de la ficha |
| **Rol de administrador** | Alta de médicos y gestión de fichas |
| **Seguridad** | Reglas de Firestore y sus pruebas |
| **Pruebas automatizadas** | 341 pruebas unitarias y de integración |
| **Integración continua** | Workflow de GitHub Actions que compila el APK y el AAB |
| **Documentación** | README, guías de uso y carpeta `docs/` |

---

## Datos del repositorio

| Dato | Valor |
|---|---|
| Repositorio | <https://github.com/aliamas021806-stack/citas_medicas> |
| Rama principal | `main` |
| Cuenta propietaria | `aliamas021806-stack` |
| Licencia | MIT (ver [../LICENSE](../LICENSE)) |

---

## Ver también

- ⚙️ [FUNCIONALIDADES.md](FUNCIONALIDADES.md) — qué hace la aplicación
- 📖 [FUENTES.md](FUENTES.md) — bibliografía y origen de los datos
- 📱 [RELACION_IPA.md](RELACION_IPA.md) — relación con el IPA validado en clase
- 🏠 [README.md](README.md) — índice de la documentación
