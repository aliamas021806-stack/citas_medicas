package com.tuempresa.citasmedicas.data.firebase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Regresión del fallo reportado en la v6.5: <b>una cita futura se marcaba como
 * atendida</b>.
 * <p>
 * <b>El caso exacto que se reportó.</b> La doctora atiende hoy (27) a una paciente y
 * pulsa «Marcar como atendida». La paciente agenda otra cita para dentro de dos días
 * (el 29). Esa cita nueva aparecía en la agenda como <b>«Atendida»</b>, sin haber
 * ocurrido.
 * <p>
 * <b>La causa.</b> Los dos botones de cierre se mostraban con una condición que sólo
 * miraba el estado ({@code CONFIRMED} es «pendiente», y una cita de mañana también está
 * confirmada), sin comprobar la fecha. Además, una vez cerrada, el histórico sólo
 * filtraba por estado, así que la cita futura se pintaba como atendida.
 * <p>
 * <b>La regla.</b> Sólo se cierra lo que ya ha ocurrido: el mismo día o antes. Es el
 * caso real del consultorio (el médico cierra la consulta al terminarla) y deja abierta
 * la única excepción legítima: una cita de ayer que quedó sin cerrar.
 */
public class CitaFuturaNoSeCierraTest {

    /** Hoy, en el formato que usan las citas. */
    private static final String HOY = "2026-11-27";
    /** La cita que la paciente acaba de agendar: dos días después. */
    private static final String FUTURA = "2026-11-29";
    /** Una cita de ayer que quedó pendiente de cerrar. */
    private static final String AYER = "2026-11-26";
    /** El día siguiente: la segunda cita real de Firestore, para el caso del 27/28. */
    private static final String MANANA = "2026-11-28";

    // ───────────────────── La regla en el modelo ─────────────────────

    @Test
    public void unaCitaConfirmadaDeHoySiSePuedeCerrar() {
        assertTrue("La cita de hoy se cierra al terminar la consulta",
                AppointmentStatus.CONFIRMED.sePuedeAtenderElDia(HOY, HOY));
    }

    @Test
    public void unaCitaConfirmadaDeUnDiaFuturoNoSePuedeCerrar() {
        // Éste es el fallo: la cita del 29 no puede marcarse como atendida el 27.
        assertFalse("No se puede atender una cita que todavía no ha ocurrido",
                AppointmentStatus.CONFIRMED.sePuedeAtenderElDia(FUTURA, HOY));
        assertFalse("Tampoco se puede decir que el paciente no acudió",
                AppointmentStatus.NO_SHOW.sePuedeAtenderElDia(FUTURA, HOY));
    }

    @Test
    public void unaCitaPendienteDeAyerSiSePuedeCerrar() {
        // El único caso fuera de hoy que sí debe permitirse: quedó sin cerrar.
        assertTrue("Una cita de ayer pendiente se tiene que poder cerrar",
                AppointmentStatus.CONFIRMED.sePuedeAtenderElDia(AYER, HOY));
    }

    @Test
    public void unaCitaYaAtendidaNoSeVuelveACerrar() {
        assertFalse(AppointmentStatus.ATTENDED.sePuedeAtenderElDia(HOY, HOY));
    }

    @Test
    public void unaCitaCanceladaNoSePuedeCerrar() {
        assertFalse(AppointmentStatus.CANCELLED.sePuedeAtenderElDia(HOY, HOY));
    }

    @Test
    public void unaFechaIlegibleNoBloqueaAlMedico() {
        // Es preferible dejar cerrar una cita con la fecha mal escrita en la consola
        // que impedir al médico trabajar por un dato corrupto.
        assertTrue(AppointmentStatus.CONFIRMED.sePuedeAtenderElDia("", HOY));
        assertTrue(AppointmentStatus.CONFIRMED.sePuedeAtenderElDia(null, HOY));
        assertTrue(AppointmentStatus.CONFIRMED.sePuedeAtenderElDia(HOY, null));
    }

    // ───────────────────── La regla en el modelo Appointment ─────────────────────

    @Test
    public void elModeloDeLaCitaAplicaLaReglaConSuPropiaFecha() {
        Appointment futura = cita("c-futura", FUTURA, AppointmentStatus.CONFIRMED);
        Appointment deHoy = cita("c-hoy", HOY, AppointmentStatus.CONFIRMED);

        assertFalse("La cita del 29 no se cierra el 27", futura.sePuedeCerrarElDia(HOY));
        assertTrue("La cita del 27 sí se cierra el 27", deHoy.sePuedeCerrarElDia(HOY));
    }

    @Test
    public void unEstadoNuloSeTrataComoConfirmada() {
        Appointment sinEstado = cita("c-nula", FUTURA, null);
        // Sin estado no hay que asumir «atendida»: se trata como pendiente, así que la
        // regla de fecha sigue aplicando y la cita futura queda protegida.
        assertFalse(sinEstado.sePuedeCerrarElDia(HOY));
    }

    // ───────────────────── La agrupación de la agenda ─────────────────────

    /**
     * El caso completo: cita de hoy atendida + cita del 29 (por error) marcada como
     * atendida. Ninguna de las dos debe romper la lógica.
     */
    @Test
    public void unaCitaFuturaCerradaNoApareceEnElHistoricoDelDia() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-27", HOY, AppointmentStatus.ATTENDED));
        // La del 29 quedó «Attended» por el fallo: no es histórico del 27.
        todas.add(cita("c-29", FUTURA, AppointmentStatus.ATTENDED));

        List<Appointment> atendidasDel27 =
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY);

        assertEquals("Sólo la cita del 27 es histórico del 27", 1, atendidasDel27.size());
        assertEquals("c-27", atendidasDel27.get(0).getId());
    }

    /**
     * <b>Y lo que de verdad importa para el usuario:</b> la cita del 29 no se cuela en
     * la agenda del 27.
     * <p>
     * En la v6.5 una cita futura cerrada por error volvía a la lista de pendientes del
     * día que se estaba mirando. Eso arreglaba el estado pero rompía otra cosa: el
     * médico veía el 27 una cita que era del 29. Ahora la regla es una sola y no tiene
     * excepciones: <b>cada cita aparece únicamente en su propio día</b>. La del 29 no
     * aparece el 27, ni como pendiente ni como histórico.
     * <p>
     * El estado corrupto ya no puede crearse (el repositorio rechaza cerrar una cita
     * futura) y el registro que quedó dañado se reparó en Firestore.
     */
    @Test
    public void unaCitaFuturaNoSeCuelaEnLaAgendaDeHoy() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-27", HOY, AppointmentStatus.CONFIRMED));
        todas.add(cita("c-29", FUTURA, AppointmentStatus.CONFIRMED));

        assertEquals("El 27 sólo se ve la cita del 27", 1,
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY).size());
        assertEquals("c-27",
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY).get(0).getId());

        assertEquals("El 29 sólo se ve la cita del 29", 1,
                FirestoreDoctorAgendaRepository.pendientes(todas, FUTURA).size());
        assertEquals("c-29",
                FirestoreDoctorAgendaRepository.pendientes(todas, FUTURA).get(0).getId());
    }

    @Test
    public void laCitaDeHoyAtendidaSiQuedaEnElHistorico() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-27", HOY, AppointmentStatus.ATTENDED));

        List<Appointment> atendidas =
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY);

        assertEquals(1, atendidas.size());
        assertEquals("c-27", atendidas.get(0).getId());
    }

    /**
     * Y lo que no debe cambiar: la cita del 29 sigue pendiente y visible en su día,
     * con el estado intacto. Ésa es la comprobación que el usuario hará en la app.
     */
    @Test
    public void laCitaFuturaSiguePendienteYSeVeEnSuPropioDia() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-29", FUTURA, AppointmentStatus.CONFIRMED));

        assertEquals("El 29 la cita está pendiente", 1,
                FirestoreDoctorAgendaRepository.pendientes(todas, FUTURA).size());
        assertEquals("El 29 la cita se ve en la agenda del día", 1,
                FirestoreDoctorAgendaRepository.deHoy(todas, FUTURA).size());
        assertEquals("El 29 no hay histórico todavía", 0,
                FirestoreDoctorAgendaRepository.atendidas(todas, FUTURA).size());
    }

    // ───────────────────── Utilidades ─────────────────────

    /**
     * <b>El caso exacto reportado en la v6.6</b>, con las dos citas que hay en Firestore.
     * <p>
     * El 27 la cita de Sofia Campos está {@code Cancelled} y el 28 hay otra
     * {@code Confirmed}. Al abrir la agenda del <b>27</b> no debe verse nada: la cita de
     * ese día está cancelada y la del 28 pertenece a otro día. Lo que confundía era
     * precisamente que la del 28 se colaba en el 27.
     */
    @Test
    public void el27CanceladaNoSeVeYEl28SoloApareceEl28() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-27", HOY, AppointmentStatus.CANCELLED));
        todas.add(cita("c-28", MANANA, AppointmentStatus.CONFIRMED));

        // El 27: la cancelada no pide trabajo y la del 28 es de otro día.
        assertTrue("El 27 no debe mostrar la cita cancelada",
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY).isEmpty());
        assertTrue("El 27 no debe mostrar la cita del 28",
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY).isEmpty());
        assertEquals("El 27 sí tiene una cita cancelada que explicar", 1,
                FirestoreDoctorAgendaRepository.canceladas(todas, HOY).size());

        // El 28: su cita pendiente, y nada más.
        assertEquals("El 28 muestra su cita", 1,
                FirestoreDoctorAgendaRepository.pendientes(todas, MANANA).size());
        assertEquals("c-28",
                FirestoreDoctorAgendaRepository.pendientes(todas, MANANA).get(0).getId());
        assertTrue("El 28 no tiene canceladas",
                FirestoreDoctorAgendaRepository.canceladas(todas, MANANA).isEmpty());
        assertTrue("El 28 no arrastra la cancelada del 27",
                FirestoreDoctorAgendaRepository.atendidas(todas, MANANA).isEmpty());
    }

    /** La cancelada de un día no cuenta como histórico del día siguiente. */
    @Test
    public void unaCanceladaNoApareceEnNingunGrupoDeSuDia() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("c-27", HOY, AppointmentStatus.CANCELLED));

        assertTrue(FirestoreDoctorAgendaRepository.pendientes(todas, HOY).isEmpty());
        assertTrue(FirestoreDoctorAgendaRepository.atendidas(todas, HOY).isEmpty());
        // Pero sí se puede contar, para que el día vacío no diga una mentira.
        assertEquals(1, FirestoreDoctorAgendaRepository.canceladas(todas, HOY).size());
    }

    private static Appointment cita(String id, String fecha, AppointmentStatus estado) {
        Appointment a = new Appointment();
        a.setId(id);
        a.setRemoteId(id);
        a.setDate(fecha);
        a.setTime("16:00");
        a.setPatientName("Sofia Campos");
        a.setStatus(estado);
        return a;
    }
}
