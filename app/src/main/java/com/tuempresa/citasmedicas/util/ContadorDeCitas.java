package com.tuempresa.citasmedicas.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Cuenta las citas que se muestran en las dos tarjetas del perfil.
 * <p>
 * <b>Qué significa cada número.</b> Las dos tarjetas existían desde la v6.0 pero nunca
 * se rellenaban: los {@code TextView} se buscaban con {@code findViewById} y no se
 * volvían a tocar, así que el perfil mostraba <b>0 y 0</b> aunque el médico tuviera
 * citas. Ahora:
 * <ul>
 *   <li><b>Citas próximas</b> — las de <i>días posteriores a hoy</i>. Es lo que el
 *       médico quiere saber al abrir el perfil: cuánto trabajo tiene por delante.</li>
 *   <li><b>Citas totales</b> — las <b>de hoy</b>. Es la carga del día que tiene delante.</li>
 * </ul>
 * <p>
 * <b>Por qué «totales» es el día de hoy y no la suma de todo.</b> El nombre se queda
 * corto, pero es el que el usuario ya vio en pantalla y pidió explícitamente:
 * «citas totales entiendo que esto es las citas programadas para hoy, que debería marcar
 * 0 porque no hay ninguna, pero si lo hubiera debería indicar 1». Así que se respeta esa
 * lectura: próximas = futuro, totales = hoy.
 * <p>
 * <b>Qué no se cuenta.</b> Las citas <b>canceladas</b> y las ya <b>atendidas</b> quedan
 * fuera de las dos cifras: una cita cancelada no es trabajo futuro ni del día, y una
 * atendida ya está hecha. Contarlas inflaría las tarjetas con citas sobre las que no hay
 * nada que hacer. Tampoco se cuentan las de días <b>anteriores</b> que quedaron sin
 * cerrar: no son «próximas» ni de hoy.
 * <p>
 * La comparación de fechas es de cadenas, igual que en el resto de la app: en formato
 * {@code yyyy-MM-dd} el orden alfabético es el cronológico y así no hace falta
 * {@code java.time} (que en Android exige API 26, y aquí {@code minSdk} es 24).
 */
public final class ContadorDeCitas {

    /** Las dos cifras que pinta el perfil. */
    public static final class Resumen {
        /** Citas de días posteriores a hoy. */
        public final int proximas;
        /** Citas de hoy. */
        public final int deHoy;

        public Resumen(int proximas, int deHoy) {
            this.proximas = proximas;
            this.deHoy = deHoy;
        }
    }

    private ContadorDeCitas() {
        // Clase de utilidad: no se instancia.
    }

    /** Fecha de hoy en {@code yyyy-MM-dd}, el mismo formato que guardan las citas. */
    @NonNull
    public static String hoy() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /**
     * Cuenta las citas de la lista tomando hoy como referencia.
     *
     * @param citas citas a contar; puede ser {@code null} o vacía
     */
    @NonNull
    public static Resumen resumir(@Nullable List<Appointment> citas) {
        return resumir(citas, hoy());
    }

    /**
     * Cuenta las citas separando las futuras de las de hoy.
     *
     * @param citas citas a contar; puede ser {@code null} o vacía
     * @param hoy   fecha de referencia en {@code yyyy-MM-dd}
     */
    @NonNull
    public static Resumen resumir(@Nullable List<Appointment> citas, @NonNull String hoy) {
        if (citas == null || citas.isEmpty()) {
            return new Resumen(0, 0);
        }
        int proximas = 0;
        int deHoy = 0;
        for (Appointment cita : citas) {
            if (!cuenta(cita)) {
                continue;
            }
            String fecha = cita.getDate() != null ? cita.getDate().trim() : "";
            if (fecha.isEmpty()) {
                // Sin fecha no se puede decir si es próxima ni de hoy. Se omite en lugar
                // de adivinar: una cifra inventada es peor que una que falta.
                continue;
            }
            int comparacion = fecha.compareTo(hoy.trim());
            if (comparacion > 0) {
                proximas++;
            } else if (comparacion == 0) {
                deHoy++;
            }
            // comparacion < 0: día pasado. Ni próxima ni de hoy.
        }
        return new Resumen(proximas, deHoy);
    }

    /**
     * ¿Esta cita se cuenta en alguna de las dos tarjetas?
     * <p>
     * Se excluyen las canceladas y las atendidas. Un estado nulo se trata como
     * confirmada, que es el criterio del resto de la app: un documento sin {@code status}
     * no es una cita cancelada.
     */
    private static boolean cuenta(@Nullable Appointment cita) {
        if (cita == null) {
            return false;
        }
        AppointmentStatus estado = cita.getStatus() != null
                ? cita.getStatus() : AppointmentStatus.CONFIRMED;
        return estado.esPendiente();
    }
}
