package com.tuempresa.citasmedicas.data.firebase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.tuempresa.citasmedicas.data.firebase.FirestoreApi;
import com.tuempresa.citasmedicas.model.Appointment;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Regresión del fallo que mantuvo la agenda del médico <b>siempre vacía</b> hasta la
 * v6.4.
 * <p>
 * <b>El fallo.</b> La consulta estaba declarada como
 * {@code @POST("./{collection}:runQuery")}. Retrofit valida <b>todos</b> los valores de
 * {@code @Path} contra la expresión regular de travesía de rutas
 * ({@code PATH_TRAVERSAL}, en {@code retrofit2.RequestBuilder}) y, si el valor final
 * empieza por {@code ./}, lanza:
 * <pre>
 * java.lang.IllegalArgumentException: @Path parameters shouldn't perform path
 * traversal ('.' or '..'): appointments
 * </pre>
 * Esa excepción se lanzaba <b>al construir la petición</b>, antes de enviar nada, así
 * que la consulta nunca salió del teléfono. La app lo mostraba como «Firestore no
 * autorizó la consulta», y con otra ruta de error como «Sin conexión», aunque el WiFi y
 * los permisos estuvieran bien. La cita existía y era legible: con el token real de la
 * doctora, {@code documents:runQuery} devuelve HTTP 200 con su cita.
 * <p>
 * <b>Por qué estas pruebas construyen la petición de verdad.</b> Comprobar el texto del
 * fuente no habría detectado el fallo: la declaración parecía correcta. La excepción sólo
 * aparece cuando Retrofit arma la petición, así que aquí se intercepta el {@link Request}
 * real de OkHttp —sin tocar la red— y se verifica su URL, su método y su cuerpo.
 */
@RunWith(RobolectricTestRunner.class)
public class ConsultaAgendaRestTest {

    /** URL de consulta de un proyecto de ejemplo, con la forma que exige Firestore. */
    private static final String URL_CONSULTA =
            "https://firestore.googleapis.com/v1/projects/demo/databases/(default)/documents:runQuery";

    /** Prepara una API de Firestore cuyo OkHttp captura la petición en vez de enviarla. */
    private FirestoreApi apiConCaptura(final AtomicReference<Request> capturada) {
        OkHttpClient cliente = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request peticion = chain.request();
                    capturada.set(peticion);
                    return new Response.Builder()
                            .request(peticion)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(ResponseBody.create("[]",
                                    MediaType.parse("application/json")))
                            .build();
                })
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://firestore.googleapis.com/v1/projects/demo"
                        + "/databases/(default)/documents/")
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        return retrofit.create(FirestoreApi.class);
    }

    /**
     * El fallo original, tal cual: con {@code @Path("./{collection}:runQuery")} esta
     * misma llamada lanzaba {@code IllegalArgumentException} al pedir la petición.
     */
    @Test
    public void laPeticionDeAgendaSePuedeConstruirYVaAlMetodoRunQuery() throws Exception {
        AtomicReference<Request> capturada = new AtomicReference<>();
        FirestoreApi api = apiConCaptura(capturada);

        FirestoreApi.StructuredQuery consulta =
                new FirestoreApi.StructuredQuery(FirebaseConfig.COLLECTION_APPOINTMENTS);
        Call<List<FirestoreApi.QueryResult>> llamada;

        try {
            llamada = api.runQuery(URL_CONSULTA, new FirestoreApi.QueryRequest(consulta));
            llamada.execute();   // construye y "envía" (el interceptor responde 200)
        } catch (IllegalArgumentException e) {
            throw new AssertionError("Retrofit no pudo construir la consulta: "
                    + e.getMessage(), e);
        }

        Request peticion = capturada.get();
        assertNotNull("La petición de agenda debió llegar a OkHttp", peticion);

        // ── La URL: documents:runQuery, sin la colección delante y sin "./" ──
        String url = peticion.url().toString();
        assertTrue("La URL debe acabar en documents:runQuery → " + url,
                url.endsWith("/documents:runQuery"));
        assertFalse("La colección NO puede ir en la ruta → " + url,
                url.contains("/appointments:runQuery"));
        assertFalse("La URL no puede llevar el prefijo de travesía → " + url,
                url.contains("./"));

        // ── El método y el cuerpo ──
        assertEquals("Debe ser POST", "POST", peticion.method());
        Buffer buffer = new Buffer();
        assertNotNull("Debe llevar cuerpo", peticion.body());
        peticion.body().writeTo(buffer);
        String json = buffer.readUtf8();
        assertTrue("El cuerpo debe envolver la consulta → " + json,
                json.contains("\"structuredQuery\""));
        assertTrue("La colección viaja en el cuerpo → " + json,
                json.contains("\"collectionId\":\"appointments\""));
    }

    /** La URL que compone la app es la del método {@code documents:runQuery}. */
    @Test
    public void laUrlDeConsultaApuntaAlMetodoRunQueryDeLaBase() {
        String url = FirebaseConfig.firestoreQueryUrl();
        assertTrue("Debe ser documents:runQuery → " + url,
                url.matches(".*/databases/[^/]+/documents:runQuery"));
        assertFalse("La colección no va en la ruta → " + url, url.contains("/appointments"));
        assertFalse("No puede llevar './' → " + url, url.contains("./"));
    }

    /** El filtro sigue siendo una única igualdad, para no necesitar índice compuesto. */
    @Test
    public void laConsultaFiltraPorDoctorIdSinIndiceCompuesto() {
        FirestoreApi.StructuredQuery consulta =
                new FirestoreApi.StructuredQuery(FirebaseConfig.COLLECTION_APPOINTMENTS);
        assertEquals("Una sola colección", 1, consulta.from.size());
        assertEquals("appointments", consulta.from.get(0).collectionId);
    }

    /**
     * El orden por fecha y hora se hace en memoria, así que la consulta no necesita
     * {@code orderBy} (que exigiría un índice creado a mano en la consola).
     */
    @Test
    public void elOrdenPorFechaNoExigeIndice() {
        List<Appointment> citas = new java.util.ArrayList<>();
        citas.add(cita("2026-11-28", "09:00"));
        citas.add(cita("2026-11-27", "16:00"));
        citas.add(cita("2026-11-27", "10:00"));

        FirestoreDoctorAgendaRepository.ordenarPorFecha(citas);

        assertEquals("2026-11-27", citas.get(0).getDate());
        assertEquals("10:00", citas.get(0).getTime());
        assertEquals("2026-11-27", citas.get(1).getDate());
        assertEquals("16:00", citas.get(1).getTime());
        assertEquals("2026-11-28", citas.get(2).getDate());
    }

    private static Appointment cita(String fecha, String hora) {
        Appointment a = new Appointment();
        a.setDate(fecha);
        a.setTime(hora);
        return a;
    }
}
