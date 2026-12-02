# 📱 Relación del proyecto final con el IPA validado en clase

**Proyecto:** Citas Médicas — aplicación Android de gestión de citas médicas
**Versión entregada:** 6.7
**Repositorio:** <https://github.com/aliamas021806-stack/citas_medicas>

---

## Respuesta corta

| Pregunta del profesor | Respuesta |
|---|---|
| ¿El aplicativo del proyecto final es el mismo que se validó en clase? | **Sí, es el mismo proyecto.** No se cambió de proyecto. |
| ¿El proyecto cambió respecto a lo validado? | **No.** Se mantiene el mismo alcance, el mismo equipo y el mismo repositorio. |
| ¿Cambió el repositorio? | **No.** Sigue siendo el mismo repositorio: <https://github.com/aliamas021806-stack/citas_medicas> |
| ¿Hay un `.ipa` en este repositorio? | **No**, y no puede haberlo: es una aplicación **Android nativa**. El equivalente descargable aquí es el **`.apk`** (y el `.aab`). |
| ¿Se requiere crear un repositorio nuevo para el IPA? | **No.** El proyecto no cambió, así que no aplica la condición «si ha cambiado el proyecto». |

---

## 1. Sobre el término «IPA»

Conviene dejarlo explícito para que no haya confusión en la revisión:

| Término | Qué es | ¿Aplica a este proyecto? |
|---|---|---|
| **`.ipa`** | Formato de paquete de aplicaciones **iOS** (iPhone / iPad). Solo lo genera **Xcode** de Apple. | ❌ **No aplica.** Este proyecto es Android. |
| **`.apk`** | Formato de paquete de aplicaciones **Android**. Es el instalable. | ✅ **Sí.** Es el entregable de este repositorio. |
| **`.aab`** | *Android App Bundle*. Formato de publicación para Google Play. | ✅ **Sí.** También se genera. |

**Una aplicación Android no puede producir un `.ipa`.** Son plataformas distintas, con
lenguajes, compiladores y tiendas distintas. Generar un `.ipa` requeriría volver a escribir
la aplicación en Swift/SwiftUI con Xcode sobre macOS.

Por eso, el requisito del profesor se cumple **adaptando el formato**: donde dice
`.ipa` se entrega el `.apk`, que es su equivalente exacto en Android.

### Dónde está el archivo instalable

| Archivo | Dónde |
|---|---|
| **`CitasMedicas-v6.7.apk`** (el instalable) | [Release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) |
| **`CitasMedicas-v6.7.aab`** (para Google Play) | [Release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) |
| APK generado por el workflow | Pestaña **Actions** → última ejecución verde → *Artifacts* → `app-release-apk` |

---

## 2. Relación con lo validado en clase

### 2.1 Qué se validó y qué se entrega

| Aspecto | Estado |
|---|---|
| Proyecto presentado en clase | Citas Médicas — gestión de citas médicas con roles de paciente, médico y administrador |
| Alcance entregado | **El mismo**, sin recortes |
| Equipo | **El mismo** (ver [INTEGRANTES.md](INTEGRANTES.md)) |
| Repositorio | **El mismo**, sin migraciones |
| Cambio de proyecto | **Ninguno** |

### 2.2 Evolución desde la validación

El proyecto no cambió de **alcance**, pero sí recibió correcciones y mejoras técnicas hasta
llegar a la versión que se entrega:

| Versión | Aporte |
|---|---|
| v1.0 – v1.1 | Base: catálogo de especialidades y médicos, navegación |
| v2.0 – v3.0 | Reserva de citas y listado de «Mis Citas» |
| v4.0 | Persistencia local con Room (funcionamiento sin conexión) |
| v5.0 | Arquitectura MVVM + Clean Architecture definitiva |
| v6.0 – v6.1 | Conexión real a Firebase (Authentication + Firestore por REST) |
| v6.2 | Roles de médico y administrador; reglas de seguridad de Firestore |
| v6.3 – v6.7 | Correcciones del portal del médico, vinculación de ficha, edición de perfil y agenda por día |

Esto **no constituye un cambio de proyecto**: es el mismo aplicativo, en su versión final.
El historial completo está en [Releases](https://github.com/aliamas021806-stack/citas_medicas/releases)
y en la sección de cambios del [README](../README.md).

---

## 3. Enlace al repositorio del IPA

> **Este apartado es el que pide el profesor.** Aquí va el enlace.

**Proyecto no cambiado → no se creó un repositorio nuevo para el IPA.**

| Requisito | Respuesta |
|---|---|
| ¿El grupo creó un repositorio aparte para el IPA? | **No.** No era necesario: el proyecto no cambió. |
| ¿Dónde está entonces el entregable? | En **este mismo repositorio**: <https://github.com/aliamas021806-stack/citas_medicas> |
| ¿Hay un `.ipa` enlazado? | **No hay un `.ipa`**, porque la aplicación es Android nativa. El instalable equivalente es el **`.apk`** de la release v6.7. |

> ⚠️ **Si el profesor o el grupo maneja un repositorio del IPA validado en clase**
> (un repositorio aparte con el proyecto iOS original), su enlace debe escribirse aquí:
>
> ```
> Repositorio del IPA validado en clase: ______________________ (por confirmar)
> ```
>
> Para confirmarlo, hay que revisar en la cuenta de GitHub del grupo
> (<https://github.com/aliamas021806-stack>) si existe un repositorio distinto a
> `citas_medicas`, y preguntar a los integrantes si en clase se entregó un proyecto iOS
> en otro repositorio. **Este dato no se puede deducir del repositorio actual**, por eso se
> deja marcado como pendiente en lugar de inventarlo.

---

## 4. Preguntas frecuentes de la revisión

**¿Por qué no hay `.ipa` si el profesor lo pidió?**
Porque la aplicación es Android nativa (Java). El `.ipa` es el paquete de iOS y solo se
genera con Xcode en macOS. El equivalente funcional en Android es el `.apk`, que sí está
entregado y verificado.

**¿El proyecto cambió respecto a lo validado en clase?**
No. Se mantiene el mismo proyecto, el mismo equipo y el mismo repositorio.

**¿Debe el grupo crear un repositorio para el IPA?**
No aplica: esa condición del enunciado es «*si ha cambiado el proyecto*», y no cambió.

**¿Puedo comprobar que el `.apk` funciona?**
Sí, sin instalar nada:

1. Descarga `CitasMedicas-v6.7.apk` de la [release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7)
2. Instálalo en un Android 7.0 o superior
3. Entra con alguna de las cuentas de prueba de [FUNCIONALIDADES.md](FUNCIONALIDADES.md#cuentas-de-prueba)

O compruébalo en el código: el workflow [`.github/workflows/android.yml`](../.github/workflows/android.yml)
compila el APK en cada cambio y lo publica como artefacto descargable.

**¿Y si más adelante se quiere la versión iOS?**
Habría que desarrollar una aplicación nueva en **Swift + SwiftUI**, con su propio
repositorio. No es una conversión automática: es una reimplementación. Este repositorio
solo contiene la versión Android.

---

## 5. Resumen para la entrega

```
Proyecto        : Citas Médicas (gestión de citas médicas)
Plataforma      : Android nativa · Java
Versión         : 6.7 (versionCode 13)
Repositorio     : https://github.com/aliamas021806-stack/citas_medicas
Instalable      : CitasMedicas-v6.7.apk  (equivalente Android del .ipa)
Paquete         : com.tuempresa.citasmedicas
Compatibilidad  : Android 7.0+ (minSdk 24)
Proyecto validado en clase : Sí
El proyecto cambió         : No
Repositorio cambió         : No
Repositorio aparte para IPA: No fue necesario
```

---

## Ver también

- ⚙️ [FUNCIONALIDADES.md](FUNCIONALIDADES.md) — qué hace la aplicación
- 👥 [INTEGRANTES.md](INTEGRANTES.md) — el equipo
- 📖 [FUENTES.md](FUENTES.md) — bibliografía y origen de los datos
- 🧪 [../PROBAR_APP.md](../PROBAR_APP.md) — cómo probar la app paso a paso
