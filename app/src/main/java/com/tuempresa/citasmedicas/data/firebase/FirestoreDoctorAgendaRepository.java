package com.tuempresa.citasmedicas.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.data.local.AppDatabase;
import com.tuempresa.citasmedicas.data.local.AppointmentEntity;
import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;
import com.tuempresa.citasmedicas.util.AppointmentMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Agenda de un médico: las citas que le han programado.
 * <p>
 * <b>Doble fuente, a propósito.</b>
 * <ul>
 *   <li><b>Firestore</b> es la fuente principal: las citas que agendaron los pacientes
 *       pueden haberse creado en otro teléfono, así que no están en la base local de
 *       este dispositivo.</li>
 *   <li><b>Room</b> actúa de respaldo: si no hay red, el médico al menos ve las citas
 *       que sí se guardaron en su propio teléfono.</li>
 * </ul>
 * El filtrado se hace por {@code doctorId}, que es el campo que ya existía en las
 * citas; no hubo que migrar los documentos de Firestore.
 * <p>
 * <b>Sólo una igualdad.</b> La consulta usa una única condición para no necesitar un
 * índice compuesto: con {@code where(doctorId == X).orderBy(date)} Firestore exige
 * crear un índice a mano y, mientras no exista, la consulta falla con un 400. Por eso
 * la fecha y la hora se ordenan en memoria.
 */
public class FirestoreDoctorAgendaRepository {

    private static final String TAG = "AgendaMedico";

    private final FirestoreApi api;
    private final AppDatabase db;
    /** Contexto de aplicación: necesario para leer/renovar el {@code idToken}. */
    @Nullable
    private final android.content.Context contexto;

    public FirestoreDoctorAgendaRepository(@NonNull android.content.Context context) {
        android.content.Context app = context.getApplicationContext();
        this.contexto = app;
        this.api = FirestoreClient.getApi(app);
        this.db = AppDatabase.getInstance(app);
    }

    /** Resultado de la consulta de agenda. */
    public interface AgendaCallback {
        /**
         * @param citas  citas del médico, ordenadas por fecha y hora
         * @param deNube {@code true} si vienen de Firestore, {@code false} si son el
         *               respaldo local
         * @param aviso  {@code null} si todo fue bien; si Firestore <b>rechazó</b> la
         *               consulta, el motivo en lenguaje claro. Se pasa a la pantalla
         *               porque «no tengo citas» y «no me dejan leerlas» no significan lo
         *               mismo y confundirlos fue justo el problema que se reportó.
         */
        void onAgenda(@NonNull List<Appointment> citas, boolean deNube,
                      @Nullable String aviso);

        void onError(@NonNull String mensaje);
    }

    /**
     * Carga todas las citas del médico.
     * <p>
     * Se filtra por {@code doctorId} con una igualdad simple: no requiere índice
     * compuesto. El orden por fecha se hace en memoria justamente para evitarlo.
     */
    public void cargarAgenda(@NonNull String doctorId,
                             @NonNull final AgendaCallback callback) {
        cargarAgenda(doctorId, callback, false);
    }

    /**
     * Carga la agenda, con opción de haber reintentado ya tras renovar el token.
     *
     * @param reintento {@code true} en la segunda pasada, para no repetir el reintento
     */
    private void cargarAgenda(@NonNull final String doctorId,
                              @NonNull final AgendaCallback callback,
                              final boolean reintento) {
        if (doctorId == null || doctorId.trim().isEmpty()) {
            callback.onError("Esta cuenta no está vinculada a ningún médico");
            return;
        }

        FirestoreApi.StructuredQuery query =
                new FirestoreApi.StructuredQuery(FirebaseConfig.COLLECTION_APPOINTMENTS);
        query.where = igualdad("doctorId", doctorId);

        api.runQuery(FirebaseConfig.firestoreQueryUrl(),
                        new FirestoreApi.QueryRequest(query))
                .enqueue(new retrofit2.Callback<List<FirestoreApi.QueryResult>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<List<FirestoreApi.QueryResult>> call,
                            @NonNull Response<List<FirestoreApi.QueryResult>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Appointment> citas = leerDocumentos(response.body());
                            ordenarPorFecha(citas);
                            // `runQuery` devuelve 200 con cuerpo vacío cuando no hay
                            // coincidencias: eso sí es «no tengo citas».
                            callback.onAgenda(citas, true, null);
                            return;
                        }

                        if (!reintento && esCredencialRechazada(response.code())) {
                            // ── El caso que rompía la agenda ──
                            // Un 401 (o un 403 con la credencial caducada) NO es «no
                            // tengo citas» ni «estoy sin conexión»: es que el servidor
                            // no reconoce el token. La app calculaba la caducidad con el
                            // reloj del teléfono; si ese reloj va desfasado, creía el
                            // token vigente cuando ya no lo era. El resultado se veía
                            // igual que una agenda vacía: la doctora Carmen tenía una
                            // cita confirmada y su pantalla decía «No tienes citas este
                            // día». Se renueva el token y se repite UNA vez.
                            android.util.Log.w(TAG, "Firestore rechazó la credencial (HTTP "
                                    + response.code() + "); se renueva el token y se reintenta");
                            renovarYReintentar(doctorId, callback);
                            return;
                        }

                        // 403/5xx restantes: la cuenta no está vinculada o el servidor
                        // falló. Se explica en pantalla en lugar de mostrar una agenda
                        // vacía que parece real.
                        String motivo = FirebaseErrors.describirErrorFirestore(
                                response.code(),
                                FirebaseErrors.cuerpoDeError(response));
                        android.util.Log.w(TAG, "Firestore respondió HTTP "
                                + response.code() + " al leer la agenda de '" + doctorId
                                + "': " + motivo);
                        callback.onAgenda(desdeRoom(doctorId), false,
                                avisoDeLectura(response.code(), motivo));
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<FirestoreApi.QueryResult>> call,
                                          @NonNull Throwable t) {
                        android.util.Log.w(TAG, "No se pudo contactar con Firestore para leer "
                                + "la agenda: " + t.getMessage());
                        // Se distingue del rechazo de permisos: aquí sí hubo un problema
                        // de red, y el texto de la pantalla debe decir eso.
                        callback.onAgenda(desdeRoom(doctorId), false,
                                avisoDeRed(t.getMessage()));
                    }
                });
    }

    /** ¿El servidor ha rechazado la credencial (token caducado o inválido)? */
    static boolean esCredencialRechazada(int codigoHttp) {
        return codigoHttp == 401 || codigoHttp == 403;
    }

    /** Fecha de hoy en {@code yyyy-MM-dd}, el formato que usan las citas. */
    @NonNull
    static String hoyIso() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(new java.util.Date());
    }

    /** Nombre legible de un estado, para el mensaje de error. */
    @NonNull
    private static String etiqueta(@NonNull AppointmentStatus estado) {
        switch (estado) {
            case ATTENDED:
                return "atendida";
            case NO_SHOW:
                return "no acudió";
            case CANCELLED:
                return "cancelada";
            default:
                return estado.getValue();
        }
    }

    /**
     * Renueva el {@code idToken} y repite la consulta una sola vez.
     * <p>
     * La renovación es una llamada de red y puede tardar: se hace fuera del hilo
     * principal porque de aquí sale la pantalla del médico.
     */
    private void renovarYReintentar(@NonNull final String doctorId,
                                    @NonNull final AgendaCallback callback) {
        new Thread(() -> {
            String nuevo = null;
            try {
                nuevo = FirebaseSession.forzarRenovacion(contexto);
            } catch (RuntimeException e) {
                android.util.Log.w(TAG, "Error renovando el token: " + e.getMessage());
            }
            final String token = nuevo;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                if (token == null || token.trim().isEmpty()) {
                    // No se pudo renovar (refreshToken revocado o sin red).
                    callback.onAgenda(desdeRoom(doctorId), false,
                            "Tu sesión ha caducado. Cierra sesión y vuelve a entrar para "
                                    + "ver tu agenda actualizada.");
                    return;
                }
                cargarAgenda(doctorId, callback, true);
            });
        }, "renovar-token-agenda").start();
    }

    /**
     * Aviso cuando <b>no se pudo contactar</b> con Firestore (red, DNS, tiempo de espera).
     * <p>
     * Es distinto del rechazo por permisos y del 401, y la pantalla lo dice con otras
     * palabras: antes ambos casos acababan en el mismo «Sin conexión: mostrando las citas
     * guardadas en este teléfono», que era engañoso cuando el WiFi funcionaba.
     * <p>
     * <b>Añadido en la v6.4.</b> Un fallo al <i>construir</i> la petición (por ejemplo la
     * excepción de Retrofit por travesía de rutas) también llega aquí, y no es «sin
     * conexión»: la petición nunca salió del teléfono. Se detecta por el mensaje y se
     * explica como error de la app, que es lo que de verdad ocurre y lo que hay que
     * reportar.
     */
    @Nullable
    static String avisoDeRed(@Nullable String causa) {
        String detalle = causa != null ? causa : "";
        if (detalle.contains("Unable to resolve host") || detalle.contains("UnknownHost")) {
            return "Sin conexión a internet: no se pudo consultar la agenda en Firestore. "
                    + "Se muestran las citas guardadas en este teléfono.";
        }
        if (detalle.contains("path traversal") || detalle.contains("Malformed URL")
                || detalle.contains("IllegalArgumentException")) {
            // La consulta no llegó a enviarse: no es la red ni los permisos.
            return "No se pudo consultar la agenda en Firestore ("
                    + (detalle.isEmpty() ? "la consulta no se pudo preparar" : detalle)
                    + "). Se muestran las citas guardadas en este teléfono.";
        }
        return "No se pudo consultar la agenda en Firestore ("
                + (detalle.isEmpty() ? "tiempo de espera agotado" : detalle)
                + "). Se muestran las citas guardadas en este teléfono.";
    }

    /**
     * Explica en la pantalla por qué la agenda no se pudo leer.
     * <p>
     * Sólo el 403 tiene un mensaje propio, porque es el único caso que en la práctica se
     * da (cuenta sin ficha vinculada) y el que el usuario puede resolver. Los demás
     * errores del servidor se dejan con el respaldo local y sin aviso adicional: no hay
     * nada accionable que contarle.
     */
    @Nullable
    static String avisoDeLectura(int codigoHttp, @Nullable String motivo) {
        if (codigoHttp == 403) {
            return "Firestore no autorizó la lectura de tu agenda: esta cuenta no está "
                    + "vinculada a una ficha de médico. Pide a un administrador que te dé "
                    + "de alta con este mismo correo y vuelve a iniciar sesión.";
        }
        return null;
    }

    // ───────────────────────── Respaldo local ─────────────────────────

    /**
     * Citas guardadas en este dispositivo para el médico.
     * <p>
     * Se leen de forma síncrona porque el llamador ya está en un hilo de respuesta de
     * Retrofit; el volumen es pequeño (la agenda de un día).
     */
    @NonNull
    private List<Appointment> desdeRoom(@NonNull String doctorId) {
        List<Appointment> resultado = new ArrayList<>();
        try {
            for (AppointmentEntity e : db.appointmentDao().getAllOnce()) {
                if (doctorId.equals(e.doctorId)) {
                    Appointment cita = AppointmentMapper.toModel(e);
                    if (cita != null) {
                        resultado.add(cita);
                    }
                }
            }
        } catch (RuntimeException e) {
            android.util.Log.w(TAG, "No se pudo leer el respaldo local: " + e.getMessage());
        }
        ordenarPorFecha(resultado);
        return resultado;
    }

    // ───────────────────────── Cambio de estado ─────────────────────────

    /** Resultado del cambio de estado de una cita. */
    public interface EstadoCallback {
        void onOk();

        void onError(@NonNull String mensaje);
    }

    /**
     * Marca una cita como atendida (o como no acudió).
     * <p>
     * <b>Sólo el estado.</b> Se envía un {@code PATCH} con {@code updateMask} limitado
     * a {@code status}: sin la máscara, Firestore reemplazaría el documento entero y se
     * perderían el paciente, la fecha y el motivo. La regla de seguridad también lo
     * exige así, sólo permite cambiar {@code status} y {@code reason}.
     * <p>
     * Si la cita no tiene documento remoto (se agendó sin red y nunca subió), se
     * actualiza sólo en Room: el estado local sigue siendo útil para el consultorio.
     */
    public void cambiarEstado(@NonNull Appointment cita, @NonNull AppointmentStatus nuevo,
                              @NonNull final EstadoCallback callback) {
        // ── Regla de negocio, no sólo de interfaz ──
        // Una cita de un día futuro no se puede cerrar: ni como atendida ni como
        // inasistencia (nadie puede saber todavía si el paciente acudirá). Si llega aquí
        // es porque la pantalla mostró el botón en una cita de mañana, y el resultado era
        // que esa cita quedaba «Attended» antes de ocurrir y aparecía en el histórico del
        // día como si ya se hubiera pasado consulta.
        if (nuevo == AppointmentStatus.ATTENDED || nuevo == AppointmentStatus.NO_SHOW) {
            String hoy = hoyIso();
            if (!AppointmentStatus.esHoyOAntes(cita.getDate(), hoy)) {
                android.util.Log.w(TAG, "Se rechaza cerrar la cita '" + cita.getRemoteId()
                        + "' del " + cita.getDate() + " como " + nuevo.getValue()
                        + ": todavía no ha ocurrido");
                callback.onError("No se puede marcar una cita del " + cita.getDate()
                        + " como " + etiqueta(nuevo) + ": todavía no ha llegado ese día.");
                return;
            }
        }

        final String remoteId = cita.getRemoteId();
        final boolean hayRemoto = remoteId != null && !remoteId.trim().isEmpty();

        if (!hayRemoto) {
            actualizarEstadoLocal(cita, nuevo, callback);
            return;
        }

        Map<String, FirestoreApi.Value> campos = new HashMap<>();
        campos.put("status", FirestoreApi.ofString(nuevo.getValue()));

        FirestoreApi.FirestoreDocument parcial = new FirestoreApi.FirestoreDocument();
        parcial.fields = campos;

        api.updateDocument(FirebaseConfig.COLLECTION_APPOINTMENTS, remoteId,
                        Collections.singletonList("status"), parcial)
                .enqueue(new retrofit2.Callback<FirestoreApi.FirestoreDocument>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<FirestoreApi.FirestoreDocument> call,
                            @NonNull Response<FirestoreApi.FirestoreDocument> response) {
                        if (response.isSuccessful()) {
                            actualizarEstadoLocal(cita, nuevo, callback);
                        } else {
                            android.util.Log.w(TAG, "No se pudo marcar la cita '" + remoteId
                                    + "' como " + nuevo.getValue() + ": "
                                    + FirebaseErrors.describirErrorFirestore(
                                    response.code(), FirebaseErrors.cuerpoDeError(response)));
                            callback.onError("Firestore rechazó el cambio (HTTP "
                                    + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FirestoreApi.FirestoreDocument> call,
                                          @NonNull Throwable t) {
                        android.util.Log.w(TAG, "Sin conexión al cambiar el estado de '"
                                + remoteId + "': " + t.getMessage());
                        callback.onError("Sin conexión: el cambio no se guardó");
                    }
                });
    }

    /** Refleja el estado en Room, que es la caché local del consultorio. */
    private void actualizarEstadoLocal(@NonNull Appointment cita,
                                       @NonNull AppointmentStatus nuevo,
                                       @NonNull final EstadoCallback callback) {
        final long idLocal;
        try {
            idLocal = Long.parseLong(cita.getId() != null ? cita.getId() : "");
        } catch (NumberFormatException e) {
            // El id visible es el remoto: no hay fila local que tocar, pero la nube ya
            // está actualizada, así que la operación se da por buena.
            callback.onOk();
            return;
        }
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                db.appointmentDao().updateStatus(idLocal, nuevo.getValue());
                callback.onOk();
            } catch (RuntimeException e) {
                android.util.Log.w(TAG, "No se pudo guardar el estado en Room: "
                        + e.getMessage());
                callback.onOk();
            }
        });
    }

    // ───────────────────────── Utilidades ─────────────────────────

    /**
     * Construye un filtro de igualdad simple ({@code campo == valor}).
     * <p>
     * <b>Forma exacta que exige Firestore.</b> Un filtro de una sola condición no se
     * envía como {@code fieldFilter} suelto sino envuelto en un {@code compositeFilter}
     * con {@code op = "AND"} y una lista de un elemento. Enviar sólo el
     * {@code fieldFilter} devuelve un 400 con
     * <i>"Invalid query... unknown field"</i> y la consulta no devuelve nada, que es el
     * fallo silencioso más habitual.
     */
    @NonNull
    static FirestoreApi.CompositeFilter igualdad(@NonNull String campo,
                                                 @NonNull String valor) {
        FirestoreApi.FieldFilterBody condicion = new FirestoreApi.FieldFilterBody(
                campo, "EQUAL", FirestoreApi.ofString(valor));

        FirestoreApi.FieldFilter filtro = new FirestoreApi.FieldFilter(condicion);

        FirestoreApi.CompositeFilterBody cuerpo = new FirestoreApi.CompositeFilterBody(
                Collections.singletonList(filtro));
        cuerpo.op = "AND";

        return new FirestoreApi.CompositeFilter(cuerpo);
    }

    /** Convierte los documentos devueltos por {@code runQuery} en modelos. */
    @NonNull
    List<Appointment> leerDocumentos(@NonNull List<FirestoreApi.QueryResult> resultados) {
        List<Appointment> citas = new ArrayList<>();
        for (FirestoreApi.QueryResult r : resultados) {
            if (r == null || r.document == null) {
                continue;
            }
            Appointment cita = FirestoreAppointmentMapper.toAppointment(r.document);
            if (cita != null) {
                citas.add(cita);
            }
        }
        return citas;
    }

    /**
     * Ordena por fecha y hora.
     * <p>
     * Se hace en memoria y no con {@code orderBy} para no necesitar un índice
     * compuesto (que habría que crear a mano en la consola y bloquea la consulta
     * mientras no existe).
     */
    static void ordenarPorFecha(@NonNull List<Appointment> citas) {
        Collections.sort(citas, FirestoreDoctorAgendaRepository::compararFechaYHora);
    }

    /**
     * Citas de hoy.
     *
     * @param hoy fecha en formato {@code yyyy-MM-dd}, el mismo que usa la app al agendar
     */
    @NonNull
    public static List<Appointment> deHoy(@NonNull List<Appointment> citas,
                                          @NonNull String hoy) {
        List<Appointment> resultado = new ArrayList<>();
        for (Appointment a : citas) {
            if (hoy.equals(a.getDate())) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    /** Citas activas (no canceladas) de una lista. */
    @NonNull
    public static List<Appointment> activas(@NonNull List<Appointment> citas) {
        List<Appointment> resultado = new ArrayList<>();
        for (Appointment a : citas) {
            if (a.getStatus() != AppointmentStatus.CANCELLED) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    /**
     * Citas que <b>faltan por atender</b> <b>en el día consultado</b>, por hora ascendente.
     * <p>
     * Es el grupo que el médico necesita ver al abrir la agenda, así que se ordena por
     * hora: la siguiente consulta es la que apremia.
     * <p>
     * Se incluye {@link AppointmentStatus#NO_SHOW} porque una inasistencia también
     * exige una decisión (reprogramar o cerrar el hueco).
     * <p>
     * <b>Corrección de la v6.6: cada cita se ve sólo en su día.</b> Hasta la v6.5 esta
     * función devolvía <i>todas</i> las citas pendientes del médico, sin mirar la fecha,
     * así que al abrir el 27 aparecía también la cita del 28. Además se incluían las
     * citas de días anteriores para no «perderlas», con lo que una cita de dentro de un
     * mes podía colarse en la agenda de hoy. Eso es justo lo que resultaba confuso: el
     * médico veía el día equivocado.
     * <p>
     * Ahora el filtro es estricto: {@code dia.equals(a.getDate())}. Para revisar otro
     * día están las flechas de la cabecera, y una cita que quedó sin cerrar se recupera
     * navegando a su fecha. Una cita <b>cancelada</b> no entra en este grupo en ningún
     * caso: no requiere trabajo.
     */
    @NonNull
    public static List<Appointment> pendientes(@NonNull List<Appointment> citas,
                                               @NonNull String dia) {
        List<Appointment> resultado = new ArrayList<>();
        for (Appointment a : citas) {
            if (!dia.equals(a.getDate())) {
                continue;   // cada cita se muestra el día que le corresponde
            }
            AppointmentStatus estado = a.getStatus() != null
                    ? a.getStatus() : AppointmentStatus.CONFIRMED;
            if (!estado.esPendiente()) {
                continue;   // atendidas y canceladas no piden acción
            }
            resultado.add(a);
        }
        // Todas son del mismo día, así que basta ordenar por hora.
        Collections.sort(resultado, FirestoreDoctorAgendaRepository::compararFechaYHora);
        return resultado;
    }

    /**
     * Citas <b>ya atendidas</b> del día consultado, ordenadas por hora.
     * <p>
     * Se mantiene el histórico del día pero en un grupo aparte, para que no desplace a
     * lo que queda por hacer. Firestore no admite la consulta por estado sin un índice
     * compuesto, así que el filtro se hace en memoria (igual que la fecha).
     * <p>
     * El histórico también está acotado al día, por el mismo motivo que
     * {@link #pendientes(List, String)}: una cita futura marcada como atendida no puede
     * aparecer como histórico del día que se está mirando, porque no ha ocurrido. Y una
     * atendida de ayer no debe engordar la lista de hoy: para eso están las flechas.
     */
    @NonNull
    public static List<Appointment> atendidas(@NonNull List<Appointment> citas,
                                              @NonNull String dia) {
        List<Appointment> resultado = new ArrayList<>();
        for (Appointment a : citas) {
            AppointmentStatus estado = a.getStatus() != null
                    ? a.getStatus() : AppointmentStatus.CONFIRMED;
            if (!estado.esAtendida() || !dia.equals(a.getDate())) {
                continue;
            }
            resultado.add(a);
        }
        Collections.sort(resultado, FirestoreDoctorAgendaRepository::compararFechaYHora);
        return resultado;
    }

    /**
     * Citas <b>canceladas</b> del día consultado.
     * <p>
     * No se llegan a pintar como tarjetas —una cita cancelada no pide trabajo—, pero se
     * cuentan para poder explicar el día vacío: «no hay citas pendientes» y «la cita de
     * este día está cancelada» son dos situaciones distintas y confundirlas fue el
     * origen del reporte de la v6.6.
     */
    @NonNull
    public static List<Appointment> canceladas(@NonNull List<Appointment> citas,
                                               @NonNull String dia) {
        List<Appointment> resultado = new ArrayList<>();
        for (Appointment a : citas) {
            if (a.getStatus() == AppointmentStatus.CANCELLED && dia.equals(a.getDate())) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    /** Compara por fecha y, si coincide, por hora. Orden cronológico ascendente. */
    private static int compararFechaYHora(@NonNull Appointment a, @NonNull Appointment b) {
        String fa = a.getDate() != null ? a.getDate() : "";
        String fb = b.getDate() != null ? b.getDate() : "";
        int cmp = fa.compareTo(fb);
        if (cmp != 0) {
            return cmp;
        }
        String ta = a.getTime() != null ? a.getTime() : "";
        String tb = b.getTime() != null ? b.getTime() : "";
        return ta.compareTo(tb);
    }
}
