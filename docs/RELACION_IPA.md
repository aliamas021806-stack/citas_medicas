# 📱 Relación del proyecto final con el IPA

**Proyecto:** Citas Médicas — aplicación **Android nativa** de gestión de citas médicas
**Versión entregada:** 6.7
**Repositorio:** <https://github.com/aliamas021806-stack/citas_medicas>

---

## Conclusión

| Pregunta | Respuesta |
|---|---|
| ¿Hay una aplicación iOS (un `.ipa`) en este proyecto? | **No.** La aplicación es **Android nativa**, escrita en Java. |
| ¿Se puede generar un `.ipa` desde este repositorio? | **No.** El `.ipa` solo lo produce Xcode en macOS. |
| ¿El proyecto cambió respecto a lo validado en clase? | **No.** Es el mismo proyecto, con el mismo alcance y el mismo equipo. |
| ¿Debe el grupo crear un repositorio aparte para el IPA? | **No aplica.** Esa condición es «*si ha cambiado el proyecto*», y no cambió. |
| ¿El entregable instalable dónde está? | En la **[release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7)**: el **`.apk`** y el `.aab`. |

**En una frase:** este proyecto se desarrolló **siempre en Android**, así que el `.ipa` de
iOS **no aplica**; su equivalente exacto y descargable en este repositorio es el **`.apk`**,
que está publicado, firmado y verificado.

---

## 1. Por qué en este proyecto no hay `.ipa`

El `.ipa` es el **formato de paquete de las aplicaciones de iOS**. Para generarlo hace falta
un entorno Apple completo:

| Requisito para un `.ipa` | ¿Está disponible en este proyecto? |
|---|---|
| Código escrito en **Swift** u **Objective-C** | ❌ El proyecto es **Java** |
| Compilación con **Xcode** | ❌ Xcode solo existe en **macOS** |
| **Certificado de desarrollador de Apple** (de pago) | ❌ No se dispone de él |
| **Provisioning profile** de Apple | ❌ No se dispone de él |
| Cuenta de **Apple Developer Program** | ❌ No se dispone de ella |

Por eso, un proyecto Android **no puede** producir un `.ipa`, del mismo modo que un proyecto
iOS no puede producir un `.apk`. No es una limitación del grupo: son **dos plataformas
distintas**, con lenguajes, compiladores, sistemas de firma y tiendas diferentes.

### La equivalencia entre formatos

| Android (este proyecto) | iOS (equivalente) | Para qué sirve |
|---|---|---|
| **`.apk`** | **`.ipa`** | **El archivo que se instala en el teléfono** |
| `.aab` (Android App Bundle) | *Archive* de Xcode | El formato de publicación en la tienda |

> **Donde el enunciado pide un `.ipa`, este proyecto entrega un `.apk`.** Es el mismo
> concepto: el binario instalable de la aplicación.

---

## 2. Dónde está el archivo instalable

El equivalente Android del `.ipa` está publicado y disponible sin necesidad de cuenta:

| Archivo | Qué es | Dónde |
|---|---|---|
| **`CitasMedicas-v6.7.apk`** | **El instalable** (5.5 MB) | [Release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) · [enlace directo](https://github.com/aliamas021806-stack/citas_medicas/releases/download/v6.7/CitasMedicas-v6.7.apk) |
| `CitasMedicas-v6.7.aab` | Para publicar en Google Play (4.9 MB) | [Release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) |
| `app-release-apk` | APK generado por el workflow | Pestaña **Actions** → ejecución verde → *Artifacts* |

**Verificación del archivo:**

```
Archivo     : CitasMedicas-v6.7.apk
Bytes       : 5 752 198  (5.5 MB)
SHA-256     : a3217292dd6b4f7a178d32445bad3813fe6d3d68452dca2b1feee071fc66d584
Firma       : v1 + v2 + v3 (keystore de release)
Paquete     : com.tuempresa.citasmedicas
Versión     : 6.7 (versionCode 13)
Compatibl.  : Android 7.0+ (minSdk 24)
```

---

## 3. Relación con lo validado en clase

### 3.1 Qué se validó y qué se entrega

| Aspecto | Estado |
|---|---|
| Proyecto presentado en clase | Citas Médicas — gestión de citas con roles de paciente, médico y administrador |
| Alcance entregado | **El mismo**, sin recortes ni funciones eliminadas |
| Equipo | **El mismo** (ver [INTEGRANTES.md](INTEGRANTES.md)) |
| Repositorio | **El mismo**, sin migraciones ni repositorios paralelos |
| Cambio de proyecto | **Ninguno** |

### 3.2 Qué se hizo desde la validación

El proyecto no cambió de alcance, pero sí recibió correcciones y mejoras técnicas hasta la
versión que se entrega:

| Versión | Aporte |
|---|---|
| v1.0 – v1.1 | Base: catálogo de especialidades y médicos, navegación |
| v2.0 – v3.0 | Reserva de citas y listado de «Mis Citas» |
| v4.0 | Persistencia local con Room (funcionamiento sin conexión) |
| v5.0 | Arquitectura MVVM + Clean Architecture definitiva |
| v6.0 – v6.1 | Conexión real a Firebase (Authentication y Firestore por REST) |
| v6.2 | Roles de médico y administrador; reglas de seguridad de Firestore |
| v6.3 – v6.7 | Portal del médico, vinculación de ficha, edición de perfil, agenda por día, documentación `docs/` |

Esto **no es un cambio de proyecto**: es el mismo aplicativo en su versión final. El
historial completo está en [Releases](https://github.com/aliamas021806-stack/citas_medicas/releases).

---

## 4. Revisión del repositorio: ¿hay algo relacionado con iOS?

Se revisó **todos los archivos del repositorio** buscando referencias a iOS, Swift, Xcode,
CocoaPods o iPhone. Esto es lo que hay:

### 4.1 Resultado

| Búsqueda | Resultado |
|---|---|
| Código Swift u Objective-C | **No hay** |
| Proyecto de Xcode (`.xcodeproj`, `Podfile`) | **No hay** |
| Archivo `.ipa` | **No hay** |
| Configuración de firma de Apple | **No hay** |
| Dependencias de iOS en `build.gradle` | **No hay** |

### 4.2 La única mención a iOS en todo el repositorio

Existe **una sola** mención, y es un **comentario de código** en el script de ayuda
`tools/configurar_firebase.py`, línea 47:

```python
# El bloque "client" puede tener varias apps (android/ios/web).
```

**Qué significa:** es una nota sobre el **formato del archivo `google-services.json`** de
Firebase. Ese archivo puede contener la configuración de varias aplicaciones del mismo
proyecto de Firebase —una de Android, otra de iOS y otra web— porque Firebase administra
todas las plataformas en un mismo proyecto. El script solo avisa de que ese bloque puede
traer más de una entrada.

**Qué NO significa:** no es una aplicación iOS, no es un `.ipa`, no es código Swift. Es solo
una advertencia sobre cómo está estructurado un archivo de configuración de Firebase.

**Fuente:** estructura del archivo `google-services.json`
<https://firebase.google.com/docs/android/setup#config-file>

---

## 5. Preguntas frecuentes

**¿Por qué no hay `.ipa` si el profesor lo pidió?**
Porque la aplicación es Android nativa (Java). El `.ipa` es el paquete de iOS y solo se
genera con Xcode en macOS. El equivalente funcional en Android es el `.apk`, que sí está
entregado, publicado y verificado.

**¿El proyecto cambió respecto a lo validado en clase?**
No. Es el mismo proyecto, el mismo equipo y el mismo repositorio. Solo se le añadieron
correcciones y mejoras hasta la versión 6.7, y la carpeta de documentación `docs/`.

**¿El grupo debe crear un repositorio para el IPA?**
No aplica. Esa condición del enunciado es «*si ha cambiado el proyecto*», y el proyecto no
cambió.

**¿Se puede comprobar que el `.apk` funciona?**
Sí, sin instalar nada en el equipo:

1. Descargar `CitasMedicas-v6.7.apk` de la [release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7).
2. Instalarlo en un Android 7.0 o superior.
3. Entrar con alguna de las cuentas de prueba de
   [FUNCIONALIDADES.md](FUNCIONALIDADES.md#cuentas-de-prueba).

También se puede comprobar en el código: el workflow
[`.github/workflows/android.yml`](../.github/workflows/android.yml) compila el APK en cada
cambio y lo publica como artefacto descargable.

**¿Y si se quisiera la versión iOS?**
Habría que desarrollar una **aplicación nueva** en Swift + SwiftUI, con su propio
repositorio, su propio equipo de trabajo y una cuenta de Apple Developer. No es una
conversión automática: es una reimplementación completa. Este repositorio contiene solo la
versión Android, que es la que se definió y se validó.

---

## 6. Resumen para la entrega

```
Proyecto                    : Citas Médicas (gestión de citas médicas)
Plataforma                  : Android nativa · Java
Versión                     : 6.7 (versionCode 13)
Repositorio                 : https://github.com/aliamas021806-stack/citas_medicas
Instalable (.apk)           : CitasMedicas-v6.7.apk
Instalable (.aab)           : CitasMedicas-v6.7.aab
Paquete                     : com.tuempresa.citasmedicas
Compatibilidad              : Android 7.0+ (minSdk 24)
Proyecto validado en clase  : Sí
El proyecto cambió          : No
El repositorio cambió       : No
Repositorio aparte para IPA : No fue necesario
Aplicación iOS en el repo   : No existe, y no aplica
```

---

## Ver también

- ⚙️ [FUNCIONALIDADES.md](FUNCIONALIDADES.md) — qué hace la aplicación
- 👥 [INTEGRANTES.md](INTEGRANTES.md) — el equipo y sus roles
- 📖 [FUENTES.md](FUENTES.md) — bibliografía y origen de los datos
- 🧪 [../PROBAR_APP.md](../PROBAR_APP.md) — cómo probar la app paso a paso
- 🏠 [README.md](README.md) — índice de la documentación
