package com.tuempresa.citasmedicas.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Traduce documentos de la colección {@code appointments} de Firestore al modelo de
 * dominio {@link Appointment}.
 * <p>
 * <b>Por qué una clase aparte y no un método más en {@link FirestoreMapper}.</b>
 * {@code FirestoreMapper} traduce el <i>catálogo</i> (doctores, especialidades,
 * pacientes). Las citas se leen en el sentido inverso al habitual (de la nube al
 * móvil) y sólo lo hace la agenda del médico, así que se mantienen separadas para no
 * mezclar responsabilidades: si mañana cambia el esquema de una cita, se toca aquí.
 * <p>
 * <b>Tolerancia a nulos.</b> Firestore omite los campos vacíos y los documentos
 * antiguos pueden no tener {@code ownerId}. Cada lectura usa un valor de reserva
 * explícito: un documento incompleto no debe provocar un {@code NullPointerException}
 * en la pantalla.
 */
public final class FirestoreAppointmentMapper {

    private FirestoreAppointmentMapper() {
        // Clase de utilidades: no se instancia.
    }

    /**
     * Convierte un documento de Firestore en una cita de dominio.
     *
     * @return la cita, o {@code null} si el documento es nulo
     */
    @Nullable
    public static Appointment toAppointment(@Nullable FirestoreApi.FirestoreDocument doc) {
        if (doc == null) {
            return null;
        }
        Map<String, FirestoreApi.Value> f = doc.fields;

        Appointment a = new Appointment();
        // El id que ve la UI es el del documento remoto: no colisiona con los ids
        // locales de Room (que son numéricos) y permite abrir la cita después.
        a.setId(FirestoreMapper.documentId(doc));
        a.setRemoteId(FirestoreMapper.documentId(doc));
        a.setDoctorId(FirestoreMapper.text(f, "doctorId", ""));
        a.setDoctorName(FirestoreMapper.text(f, "doctorName", ""));
        a.setSpecialtyName(FirestoreMapper.text(f, "specialtyName", ""));
        a.setPatientName(FirestoreMapper.text(f, "patientName", ""));
        a.setPatientAge((int) FirestoreMapper.number(f, "patientAge", 0d));
        a.setDate(fecha(f));
        a.setTime(FirestoreMapper.text(f, "time", ""));
        a.setStatus(AppointmentStatus.fromValue(FirestoreMapper.text(f, "status", "Confirmed")));
        a.setReason(FirestoreMapper.text(f, "reason", ""));
        a.setCreatedAt((long) FirestoreMapper.number(f, "createdAt", 0d));
        a.setOwnerId(FirestoreMapper.text(f, "ownerId", ""));
        return a;
    }

    /** Convierte una lista de documentos, descartando los que no se puedan leer. */
    @NonNull
    public static List<Appointment> toAppointments(
            @Nullable List<FirestoreApi.FirestoreDocument> docs) {
        List<Appointment> out = new ArrayList<>();
        if (docs != null) {
            for (FirestoreApi.FirestoreDocument doc : docs) {
                Appointment a = toAppointment(doc);
                if (a != null) {
                    out.add(a);
                }
            }
        }
        return out;
    }

    // ───────────────────────── Lectura de la fecha ─────────────────────────

    /**
     * Lee la fecha de la cita y la normaliza a {@code yyyy-MM-dd}.
     * <p>
     * <b>Por qué no basta un {@code text(...)}.</b> La app filtra el día comparando
     * cadenas ({@code hoy.equals(cita.getDate())}). Si el documento trae la fecha en
     * otro formato —un {@code timestampValue} escrito desde la consola, un
     * {@code 2026-11-27T00:00:00} de una importación, o los milisegundos de un cliente
     * anterior— la comparación nunca coincide y el médico ve «no tienes citas este día»
     * aunque su cita exista. Ese fue el reporte: la cita de la doctora Carmen está en
     * {@code appointments} pero su agenda decía que no tenía ninguna.
     * <p>
     * Se aceptan, en este orden:
     * <ol>
     *   <li>{@code date} como texto {@code yyyy-MM-dd} (el caso normal).</li>
     *   <li>{@code date} como texto con hora ({@code 2026-11-27T16:00:00…}): se corta.</li>
     *   <li>{@code date} como marca de tiempo ISO de Firestore.</li>
     *   <li>{@code date} como número de milisegundos desde 1970.</li>
     * </ol>
     * Si no hay {@code date} utilizable se prueban {@code dateISO} y {@code fecha}, que
     * son los nombres alternativos que han aparecido en documentos escritos a mano.
     */
    @NonNull
    static String fecha(@Nullable Map<String, FirestoreApi.Value> f) {
        if (f == null) {
            return "";
        }
        for (String clave : new String[]{"date", "dateISO", "fecha", "day"}) {
            String crudo = FirestoreMapper.text(f, clave, "");
            String normalizada = normalizarFecha(crudo);
            if (!normalizada.isEmpty()) {
                return normalizada;
            }
        }
        return "";
    }

    /**
     * Normaliza una fecha a {@code yyyy-MM-dd}.
     * <p>
     * Es {@code public} y sin dependencias de Android para poder probarla sin emulador:
     * el fallo que corrige (una fecha en otro formato que no coincide con el filtro del
     * día) sólo se detecta con pruebas.
     *
     * @return la fecha normalizada, o cadena vacía si no se puede interpretar
     */
    @NonNull
    public static String normalizarFecha(@Nullable String crudo) {
        if (crudo == null) {
            return "";
        }
        String s = crudo.trim();
        if (s.isEmpty()) {
            return "";
        }

        // 1) Primeros 10 caracteres con forma yyyy-MM-dd.
        if (s.length() >= 10 && esFechaISO(s.substring(0, 10))) {
            return s.substring(0, 10);
        }

        // 2) Sólo dígitos: milisegundos (13) o segundos (10) desde 1970.
        if (s.matches("\\d{10}|\\d{13}")) {
            long valor = Long.parseLong(s);
            long millis = s.length() == 13 ? valor : valor * 1000L;
            java.util.Calendar cal = java.util.Calendar.getInstance(
                    java.util.TimeZone.getTimeZone("UTC"));
            cal.setTimeInMillis(millis);
            return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH) + 1,
                    cal.get(java.util.Calendar.DAY_OF_MONTH));
        }

        // 3) Último recurso: dd/MM/yyyy, que es como se escribe a mano en España.
        String[] partes = s.split("[/.-]");
        if (partes.length == 3) {
            try {
                int dia = Integer.parseInt(partes[0].trim());
                int mes = Integer.parseInt(partes[1].trim());
                int anio = Integer.parseInt(partes[2].trim().substring(0,
                        Math.min(4, partes[2].trim().length())));
                if (anio < 100) {
                    anio += 2000;
                }
                if (mes >= 1 && mes <= 12 && dia >= 1 && dia <= 31 && anio >= 1970) {
                    return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                            anio, mes, dia);
                }
            } catch (RuntimeException ignored) {
                return "";
            }
        }
        return "";
    }

    /** ¿El texto tiene forma {@code yyyy-MM-dd} con valores plausibles? */
    private static boolean esFechaISO(@NonNull String s) {
        if (!s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }
        try {
            int mes = Integer.parseInt(s.substring(5, 7));
            int dia = Integer.parseInt(s.substring(8, 10));
            int anio = Integer.parseInt(s.substring(0, 4));
            return mes >= 1 && mes <= 12 && dia >= 1 && dia <= 31 && anio >= 1970;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
