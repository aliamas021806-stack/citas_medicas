package com.tuempresa.citasmedicas.data.firebase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;
import com.tuempresa.citasmedicas.model.Doctor;
import com.tuempresa.citasmedicas.model.UserRole;
import com.tuempresa.citasmedicas.viewmodel.AdminDoctoresViewModel;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Pruebas de la <b>agenda por prioridad</b> y de los estados nuevos.
 * <p>
 * El problema que motivó este trabajo, tal como lo describió el usuario: «al entrar como
 * médico me dice que no tengo citas, pero ya registré una para hoy a las 12; y quiero ver
 * las pendientes por atender y aparte las ya atendidas, dando prioridad a las que faltan».
 * <p>
 * Aquí se fija el comportamiento esperado sin depender de la red ni de Android:
 * <ul>
 *   <li>Una cita <b>pendiente</b> y una <b>atendida</b> caen en grupos distintos, nunca
 *       mezcladas.</li>
 *   <li>Las pendientes van <b>por hora ascendente</b>: la siguiente consulta primero.</li>
 *   <li>Una cita de <b>otro día</b> no aparece en el grupo de atendidas del día
 *       consultado, pero sí se avisa si quedó pendiente.</li>
 *   <li>Una cita <b>cancelada</b> no cuenta en ninguno de los dos grupos.</li>
 *   <li>Los estados nuevos se leen de Firestore con tolerancia a las distintas formas de
 *       escribirlos a mano en la consola.</li>
 * </ul>
 */
public class AgendaPrioridadTest {

    private static final String HOY = "2026-11-26";

    /**
     * <b>El fallo del administrador degradado a paciente.</b>
     * <p>
     * Síntoma reportado: «cada vez que ingreso con mi cuenta de administrador me
     * registra como paciente». La causa era que la app trataba un error de permisos
     * (403) igual que un «no existe tu perfil» (404), y al «crear» el perfil escribía
     * {@code role: "patient"} encima del documento del admin.
     * <p>
     * La corrección tiene dos mitades y aquí se fijan las dos:
     * <ol>
     *   <li>Un rol ya guardado como {@code admin} se respeta tal cual y no se degrada.</li>
     *   <li>Un rol desconocido (perfil ilegible) cae en {@code patient}, que es el
     *       permiso mínimo, pero <b>sin</b> reescribir nada en Firestore.</li>
     * </ol>
     */
    @Test
    public void elRolDeAdminNuncaSeDegradaAlIniciarSesion() {
        assertEquals(UserRole.ADMIN, UserRole.fromValue("admin"));
        // La comparación no depende de mayúsculas ni espacios: el valor lo escribe a
        // mano el administrador en la consola de Firebase.
        assertEquals(UserRole.ADMIN, UserRole.fromValue("  ADMIN  "));
        assertTrue(UserRole.fromValue("admin").isAdmin());
        assertFalse(UserRole.fromValue("admin").isDoctor());
    }

    /**
     * Un valor ilegible o vacío cae en paciente, que es el permiso mínimo.
     * <p>
     * Es la mitad «segura» de la corrección: si no se pudo leer el perfil, se entra con
     * lo mínimo en lugar de inventar un rol alto. Lo importante es que ese {@code patient}
     * es sólo el rol <i>en memoria</i>; ya no se escribe en Firestore, así que no puede
     * pisar el {@code admin} del servidor.
     */
    @Test
    public void unPerfilIlegibleCaeEnElPermisoMinimoSinInventarRoles() {
        assertEquals(UserRole.PATIENT, UserRole.fromValue(null));
        assertEquals(UserRole.PATIENT, UserRole.fromValue(""));
        assertEquals(UserRole.PATIENT, UserRole.fromValue("administrador"));
        assertEquals(UserRole.PATIENT, UserRole.fromValue("root"));
        assertFalse(UserRole.fromValue(null).isAdmin());
        assertFalse(UserRole.fromValue(null).isDoctor());
    }

    /**
     * <b>La especialidad tiene que ser la del catálogo.</b>
     * <p>
     * Síntoma reportado: «en especialidad no se agrega cuando yo agrego un médico». La
     * causa era que se derivaba el id del texto libre: escribir «podologia» guardaba
     * {@code specialtyId: "podologia"}, que no existe en {@code specialties}, así que el
     * médico nunca aparecía al filtrar por su especialidad.
     * <p>
     * Aquí se fija que la normalización siga siendo correcta (es el respaldo cuando no
     * hay catálogo) y que los acentos no dejen guiones sueltos.
     */
    @Test
    public void laEspecialidadDerivadaNoDejaRestosDeAcentos() {
        assertEquals("cardiologia", AdminDoctoresViewModel.especialidadIdDesde("Cardiología"));
        assertEquals("pediatria", AdminDoctoresViewModel.especialidadIdDesde("Pediatría"));
        assertEquals("medicina_general",
                AdminDoctoresViewModel.especialidadIdDesde("Medicina General"));
        assertEquals("general", AdminDoctoresViewModel.especialidadIdDesde("   "));
    }
    private static final String AYER = "2026-11-25";
    /** El día siguiente a {@link #HOY}: una cita que todavía no toca. */
    private static final String MANANA = "2026-11-27";

    /** Cita mínima para las pruebas. */
    private static Appointment cita(String id, String fecha, String hora,
                                    AppointmentStatus estado) {
        Appointment a = new Appointment();
        a.setId(id);
        a.setDate(fecha);
        a.setTime(hora);
        a.setStatus(estado);
        a.setDoctorId("doc_ana");
        a.setPatientName("Paciente " + id);
        return a;
    }

    // ───────────────────── 1. Estados nuevos ─────────────────────

    /**
     * {@code ATTENDED} y {@code NO_SHOW} son estados nuevos de esta versión: sin ellos no
     * hay forma de distinguir lo ya atendido de lo que falta, que es justo lo que se
     * pedía.
     */
    @Test
    public void losEstadosNuevosExistenYSeLeenDeFirestore() {
        assertEquals(AppointmentStatus.ATTENDED, AppointmentStatus.fromValue("Attended"));
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("NoShow"));
    }

    /**
     * En la consola de Firebase es fácil escribir {@code no_show} o {@code "No Show"}.
     * Si eso cayera a {@code CONFIRMED}, la cita volvería a la lista de pendientes sin
     * avisar, así que se aceptan las variantes.
     */
    @Test
    public void elEstadoToleraComoSepEscribaEnLaConsola() {
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("no_show"));
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("No Show"));
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("no show"));
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("NO_SHOW"));
        assertEquals(AppointmentStatus.NO_SHOW, AppointmentStatus.fromValue("noshow"));
    }

    /**
     * Un valor desconocido debe caer en {@code CONFIRMED} (pendiente), nunca en
     * {@code ATTENDED}: dar por atendida una cita por un error de escritura ocultaría
     * trabajo real.
     */
    @Test
    public void unEstadoDesconocidoNuncaSeInterpretaComoAtendido() {
        AppointmentStatus leido = AppointmentStatus.fromValue("loquesea");
        assertEquals(AppointmentStatus.CONFIRMED, leido);
        assertFalse(leido.esAtendida());
        assertTrue(leido.esPendiente());
    }

    @Test
    public void pendienteYAtendidaSonGruposExcluyentesYSinHuecos() {
        for (AppointmentStatus s : AppointmentStatus.values()) {
            if (s == AppointmentStatus.CANCELLED) {
                continue;
            }
            boolean pendiente = s.esPendiente();
            boolean atendida = s.esAtendida();
            assertTrue("Cada estado debe estar en un grupo: " + s, pendiente || atendida);
            assertFalse("No puede estar en los dos: " + s, pendiente && atendida);
        }
    }

    /** Una cancelada no exige trabajo: no debe aparecer en ningún grupo. */
    @Test
    public void unaCitaCanceladaNoEsNiPendienteNiAtendida() {
        assertFalse(AppointmentStatus.CANCELLED.esPendiente());
        assertFalse(AppointmentStatus.CANCELLED.esAtendida());
        assertFalse(AppointmentStatus.CANCELLED.sePuedeAtender());
    }

    /** Una ya atendida no ofrece el botón otra vez. */
    @Test
    public void unaCitaAtendidaYaNoSePuedeVolverAAtender() {
        assertFalse(AppointmentStatus.ATTENDED.sePuedeAtender());
        assertTrue(AppointmentStatus.CONFIRMED.sePuedeAtender());
        assertTrue(AppointmentStatus.PENDING.sePuedeAtender());
        // Una inasistencia sí: hay que decidir si se reprograma.
        assertTrue(AppointmentStatus.NO_SHOW.sePuedeAtender());
    }

    // ───────────────────── 2. Separación en dos grupos ─────────────────────

    /**
     * El caso exacto del usuario: una cita de hoy a las 12:00. Debe salir en
     * <b>pendientes</b>, no en atendidas, para que la vea al entrar.
     */
    @Test
    public void unaCitaDeHoyPendienteApareceEnPendientes() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("1", HOY, "12:00", AppointmentStatus.CONFIRMED));

        List<Appointment> pendientes =
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY);
        List<Appointment> atendidas =
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY);

        assertEquals(1, pendientes.size());
        assertEquals("12:00", pendientes.get(0).getTime());
        assertTrue(atendidas.isEmpty());
    }

    @Test
    public void unaCitaAtendidaVaAlGrupoDeAtendidasYNoAlDePendientes() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("1", HOY, "09:00", AppointmentStatus.ATTENDED));

        assertTrue(FirestoreDoctorAgendaRepository.pendientes(todas, HOY).isEmpty());
        List<Appointment> atendidas =
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY);
        assertEquals(1, atendidas.size());
        assertEquals("1", atendidas.get(0).getId());
    }

    /**
     * Lo que se pedía explícitamente: <b>prioridad a las que faltan por atender</b>. La
     * de las 12:00 sigue pendiente aunque una de las 09:00 ya esté atendida, y debe ser
     * la primera de la lista de pendientes.
     */
    @Test
    public void lasPendientesSeOrdenanPorHoraYLasAtendidasQuedanAparte() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("a", HOY, "09:00", AppointmentStatus.ATTENDED));
        todas.add(cita("b", HOY, "12:00", AppointmentStatus.CONFIRMED));
        todas.add(cita("c", HOY, "10:30", AppointmentStatus.CONFIRMED));

        List<Appointment> pendientes =
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY);

        // Las 10:30 va antes que las 12:00: la siguiente consulta primero.
        assertEquals(2, pendientes.size());
        assertEquals("10:30", pendientes.get(0).getTime());
        assertEquals("12:00", pendientes.get(1).getTime());
    }

    /**
     * <b>Cada cita se muestra sólo el día que le corresponde.</b>
     * <p>
     * Antes (v6.5) las pendientes no se filtraban por fecha y una cita de ayer se
     * arrastraba a la agenda de hoy «para no perderla». El usuario reportó justo la
     * consecuencia contraria: al abrir el 27 aparecía la cita del 28, así que la
     * pantalla mostraba un día que no era el que tenía delante. Ahora el filtro es
     * estricto y para revisar otro día están las flechas de la cabecera.
     */
    @Test
    public void unaPendienteDeAyerNoSeCuelaEnLaAgendaDeHoy() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("vieja", AYER, "08:00", AppointmentStatus.CONFIRMED));
        todas.add(cita("nueva", HOY, "12:00", AppointmentStatus.CONFIRMED));

        List<Appointment> deHoy =
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY);

        assertEquals("Sólo la cita del día consultado", 1, deHoy.size());
        assertEquals("nueva", deHoy.get(0).getId());

        // Y la de ayer sigue existiendo: se ve al navegar a su fecha.
        List<Appointment> deAyer =
                FirestoreDoctorAgendaRepository.pendientes(todas, AYER);
        assertEquals(1, deAyer.size());
        assertEquals("vieja", deAyer.get(0).getId());
    }

    /** Una cita futura no puede aparecer en la agenda de hoy: todavía no toca. */
    @Test
    public void unaPendienteFuturaNoApareceHastaSuDia() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("futura", MANANA, "16:00", AppointmentStatus.CONFIRMED));

        assertTrue("El 26 no se ve una cita del 27",
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY).isEmpty());
        assertEquals("El 27 sí se ve", 1,
                FirestoreDoctorAgendaRepository.pendientes(todas, MANANA).size());
    }

    /**
     * El histórico sí se limita al día que se está mirando: si se mezclaran los días,
     * «Ya atendidas» acabaría siendo una lista interminable.
     */
    @Test
    public void lasAtendidasSoloMuestranElDiaConsultado() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("hoy", HOY, "09:00", AppointmentStatus.ATTENDED));
        todas.add(cita("ayer", AYER, "09:00", AppointmentStatus.ATTENDED));

        List<Appointment> atendidas =
                FirestoreDoctorAgendaRepository.atendidas(todas, HOY);
        assertEquals(1, atendidas.size());
        assertEquals("hoy", atendidas.get(0).getId());
    }

    @Test
    public void unaCanceladaNoApareceEnNingunGrupo() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("x", HOY, "11:00", AppointmentStatus.CANCELLED));

        assertTrue(FirestoreDoctorAgendaRepository.pendientes(todas, HOY).isEmpty());
        assertTrue(FirestoreDoctorAgendaRepository.atendidas(todas, HOY).isEmpty());
    }

    /** Una inasistencia sigue pendiente de decisión: se muestra, no se esconde. */
    @Test
    public void unaInasistenciaSigueEnPendientesParaPoderReprogramarla() {
        List<Appointment> todas = new ArrayList<>();
        todas.add(cita("ns", HOY, "16:00", AppointmentStatus.NO_SHOW));

        List<Appointment> pendientes =
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY);
        assertEquals(1, pendientes.size());
        assertEquals(AppointmentStatus.NO_SHOW, pendientes.get(0).getStatus());
    }

    // ───────────────────── 3. Casos límite ─────────────────────

    @Test
    public void unaListaVaciaNoRompeLaSeparacion() {
        List<Appointment> vacia = new ArrayList<>();
        assertTrue(FirestoreDoctorAgendaRepository.pendientes(vacia, HOY).isEmpty());
        assertTrue(FirestoreDoctorAgendaRepository.atendidas(vacia, HOY).isEmpty());
    }

    /** Una cita sin estado (documento antiguo) se trata como confirmada, no atendida. */
    @Test
    public void unaCitaSinEstadoSeTrataComoPendiente() {
        Appointment sinEstado = cita("s", HOY, "13:00", null);
        List<Appointment> todas = new ArrayList<>();
        todas.add(sinEstado);

        List<Appointment> pendientes =
                FirestoreDoctorAgendaRepository.pendientes(todas, HOY);
        assertEquals(1, pendientes.size());
        assertTrue(FirestoreDoctorAgendaRepository.atendidas(todas, HOY).isEmpty());
    }

    /**
     * El estado se envía a Firestore con el valor en PascalCase ({@code "Attended"}), que
     * es el que leen las reglas y el que se ve en la consola.
     */
    @Test
    public void elValorQueSeEscribeEnFirestoreEsElEsperado() {
        assertEquals("Attended", AppointmentStatus.ATTENDED.getValue());
        assertEquals("NoShow", AppointmentStatus.NO_SHOW.getValue());
    }

    /**
     * Cuando Firestore <b>rechaza</b> la consulta hay que decirlo, no mostrar «no tienes
     * citas».
     * <p>
     * Es el fallo que se reportó: la cuenta no estaba vinculada a una ficha, las reglas
     * negaban la lectura (403) y la app caía al respaldo local vacío. El usuario veía
     * «no tienes citas este día» con una cita real a las 12:00.
     */
    @Test
    public void unRechazoDeFirestoreSeExplicaYNoSeDisfrazaDeAgendaVacia() {
        assertNull("un 200 sin resultados es una agenda vacía legítima",
                FirestoreDoctorAgendaRepository.avisoDeLectura(200, null));

        String aviso = FirestoreDoctorAgendaRepository.avisoDeLectura(403,
                "Missing or insufficient permissions.");
        assertNotNull(aviso, "un 403 debe producir un aviso visible");
        String texto = aviso != null ? aviso.toLowerCase(java.util.Locale.ROOT) : "";
        assertTrue("el aviso debe explicar que falta la vinculación: " + aviso,
                texto.contains("vinculada"));
    }

    /**
     * La separación médico/paciente se apoya en {@link Doctor#matchesAccount}: una ficha
     * de {@code doctors} sólo se vincula con la cuenta de su correo, y en cuanto queda
     * reclamada por un {@code uid} nadie más puede quedársela, ni siquiera escribiendo el
     * mismo correo. Es la comprobación que hace el registro antes de decir «ya eres
     * médico».
     */
    @Test
    public void unaFichaSoloSeVinculaConLaCuentaDeSuCorreo() {
        Doctor invitada = new Doctor();
        invitada.setId("doc_ana");
        invitada.setFullName("Ana Torres");
        invitada.setEmail("ana@clinica.com");
        invitada.setUserId("");

        // Todavía sin reclamar: la reconoce el correo de la ficha, con otro formato.
        assertFalse(invitada.isLinked());
        assertTrue(invitada.matchesAccount("uid_desconocido", "  ANA@clinica.com "));

        // Otro correo no la reclama: seguiría siendo paciente.
        assertFalse(invitada.matchesAccount("uid_paciente", "alex@correo.com"));

        // Una vez reclamada manda el uid: el mismo correo desde otra cuenta no entra.
        Doctor reclamada = new Doctor();
        reclamada.setId("doc_ana");
        reclamada.setEmail("ana@clinica.com");
        reclamada.setUserId("uid_ana");
        assertTrue(reclamada.isLinked());
        assertTrue(reclamada.matchesAccount("uid_ana", "ana@clinica.com"));
        assertFalse(reclamada.matchesAccount("uid_intruso", "ana@clinica.com"));
    }
}
