package com.tuempresa.citasmedicas.util;

import static org.junit.Assert.assertEquals;

import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas de las dos tarjetas del perfil: <b>«Citas próximas»</b> y <b>«Citas totales»</b>.
 * <p>
 * <b>Lo que se reportó.</b> El perfil de la doctora mostraba <b>0 y 0</b> aunque tuviera
 * una cita confirmada para el día siguiente. El usuario pidió esta lectura concreta:
 * <i>«si hoy estamos 27 y ya no tengo nada, las citas próximas serían las del 28 y las
 * futuras; como de momento tenemos la cita próxima del 28, debería marcar 1. Y citas
 * totales entiendo que es las citas programadas para hoy, que debería marcar 0 porque no
 * hay ninguna, pero si lo hubiera debería indicar 1»</i>.
 * <p>
 * Así que: <b>próximas = días posteriores a hoy</b>, <b>totales = hoy</b>.
 */
public class ContadorDeCitasTest {

    private static final String HOY = "2026-11-27";
    private static final String MANANA = "2026-11-28";
    private static final String PASADO = "2026-11-29";
    private static final String AYER = "2026-11-26";

    // ───────────────────── El caso exacto reportado ─────────────────────

    /**
     * Con los datos reales de la doctora: el 27 cancelada y el 28 confirmada. Al ser hoy
     * el 27, el perfil debe mostrar <b>1 próxima</b> (la del 28) y <b>0 de hoy</b>.
     */
    @Test
    public void conUnaCitaMananaYHoyCanceladaMuestraUnoYCero() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(HOY, AppointmentStatus.CANCELLED));
        citas.add(cita(MANANA, AppointmentStatus.CONFIRMED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals("La cita del 28 es la próxima", 1, r.proximas);
        assertEquals("El 27 está cancelada: hoy no hay ninguna", 0, r.deHoy);
    }

    /** Si hoy sí tuviera una cita pendiente, «totales» debería marcar 1. */
    @Test
    public void unaCitaDeHoyCuentaEnTotales() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(HOY, AppointmentStatus.CONFIRMED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(0, r.proximas);
        assertEquals("La cita de hoy cuenta como total del día", 1, r.deHoy);
    }

    /** Varias futuras: se cuentan todas, no sólo la más cercana. */
    @Test
    public void lasFuturasSeCuentanTodas() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(HOY, AppointmentStatus.CONFIRMED));
        citas.add(cita(MANANA, AppointmentStatus.CONFIRMED));
        citas.add(cita(PASADO, AppointmentStatus.CONFIRMED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(2, r.proximas);
        assertEquals(1, r.deHoy);
    }

    // ───────────────────── Lo que NO se cuenta ─────────────────────

    /** Una cita cancelada de un día futuro no es trabajo por delante. */
    @Test
    public void unaCanceladaFuturaNoCuenta() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(MANANA, AppointmentStatus.CANCELLED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    /** Una cita ya atendida de hoy no es trabajo pendiente del día. */
    @Test
    public void unaAtendidaNoCuentaEnNingunaDeLasDos() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(HOY, AppointmentStatus.ATTENDED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    /**
     * Una cita de un día <b>pasado</b> que quedó sin cerrar no es «próxima» ni de hoy.
     * Puede seguir pendiente para la agenda, pero no infla las tarjetas del perfil.
     */
    @Test
    public void unaPendienteDeAyerNoEsProximaNiDeHoy() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(AYER, AppointmentStatus.CONFIRMED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    // ───────────────────── Casos límite ─────────────────────

    @Test
    public void unaListaVaciaDevuelveCeros() {
        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(new ArrayList<>(), HOY);
        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    @Test
    public void unaListaNulaNoRompeElConteo() {
        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(null, HOY);
        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    /** Una cita sin estado (documento antiguo) se cuenta como pendiente, no se oculta. */
    @Test
    public void unaCitaSinEstadoSeCuentaComoPendiente() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(MANANA, null));

        assertEquals(1, ContadorDeCitas.resumir(citas, HOY).proximas);
    }

    /**
     * Sin fecha no se puede afirmar si es próxima ni de hoy: se omite. Una cifra
     * inventada sería peor que una que falta.
     */
    @Test
    public void unaCitaSinFechaNoSeCuenta() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(null, AppointmentStatus.CONFIRMED));
        citas.add(cita("   ", AppointmentStatus.CONFIRMED));

        ContadorDeCitas.Resumen r = ContadorDeCitas.resumir(citas, HOY);

        assertEquals(0, r.proximas);
        assertEquals(0, r.deHoy);
    }

    /** Una inasistencia de hoy no se ha resuelto todavía: sigue contando como del día. */
    @Test
    public void unaInasistenciaDeHoyCuentaComoDelDia() {
        List<Appointment> citas = new ArrayList<>();
        citas.add(cita(HOY, AppointmentStatus.NO_SHOW));

        assertEquals(1, ContadorDeCitas.resumir(citas, HOY).deHoy);
    }

    /** La fecha de hoy tiene el formato que guardan las citas. */
    @Test
    public void hoyTieneElFormatoDeLasCitas() {
        String hoy = ContadorDeCitas.hoy();
        assertEquals("Debe ser yyyy-MM-dd", 10, hoy.length());
        assertEquals('-', hoy.charAt(4));
        assertEquals('-', hoy.charAt(7));
    }

    private static Appointment cita(String fecha, AppointmentStatus estado) {
        Appointment a = new Appointment();
        a.setDate(fecha);
        a.setTime("16:00");
        a.setPatientName("Sofia Campos");
        a.setStatus(estado);
        return a;
    }
}
