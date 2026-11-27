package com.tuempresa.citasmedicas.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.model.Patient;
import com.tuempresa.citasmedicas.model.User;

/**
 * Fusiona el expediente guardado en Firestore con los datos de la sesión
 * <b>sin perder nunca lo que el paciente escribió</b>.
 * <p>
 * <b>El fallo que corrige.</b> Reportado así: «al crear la cuenta se ven los datos, pero
 * al tercer o cuarto intento los datos se pierden, queda {@code fullName} vacío, y en
 * {@code patients} varios atributos quedan en blanco y no coinciden con lo que se
 * ingresó al registrarse».
 * <p>
 * La causa era un guardado defectuoso: una sesión cuyo {@code fullName} venía vacío
 * (porque el login no lo devuelve y en ese momento se derivaba mal) reescribía el
 * documento de {@code patients} <i>entero</i> con vacíos, y en los inicios de sesión
 * siguientes el expediente remoto —ya vacío— sustituía a los datos buenos de la sesión.
 * Un solo guardado malo borraba el nombre para siempre.
 * <p>
 * <b>Reglas de la fusión.</b>
 * <ol>
 *   <li>Si un solo lado tiene el dato, se usa ese. No se «completa» con vacío.</li>
 *   <li>Si ambos lo tienen, gana el servidor: es la fuente de verdad entre dispositivos.</li>
 *   <li>Si ninguno lo tiene, queda vacío (y el perfil lo muestra como «—»).</li>
 * </ol>
 * El resultado de esta clase es lo que hay que <b>guardar</b> y lo que hay que
 * <b>pintar</b>: así lo que se sube nunca es más pobre que lo que ya había.
 */
public final class ExpedienteMerge {

    private ExpedienteMerge() {
        // Clase de utilidades.
    }

    /**
     * Combina el expediente remoto con la sesión.
     *
     * @param remoto expediente de Firestore, o {@code null} si no existe todavía
     * @param sesion datos de la sesión (lo que el paciente escribió al registrarse)
     * @return expediente resultante, con el id del remoto si lo había
     */
    @NonNull
    public static Patient fusionar(@Nullable Patient remoto, @Nullable User sesion) {
        Patient salida = new Patient();

        if (remoto != null) {
            salida.setId(remoto.getId());
            salida.setCreatedAt(remoto.getCreatedAt());
        }
        if (sesion == null) {
            // Sin sesión no hay nada con lo que fusionar: se devuelve el remoto tal cual.
            return remoto != null ? remoto : salida;
        }

        // ── fullName ──
        String nombreSesion = sesion.getFullName();
        if (remoto != null && remoto.tieneCampo("fullName")) {
            salida.setFullName(remoto.getFullName());
        } else if (!isBlank(nombreSesion)) {
            salida.setFullName(nombreSesion);
        } else {
            salida.setFullName(remoto != null ? remoto.getFullName() : "");
        }

        // ── email: el de la sesión manda (es con el que se autenticó) ──
        salida.setEmail(!isBlank(sesion.getEmail())
                ? sesion.getEmail()
                : (remoto != null ? remoto.getEmail() : ""));

        // ── age ──
        if (remoto != null && remoto.tieneCampo("age")) {
            salida.setAge(remoto.getAge());
        } else if (sesion.getAge() > 0) {
            salida.setAge(sesion.getAge());
        } else {
            salida.setAge(remoto != null ? remoto.getAge() : 0);
        }

        // ── phone ──
        if (remoto != null && remoto.tieneCampo("phone")) {
            salida.setPhone(remoto.getPhone());
        } else {
            salida.setPhone(!isBlank(sesion.getPhone())
                    ? sesion.getPhone()
                    : (remoto != null ? remoto.getPhone() : ""));
        }

        // ── campos clínicos ──
        // Ojo: el registro SÍ los trae en la sesión (el paciente los escribe en el
        // formulario), aunque el login no. Por eso se fusionan igual que el resto: si el
        // documento remoto quedó vacío, se recuperan de la sesión.
        salida.setBloodType(elegir(remoto != null && remoto.tieneCampo("bloodType"),
                remoto != null ? remoto.getBloodType() : null, sesion.getBloodType()));
        salida.setInsurance(elegir(remoto != null && remoto.tieneCampo("insurance"),
                remoto != null ? remoto.getInsurance() : null, sesion.getInsurance()));
        salida.setAllergies(elegir(remoto != null && remoto.tieneCampo("allergies"),
                remoto != null ? remoto.getAllergies() : null, sesion.getAllergies()));

        // ── el resto de campos del expediente (los que no edita la app) ──
        if (remoto != null) {
            salida.setGender(remoto.getGender());
            salida.setAddress(remoto.getAddress());
            salida.setChronicConditions(remoto.getChronicConditions());
            salida.setHeightCm(remoto.getHeightCm());
            salida.setWeightKg(remoto.getWeightKg());
            salida.setEmergencyContact(remoto.getEmergencyContact());
            salida.setCreatedAt(remoto.getCreatedAt());
        }
        return salida;
    }

    /**
     * ¿Hay que escribir el expediente en Firestore?
     * <p>
     * Sólo cuando el resultado aporta algo que el documento remoto no tenía. Si el
     * remoto ya es igual de completo, no se escribe: así un inicio de sesión normal no
     * genera una escritura (ni puede degradar el documento por accidente).
     */
    public static boolean hayQueGuardar(@Nullable Patient remoto, @NonNull Patient fusionado) {
        if (remoto == null) {
            // No había expediente: se crea, pero sólo si tiene contenido útil. Un
            // paciente sin nombre no gana nada con un documento vacío en la nube.
            return !isBlank(fusionado.getFullName());
        }
        if (isBlank(fusionado.getFullName()) && !isBlank(remoto.getFullName())) {
            // Salvaguarda: nunca se guarda un nombre vacío sobre uno que existía.
            return false;
        }
        if (!isBlank(fusionado.getFullName()) && isBlank(remoto.getFullName())) {
            return true;   // repara un documento que quedó con el nombre vacío
        }
        if (fusionado.getAge() > 0 && remoto.getAge() != fusionado.getAge()) {
            return true;   // la edad de la sesión es mejor que la que había
        }
        if (!isBlank(fusionado.getPhone()) && isBlank(remoto.getPhone())) {
            return true;   // repara un teléfono perdido
        }
        // Los campos clínicos también se reparan: si el documento los perdió y la sesión
        // los conserva (el registro sí los envía), hay que volver a escribirlos.
        if (!isBlank(fusionado.getBloodType()) && isBlank(remoto.getBloodType())) {
            return true;
        }
        if (!isBlank(fusionado.getInsurance()) && isBlank(remoto.getInsurance())) {
            return true;
        }
        if (!isBlank(fusionado.getAllergies()) && isBlank(remoto.getAllergies())) {
            return true;
        }
        return false;
    }

    /**
     * Elige entre el valor del servidor y el de la sesión.
     * <p>
     * Regla única de toda la fusión: un dato que existe nunca se sustituye por uno
     * vacío. Si el servidor lo tiene, manda (es la fuente de verdad entre dispositivos);
     * si no, se usa el de la sesión para no dejarlo en blanco.
     *
     * @param remotoTiene {@code true} si el documento remoto traía el campo con valor
     */
    @NonNull
    private static String elegir(boolean remotoTiene, @Nullable String remoto,
                                 @Nullable String sesion) {
        if (remotoTiene && !isBlank(remoto)) {
            return remoto;
        }
        if (!isBlank(sesion)) {
            return sesion;
        }
        return remoto != null ? remoto : "";
    }

    private static boolean isBlank(@Nullable String s) {
        return s == null || s.trim().isEmpty();
    }
}
