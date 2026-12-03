# 📚 Documentación — Citas Médicas

Carpeta de documentación del proyecto final **Citas Médicas** (aplicación Android nativa).

Este folder reúne, en archivos Markdown, la información que pide la entrega:

| Documento | Contenido |
|---|---|
| **[FUNCIONALIDADES.md](FUNCIONALIDADES.md)** | Qué hace la aplicación: roles, pantallas, flujos y funciones de cada una |
| **[INTEGRANTES.md](INTEGRANTES.md)** | Integrantes del equipo y el rol de cada uno |
| **[FUENTES.md](FUENTES.md)** | Bibliografía, documentación técnica consultada y origen de los datos |
| **[RELACION_IPA.md](RELACION_IPA.md)** | Relación de este proyecto con el IPA validado en clase: por qué en Android no aplica el `.ipa` y cuál es su equivalente (`.apk`), y la revisión del repositorio sobre referencias a iOS |

---

## Datos rápidos del proyecto

| Dato | Valor |
|---|---|
| Nombre de la aplicación | **Citas Médicas** |
| Tipo | Aplicación **Android nativa** (Java) |
| Paquete | `com.tuempresa.citasmedicas` |
| Versión de entrega | **6.7** (`versionCode` 13) |
| Repositorio | <https://github.com/aliamas021806-stack/citas_medicas> |
| APK de la entrega | [Release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7) |
| Compatibilidad | **Android 7.0** en adelante (`minSdk` 24) |
| Arquitectura | **MVVM + Clean Architecture** |
| Backend | **Firebase** (Authentication + Cloud Firestore) por **REST** |
| Pruebas automatizadas | **341** pruebas, todas en verde |

---

## Enlaces rápidos

- 🏠 **README principal** → [../README.md](../README.md)
- 🧪 **Guía para probar la app paso a paso** → [../PROBAR_APP.md](../PROBAR_APP.md)
- 🔥 **Conectar tu propio proyecto de Firebase** → [../CONECTAR_FIREBASE.md](../CONECTAR_FIREBASE.md)
- ⚙️ **Workflow que compila el APK** → [../.github/workflows/android.yml](../.github/workflows/android.yml)

---

## Cómo se obtiene el APK (sin instalar nada)

El repositorio compila el APK automáticamente con **GitHub Actions**. Hay dos caminos:

**Opción 1 — Descarga directa (la más simple)**

1. Entra a la [release v6.7](https://github.com/aliamas021806-stack/citas_medicas/releases/tag/v6.7).
2. Descarga `CitasMedicas-v6.7.apk`.
3. Instálalo en el teléfono (hay que permitir "instalar apps de origen desconocido").

**Opción 2 — Desde el workflow**

1. Entra a la pestaña **Actions** del repositorio.
2. Abre la ejecución más reciente de **Android CI** (marca verde ✅).
3. Baja hasta **Artifacts** y descarga `app-release-apk`.

> El workflow también se puede lanzar a mano con **Run workflow**, y genera además el
> archivo `.aab` (`app-release-aab`) por si se quiere publicar en Google Play.

---

## Estructura de esta carpeta

```
docs/
├── README.md            ← estás aquí (índice)
├── FUNCIONALIDADES.md   ← qué hace la app
├── INTEGRANTES.md       ← quiénes lo hicieron y qué rol tuvieron
├── FUENTES.md           ← de dónde salió la información
└── RELACION_IPA.md      ← relación con el IPA validado en clase
```
