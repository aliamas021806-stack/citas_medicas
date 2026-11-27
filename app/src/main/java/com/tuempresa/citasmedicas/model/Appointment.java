package com.tuempresa.citasmedicas.model;

import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.Objects;

/**
 * Modelo de dominio de una cita médica (independiente de la entidad de Room).
 */
public class Appointment implements Serializable {

    private String id;
    private String doctorId;
    private String doctorName;
    private String specialtyName;
    private String patientName;
    private int patientAge;
    private String date;
    private String time;
    private AppointmentStatus status;
    private String reason;
    private long createdAt;

    /**
     * Id del documento en Firestore, si la cita se llegó a subir.
     * <p>
     * La UI no lo necesita: existe para que el repositorio no duplique el
     * documento en la nube y sepa qué borrar allí.
     */
    private String remoteId;

    /**
     * Id del paciente dueño de la cita.
     * <p>
     * Permite que cada usuario vea sólo sus citas. La UI no lo pinta; el repositorio
     * lo usa para filtrar y para etiquetar el documento en Firestore.
     */
    private String ownerId;

    public Appointment() {
    }

    public Appointment(String id, String doctorId, String doctorName, String specialtyName,
                       String patientName, int patientAge, String date, String time,
                       AppointmentStatus status, String reason, long createdAt) {
        this.id = id;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.specialtyName = specialtyName;
        this.patientName = patientName;
        this.patientAge = patientAge;
        this.date = date;
        this.time = time;
        this.status = status;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getSpecialtyName() { return specialtyName; }
    public void setSpecialtyName(String specialtyName) { this.specialtyName = specialtyName; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    /** Edad del paciente al agendar la cita. */
    public int getPatientAge() { return patientAge; }
    public void setPatientAge(int patientAge) { this.patientAge = patientAge; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getRemoteId() { return remoteId; }
    public void setRemoteId(String remoteId) { this.remoteId = remoteId; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public boolean isCancellable() {
        return status == AppointmentStatus.CONFIRMED || status == AppointmentStatus.PENDING;
    }

    /**
     * ¿Esta cita ya se puede cerrar como atendida (o como inasistencia)?
     * <p>
     * <b>Por qué no basta el estado.</b> Una cita de mañana está {@code Confirmed},
     * igual que la de hoy, así que mirar sólo el estado dejaba marcar como atendida una
     * cita que <b>todavía no ha ocurrido</b>. Eso es lo que se reportó: el médico cerró
     * la consulta del 27 y la recién agendada para el 28 apareció como «Atendida»
     * también, sin haber pasado por consulta.
     * <p>
     * Se permite cerrar lo de <b>hoy o de días anteriores</b> (una cita pendiente de ayer
     * es justo lo que hay que poder resolver) y se bloquea lo de días futuros.
     *
     * @param hoy fecha actual en {@code yyyy-MM-dd}
     */
    public boolean sePuedeCerrarElDia(@Nullable String hoy) {
        AppointmentStatus estado = status != null ? status : AppointmentStatus.CONFIRMED;
        return estado.sePuedeAtenderElDia(date, hoy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Appointment that = (Appointment) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
