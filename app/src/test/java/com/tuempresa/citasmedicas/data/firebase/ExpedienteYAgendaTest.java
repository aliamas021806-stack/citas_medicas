package com.tuempresa.citasmedicas.data.firebase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.tuempresa.citasmedicas.model.Patient;
import com.tuempresa.citasmedicas.model.User;

import org.junit.Test;

import java.util.Collections;
import java.util.Map;

/**
 * Pruebas de las dos correcciones de la v6.3.
 * <p>
 * <b>Bug A</b> — reportado así: «al crear la cuenta momentáneamente se pueden ver los
 * datos, pero al 3.º o 4.º intento se pierden, queda {@code fullName} vacío y en
 * {@code patients} varios atributos en blanco que no coinciden con los ingresados al
 * registrarse». La causa estaba en que el inicio de sesión no devuelve el expediente y
 * cada guardado lo sobrescribía con vacíos.
 * <p>
 * <b>Bug B</b> — «en appointments la doctora Carmen tiene cita, pero cuando entro con su
 * perfil me indica que no tiene citas». La causa era doble: un rechazo de credencial se
 * trataba como agenda vacía, y una fecha en otro formato nunca coincidía con el filtro
 * del día.
 * <p>
 * Son pruebas de lógica pura (sin red ni Android), que es justo donde estaban los fallos.
 */
public class ExpedienteYAgendaTest {

    // ─────────────────── Bug A: el expediente no se degrada ───────────────────

    /**
     * El escenario exacto del reporte: la sesión perdió el expediente (el login no lo
     * devuelve) y el documento remoto sí lo tiene. La fusión debe devolver el remoto
     * completo, no los vacíos de la sesión.
     */
    @Test
    public void unaSesionVaciaNoBorraElExpedienteQueSiEstaEnLaNube() {
        Patient remoto = paciente("Paciente Demo02", "611223344", 15, "O+", "Sanitas",
                "Penicilina");
        User sesion = usuarioSinExpediente("Paciente Demo02");

        Patient fusionado = ExpedienteMerge.fusionar(remoto, sesion);

        assertEquals("El nombre no puede perderse", "Paciente Demo02",
                fusionado.getFullName());
        assertEquals("El teléfono no puede perderse", "611223344", fusionado.getPhone());
        assertEquals("La edad no puede perderse", 15, fusionado.getAge());
        assertEquals("El grupo sanguíneo no puede perderse", "O+",
                fusionado.getBloodType());
        assertEquals("La aseguradora no puede perderse", "Sanitas",
                fusionado.getInsurance());
        assertEquals("Las alergias no pueden perderse", "Penicilina",
                fusionado.getAllergies());
    }

    /**
     * El caso contrario: la sesión sí tiene los datos (el paciente se acaba de registrar)
     * y el documento remoto está vacío porque se borró en una versión anterior. La
     * fusión tiene que <b>recuperar</b> los datos de la sesión.
     */
    @Test
    public void losDatosDeLaSesionReparanUnDocumentoRemotoVacio() {
        Patient remoto = new Patient();
        remoto.setId("uid1");
        remoto.setFullName("");
        // Un documento que se guardó mal: los campos existen pero están vacíos.
        remoto.setCamposPresentes(Collections.emptySet());

        User sesion = new User("uid1", "Sofia", "Guerra", "sofia@correo.com", "699888777",
                42, "A-", "Adeslas", "Ninguna");

        Patient fusionado = ExpedienteMerge.fusionar(remoto, sesion);

        assertEquals("Se recupera el nombre completo de la sesión", "Sofia Guerra",
                fusionado.getFullName());
        assertEquals("Se recupera el teléfono", "699888777", fusionado.getPhone());
        assertEquals("Se recupera la edad", 42, fusionado.getAge());
        assertEquals("Se recupera el grupo sanguíneo", "A-", fusionado.getBloodType());
        assertEquals("Se recupera la aseguradora", "Adeslas", fusionado.getInsurance());
        assertEquals("Se recuperan las alergias", "Ninguna", fusionado.getAllergies());
    }

    /** Sin documento remoto, la fusión devuelve lo que haya en la sesión. */
    @Test
    public void sinDocumentoRemotoSeUsaLaSesion() {
        User sesion = new User("uid2", "Ali", "Hassan", "ali@correo.com", "611222333", 25,
                "B+", "Sanitas", "Penicilina");

        Patient fusionado = ExpedienteMerge.fusionar(null, sesion);

        assertEquals("Ali Hassan", fusionado.getFullName());
        assertEquals("611222333", fusionado.getPhone());
        assertEquals(25, fusionado.getAge());
    }

    /**
     * La salvaguarda más importante: <b>nunca</b> se propone guardar un nombre vacío
     * encima de uno que existía. Es lo que impedía que un inicio de sesión destruyera el
     * expediente de forma permanente.
     */
    @Test
    public void nuncaSeGuardaUnNombreVacioSobreUnoQueExistia() {
        Patient remoto = paciente("Carmen Ruiz", "600111222", 35, "O+", "Sanitas", "");
        Patient fusionado = new Patient();
        fusionado.setFullName("");
        fusionado.setCamposPresentes(Collections.emptySet());

        assertFalse("Un nombre vacío no puede pisar al que ya había",
                ExpedienteMerge.hayQueGuardar(remoto, fusionado));
    }

    /**
     * Si el documento remoto ya está completo y la sesión no aporta nada, <b>no hay que
     * escribir</b>: un inicio de sesión normal no debe generar tráfico ni riesgo.
     */
    @Test
    public void unInicioDeSesionNormalNoGeneraEscrituras() {
        Patient remoto = paciente("Sofia Guerra", "699888777", 42, "A-", "Adeslas",
                "Ninguna");
        User sesion = usuarioSinExpediente("Sofia Guerra");

        Patient fusionado = ExpedienteMerge.fusionar(remoto, sesion);

        assertFalse("Ya estaba todo: no se escribe nada",
                ExpedienteMerge.hayQueGuardar(remoto, fusionado));
    }

    /** Un documento remoto con el nombre vacío sí se repara. */
    @Test
    public void unDocumentoConElNombreVacioSeRepara() {
        Patient remoto = new Patient();
        remoto.setId("uid3");
        remoto.setFullName("");
        remoto.setCamposPresentes(Collections.emptySet());

        User sesion = usuarioConNombre("Paciente Demo02");

        Patient fusionado = ExpedienteMerge.fusionar(remoto, sesion);

        assertTrue("Hay que reparar el documento", 
                ExpedienteMerge.hayQueGuardar(remoto, fusionado));
    }

    /**
     * {@code aCampos} no debe enviar campos vacíos: como el {@code PATCH} va con
     * {@code updateMask}, omitir un campo significa «no lo toques». Antes se enviaban
     * todos siempre y por eso un guardado desde una sesión vacía borraba el expediente.
     */
    @Test
    public void elGuardadoNoEnviaCamposVaciosQueBorrarianLoQueYaHay() {
        Patient soloNombre = new Patient();
        soloNombre.setId("uid4");
        soloNombre.setFullName("Paciente Demo02");
        soloNombre.setEmail("paciente.demo02@example.com");
        // Teléfono, edad clínica, sangre, seguro y alergias en blanco.

        Map<String, FirestoreApi.Value> campos =
                FirestorePatientRepository.aCampos(soloNombre);

        assertTrue("El nombre sí viaja", campos.containsKey("fullName"));
        assertTrue("El correo sí viaja (es la identidad del documento)",
                campos.containsKey("email"));
        assertFalse("El teléfono vacío NO viaja: borraría el que ya había",
                campos.containsKey("phone"));
        assertFalse("La edad 0 NO viaja", campos.containsKey("age"));
        assertFalse("El grupo sanguíneo vacío NO viaja",
                campos.containsKey("bloodType"));
        assertFalse("La aseguradora vacía NO viaja", campos.containsKey("insurance"));
        assertFalse("Las alergias vacías NO viajan", campos.containsKey("allergies"));
    }

    /** Con datos reales sí se envía todo lo que existe. */
    @Test
    public void elGuardadoSiEnviaLosDatosQueExisten() {
        Patient completo = paciente("Sofia Guerra", "699888777", 42, "A-", "Adeslas",
                "Ninguna");

        Map<String, FirestoreApi.Value> campos =
                FirestorePatientRepository.aCampos(completo);

        assertTrue(campos.containsKey("fullName"));
        assertTrue(campos.containsKey("phone"));
        assertTrue(campos.containsKey("age"));
        assertTrue(campos.containsKey("bloodType"));
        assertTrue(campos.containsKey("insurance"));
        assertTrue(campos.containsKey("allergies"));
    }

    // ─────────────────── Bug B: la agenda no miente ───────────────────

    /**
     * El filtro del día compara cadenas, así que la fecha debe llegar siempre como
     * {@code yyyy-MM-dd}. Si un documento la trae con hora, con marca de tiempo, en
     * milisegundos o escrita a mano, antes nunca coincidía y el médico veía «no tienes
     * citas» con su cita en la base de datos.
     */
    @Test
    public void laFechaSeNormalizaSeaCualSeaSuFormato() {
        assertEquals("El caso normal", "2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("2026-11-27"));
        assertEquals("Con hora ISO, se corta la hora", "2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("2026-11-27T16:00:00Z"));
        assertEquals("Marca de tiempo de Firestore", "2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("2026-11-27T00:00:00.000Z"));
        assertEquals("Escrita a mano en España", "2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("27/11/2026"));
        assertEquals("Con espacios alrededor", "2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("  2026-11-27  "));
    }

    /** Los milisegundos desde 1970 también se aceptan (clientes anteriores los usaban). */
    @Test
    public void laFechaEnMilisegundosTambienSeAcepta() {
        // 2026-11-27T00:00:00Z en milisegundos.
        assertEquals("2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("1795737600000"));
        // Los mismos segundos, sin los tres ceros finales.
        assertEquals("2026-11-27",
                FirestoreAppointmentMapper.normalizarFecha("1795737600"));
    }

    /** Lo que no es una fecha no se inventa: se devuelve vacío. */
    @Test
    public void loQueNoEsUnaFechaDevuelveVacio() {
        assertEquals("", FirestoreAppointmentMapper.normalizarFecha(null));
        assertEquals("", FirestoreAppointmentMapper.normalizarFecha(""));
        assertEquals("", FirestoreAppointmentMapper.normalizarFecha("   "));
        assertEquals("", FirestoreAppointmentMapper.normalizarFecha("mañana"));
        assertEquals("Un mes imposible no se acepta", "",
                FirestoreAppointmentMapper.normalizarFecha("2026-13-45"));
    }

    /**
     * Un rechazo de credencial (401/403) <b>no</b> es «no tengo citas»: hay que renovar el
     * token y reintentar. Antes se trataba como agenda vacía y la pantalla mentía.
     */
    @Test
    public void unaCredencialRechazadaSeDetectaParaRenovarElToken() {
        assertTrue("401 es credencial rechazada",
                FirestoreDoctorAgendaRepository.esCredencialRechazada(401));
        assertTrue("403 también lo es cuando el token está caducado",
                FirestoreDoctorAgendaRepository.esCredencialRechazada(403));
        assertFalse("200 no es un rechazo",
                FirestoreDoctorAgendaRepository.esCredencialRechazada(200));
        assertFalse("500 es un fallo del servidor, no de la credencial",
                FirestoreDoctorAgendaRepository.esCredencialRechazada(500));
        assertFalse("400 es una consulta mal formada",
                FirestoreDoctorAgendaRepository.esCredencialRechazada(400));
    }

    /**
     * Un fallo de red debe explicarse como tal, no como un problema de permisos: decir
     * «sin conexión» con el WiFi funcionando era desconcertante.
     */
    @Test
    public void unFalloDeRedSeExplicaComoFalloDeRed() {
        String sinRed = FirestoreDoctorAgendaRepository.avisoDeRed(
                "Unable to resolve host firestore.googleapis.com");
        assertTrue("Menciona la conexión: " + sinRed,
                sinRed != null && sinRed.toLowerCase().contains("conexión"));

        String otro = FirestoreDoctorAgendaRepository.avisoDeRed("timeout");
        assertTrue("Menciona Firestore: " + otro,
                otro != null && otro.contains("Firestore"));

        // El aviso por permisos sigue siendo otro texto, para no confundirlos.
        String permisos = FirestoreDoctorAgendaRepository.avisoDeLectura(403, "denied");
        assertTrue("El aviso de permisos habla de vinculación: " + permisos,
                permisos != null && permisos.toLowerCase().contains("vinculada"));
        assertNull("Un 200 no genera aviso de lectura",
                FirestoreDoctorAgendaRepository.avisoDeLectura(200, null));
    }

    // ─────────────────────────── Utilidades ───────────────────────────

    private static Patient paciente(String nombre, String telefono, int edad, String sangre,
                                    String seguro, String alergias) {
        Patient p = new Patient();
        p.setId("uid-test");
        p.setFullName(nombre);
        p.setEmail("paciente@example.com");
        p.setPhone(telefono);
        p.setAge(edad);
        p.setBloodType(sangre);
        p.setInsurance(seguro);
        p.setAllergies(alergias);
        // Todos los campos vienen del documento remoto.
        java.util.Set<String> presentes = new java.util.HashSet<>();
        presentes.add("fullName");
        presentes.add("phone");
        presentes.add("age");
        presentes.add("bloodType");
        presentes.add("insurance");
        presentes.add("allergies");
        p.setCamposPresentes(presentes);
        return p;
    }

    /** Sesión como la deja el login: nombre sí, expediente no (nunca lo devuelve). */
    private static User usuarioSinExpediente(String nombre) {
        return new User("uid-test", nombre, "paciente@example.com", "", 0);
    }

    private static User usuarioConNombre(String nombre) {
        return new User("uid-test", nombre, "paciente@example.com", "", 0);
    }
}
