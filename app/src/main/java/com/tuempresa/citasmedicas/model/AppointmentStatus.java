package com.tuempresa.citasmedicas.model;

import androidx.annotation.Nullable;

/**
 * Estado de una cita médica.
 * <p>
 * <b>La distinción que importa en el portal del médico.</b> Una cita pendiente y
 * una ya atendida no se mezclan: el médico necesita ver de un golpe lo que le queda
 * por atender, y aparte el histórico. Por eso {@link #esPendiente()} agrupa
 * {@link #CONFIRMED}, {@link #PENDING} y {@link #NO_SHOW} (falta por resolver), y
 * {@link #esAtendida()} sólo {@link #ATTENDED}.
 * <p>
 * {@link #CANCELLED} no cuenta en ninguno de los dos grupos: se excluye de la agenda
 * igual que se hacía antes, porque una cita cancelada no requiere trabajo.
 */
public enum AppointmentStatus {
    /** Reservada y aún por atender. */
    CONFIRMED("Confirmed"),
    /** Reservada, esperando confirmación explícita. */
    PENDING("Pending"),
    /** Cancelada (por el paciente o por el consultorio). */
    CANCELLED("Cancelled"),
    /** El paciente acudió: la consulta se dio por terminada. */
    ATTENDED("Attended"),
    /** El paciente no acudió. Cuenta como pendiente de resolver, no como atendida. */
    NO_SHOW("NoShow");

    private final String value;

    AppointmentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * ¿Falta por atender?
     * <p>
     * {@link #NO_SHOW} cuenta como pendiente a propósito: el médico todavía tiene que
     * decidir qué hacer con ella (reprogramar, cerrar el hueco), así que sacarla de la
     * lista principal la escondería justo cuando más falta hace verla.
     */
    public boolean esPendiente() {
        return this == CONFIRMED || this == PENDING || this == NO_SHOW;
    }

    /** ¿La consulta ya se ha dado por atendida? */
    public boolean esAtendida() {
        return this == ATTENDED;
    }

    /**
     * ¿Se puede marcar como atendida desde la agenda?
     * <p>
     * <b>Ojo: esto sólo mira el estado.</b> Para decidir si el botón debe aparecer hay
     * que usar además {@link #sePuedeAtenderElDia(String, String)}, porque una cita
     * pendiente de <i>mañana</i> también está {@code CONFIRMED} y no se puede atender
     * todavía. Ver el fallo descrito en {@code sePuedeAtenderElDia}.
     */
    public boolean sePuedeAtender() {
        return esPendiente();
    }

    /**
     * ¿Se puede marcar esta cita como atendida <b>hoy</b>?
     * <p>
     * <b>El fallo que corrige.</b> Antes bastaba con que el estado fuera pendiente, así
     * que la agenda ofrecía «Marcar como atendida» también en las citas de días
     * futuros. El médico tocaba el botón en la cita de mañana y esa cita quedaba
     * {@code Attended} <b>antes de ocurrir</b>: al llegar el día aparecía en el histórico
     * como si ya se hubiera atendido, y el paciente quedaba marcado como atendido sin
     * haber ido. Lo mismo pasaba al pulsar «El paciente no acudió» en una cita futura,
     * que además es imposible de saber por adelantado.
     * <p>
     * <b>Requisito.</b> Es una operación sobre el pasado inmediato: sólo tiene sentido
     * el mismo día de la cita (el médico la cierra al terminarla). Una cita de un día
     * anterior sigue pendiente porque se quedó sin cerrar, así que también se permite:
     * es justo el caso que hay que poder resolver.
     *
     * @param fechaCita fecha de la cita en {@code yyyy-MM-dd}
     * @param hoy       fecha actual en {@code yyyy-MM-dd}
     * @return {@code true} si el estado lo permite y la fecha no es futura
     */
    public boolean sePuedeAtenderElDia(@Nullable String fechaCita, @Nullable String hoy) {
        if (!sePuedeAtender()) {
            return false;
        }
        return esHoyOAntes(fechaCita, hoy);
    }

    /**
     * ¿La fecha es hoy o anterior?
     * <p>
     * Se comparan cadenas porque con el formato ISO {@code yyyy-MM-dd} el orden
     * alfabético <b>es</b> el cronológico, y así no hace falta {@code java.time}
     * (que en Android exige API 26 y aquí {@code minSdk} es 24). Una fecha vacía o con
     * otro formato no se considera futura: es preferible permitir cerrar una cita con
     * la fecha ilegible que bloquear al médico por un dato mal escrito en la consola.
     *
     * @return {@code false} sólo si la fecha es <b>posterior</b> a hoy
     */
    public static boolean esHoyOAntes(@Nullable String fechaCita, @Nullable String hoy) {
        if (fechaCita == null || fechaCita.trim().isEmpty()) {
            return true;
        }
        if (hoy == null || hoy.trim().isEmpty()) {
            return true;
        }
        return fechaCita.trim().compareTo(hoy.trim()) <= 0;
    }

    /**
     * Convierte el texto guardado al estado correspondiente.
     * <p>
     * Acepta tanto el valor de Firestore ({@code "Attended"}, {@code "NoShow"}) como el
     * nombre del enum, y también las variantes con guion bajo o espacio
     * ({@code "no_show"}, {@code "No Show"}) para no depender de cómo se escriba el
     * dato a mano en la consola. Cualquier valor desconocido cae en {@link #CONFIRMED},
     * que es el estado neutro: una cita no se considera atendida por accidente.
     */
    public static AppointmentStatus fromValue(String value) {
        if (value == null) {
            return CONFIRMED;
        }
        String normalizado = value.trim().replace("_", "").replace(" ", "");
        for (AppointmentStatus s : values()) {
            if (s.value.equalsIgnoreCase(value)
                    || s.name().equalsIgnoreCase(normalizado)
                    || s.value.replace(" ", "").equalsIgnoreCase(normalizado)) {
                return s;
            }
        }
        return CONFIRMED;
    }
}
