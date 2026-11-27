package com.tuempresa.citasmedicas.data;

import android.content.Context;

import androidx.annotation.NonNull;

import com.tuempresa.citasmedicas.data.firebase.FirebaseAuthFallback;
import com.tuempresa.citasmedicas.data.firebase.FirebaseAuthRepository;
import com.tuempresa.citasmedicas.data.firebase.FirebaseConfig;
import com.tuempresa.citasmedicas.data.firebase.FirestoreAppointmentRepository;
import com.tuempresa.citasmedicas.data.firebase.FirestoreDoctorRepository;
import com.tuempresa.citasmedicas.data.firebase.FirestoreFallback;
import com.tuempresa.citasmedicas.data.firebase.FirestorePatientRepository;
import com.tuempresa.citasmedicas.data.repository.AppointmentRepository;
import com.tuempresa.citasmedicas.data.repository.AuthRepository;
import com.tuempresa.citasmedicas.data.repository.DoctorRepository;
import com.tuempresa.citasmedicas.data.repository.PatientRepository;
import com.tuempresa.citasmedicas.domain.repository.IAppointmentRepository;
import com.tuempresa.citasmedicas.domain.repository.IAuthRepository;
import com.tuempresa.citasmedicas.domain.repository.IDoctorRepository;
import com.tuempresa.citasmedicas.domain.repository.IPatientRepository;
import com.tuempresa.citasmedicas.util.SessionManager;

/**
 * Raíz de composición: <b>el único sitio donde se decide qué implementación usa cada
 * repositorio</b>.
 * <p>
 * <b>Cómo funciona el interruptor.</b> {@link FirebaseConfig#isEnabled()} devuelve
 * {@code true} sólo si Gradle inyectó {@code FIREBASE_PROJECT_ID} y
 * {@code FIREBASE_API_KEY} (desde {@code local.properties} o variables de entorno).
 * Si falta cualquiera de los dos, todo cae a las implementaciones simuladas y la app
 * se comporta exactamente igual que antes de existir Firebase.
 * <p>
 * Eso tiene tres consecuencias prácticas:
 * <ul>
 *   <li><b>GitHub Actions y el APK del profesor</b> siguen funcionando sin
 *       configurar nada: compilan en modo mock.</li>
 *   <li><b>Nunca se suben claves</b> al repositorio: {@code local.properties} está
 *       en {@code .gitignore}.</li>
 *   <li><b>Se puede volver atrás</b> borrando una línea del archivo de propiedades,
 *       sin tocar código.</li>
 * </ul>
 * <p>
 * <b>Room no se sustituye nunca.</b> {@link #appointments(Context)} sigue devolviendo
 * el repositorio local: Room es la fuente de verdad de la UI (reactividad y offline).
 * Firestore se añadirá como sincronizador en segundo plano, no como reemplazo.
 */
public final class RepositoryProvider {

    private RepositoryProvider() {
        // Clase de utilidades: no se instancia.
    }

    /**
     * ¿Está Firebase configurado y activo?
     * <p>
     * Útil para que la UI pueda indicar el modo activo (por ejemplo, en Perfil).
     */
    public static boolean isUsingFirebase() {
        return FirebaseConfig.isEnabled();
    }

    /** Descripción del origen de datos activo: {@code "Mock"} o {@code "Firebase (...)"}. */
    @NonNull
    public static String describeDataSource() {
        return FirebaseConfig.describeMode();
    }

    /**
     * Autenticación.
     * <p>
     * Con Firebase configurado se usa {@link FirebaseAuthRepository} (REST de
     * Identity Toolkit). Si no, la validación local simulada de siempre.
     * <p>
     * <b>Degradación segura.</b> El remoto va envuelto en
     * {@link FirebaseAuthFallback}, que sólo recurre a la validación local si Firebase
     * indica un <i>problema de configuración</i> (proveedor de email sin activar, clave
     * de otro proyecto). Ante una contraseña incorrecta o un fallo de red propaga el
     * error: nunca se regala una sesión.
     */
    @NonNull
    public static IAuthRepository auth(@NonNull Context context) {
        if (FirebaseConfig.isEnabled()) {
            return FirebaseAuthFallback.wrap(new FirebaseAuthRepository(context),
                    new AuthRepository());
        }
        return new AuthRepository();
    }

    /**
     * Catálogo médico.
     * <p>
     * Con Firebase se leen las colecciones {@code doctors} y {@code specialties}.
     * Los <b>horarios disponibles</b> se siguen resolviendo localmente (no se migran
     * en esta fase), por eso el repositorio remoto recibe el local como respaldo.
     * <p>
     * <b>Respaldo automático.</b> El remoto va envuelto en {@link FirestoreFallback}:
     * si Firestore responde con error (base sin crear, reglas, sin red, cuota) o
     * devuelve una colección vacía, se sirven los datos locales. Así una incidencia
     * en la nube no deja las pantallas en blanco: se nota en el log y en el chip de
     * Perfil, pero la app sigue siendo demostrable.
     */
    @NonNull
    public static IDoctorRepository doctors(@NonNull Context context) {
        if (FirebaseConfig.isEnabled()) {
            Context app = context.getApplicationContext();
            return FirestoreFallback.doctors(
                    new FirestoreDoctorRepository(new DoctorRepository(), app),
                    new DoctorRepository());
        }
        return new DoctorRepository();
    }

    /**
     * Pacientes y su expediente.
     * <p>
     * Igual que el catálogo: Firestore con respaldo local automático.
     */
    @NonNull
    public static IPatientRepository patients(@NonNull Context context) {
        if (FirebaseConfig.isEnabled()) {
            return FirestoreFallback.patients(
                    new FirestorePatientRepository(context.getApplicationContext()),
                    new PatientRepository());
        }
        return new PatientRepository();
    }

    /**
     * Citas médicas.
     * <p>
     * <b>Room es la fuente de verdad, Firestore se añade encima.</b> Con Firebase
     * configurado se devuelve {@link FirestoreAppointmentRepository}, que guarda en
     * Room primero (reactividad inmediata y funcionamiento sin internet) y <i>además</i>
     * empuja la cita a la colección {@code appointments} de Firestore. Así las citas
     * que se crean en la app aparecen en la consola de Firebase, que es lo que se
     * espera de una app "conectada a la base de datos".
     * <p>
     * Sin credenciales se devuelve el repositorio puramente local: idéntico al
     * comportamiento anterior. La UI no cambia en ninguno de los dos casos, porque
     * ambos implementan {@link IAppointmentRepository}.
     */
    @NonNull
    public static IAppointmentRepository appointments(@NonNull Context context) {
        String ownerId = SessionManager.getInstance(context).getUserId();
        if (FirebaseConfig.isEnabled()) {
            return new FirestoreAppointmentRepository(context.getApplicationContext(),
                    ownerId);
        }
        return new AppointmentRepository(context.getApplicationContext(), ownerId);
    }

    /**
     * Guarda en Firestore el expediente que el paciente ya tiene <b>completo</b>.
     * <p>
     * El documento se identifica con el id del usuario en Firebase, así cada paciente
     * tiene un único expediente y volver a entrar no crea duplicados. Es una operación
     * <i>best-effort</i>: si falla (sin red o sin permisos) el perfil sigue mostrando
     * los datos de la sesión, así que la pantalla nunca se queda en blanco.
     * <p>
     * <b>Esta función NO lee Firestore.</b> Escribe lo que recibe. Por eso el perfil ya
     * no la llama a ciegas: primero lee el expediente remoto, lo fusiona con la sesión
     * ({@code ExpedienteMerge}) y sólo llega aquí cuando la fusión aporta algo nuevo.
     * La versión anterior la llamaba en cada visita al perfil con lo que hubiera en la
     * sesión, y como el login no trae el expediente, acababa escribiendo vacíos encima
     * de los datos buenos.
     *
     * @param user expediente ya fusionado (nunca vacío; el llamador lo garantiza)
     */
    public static void guardarExpediente(@NonNull Context context, @NonNull String userId,
                                         @NonNull com.tuempresa.citasmedicas.model.User user) {
        com.tuempresa.citasmedicas.model.Patient p =
                new com.tuempresa.citasmedicas.model.Patient();
        p.setId(userId);
        p.setFullName(user.getFullName());
        p.setEmail(user.getEmail());
        p.setPhone(user.getPhone());
        p.setAge(user.getAge());
        p.setBloodType(user.getBloodType());
        p.setInsurance(user.getInsurance());
        p.setAllergies(user.getAllergies());
        p.setCreatedAt(System.currentTimeMillis());
        guardarExpediente(context, p);
    }

    /**
     * Igual que la variante anterior, pero con el expediente ya fusionado.
     * <p>
     * Es la que usa el perfil: {@code ExpedienteMerge} devuelve un {@code Patient} que
     * combina lo que hay en Firestore con lo que hay en la sesión, de modo que lo que
     * se sube nunca es más pobre que lo que ya estaba.
     */
    public static void guardarExpediente(@NonNull Context context,
                                         @NonNull com.tuempresa.citasmedicas.model.Patient p) {
        if (p.getId() == null || p.getId().trim().isEmpty()) {
            return;
        }
        if (p.getFullName() == null || p.getFullName().trim().isEmpty()) {
            // Sin nombre no se escribe: la regla de `patients` lo exige para crear y, si
            // el documento ya existe, no hay nada que un vacío pueda mejorar.
            android.util.Log.w("RepositoryProvider",
                    "Se omite guardar el expediente: no tiene nombre");
            return;
        }
        patients(context).savePatient(p, new com.tuempresa.citasmedicas.domain.repository
                .RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                // Nada que hacer: el perfil ya está pintado con el resultado de la fusión.
            }

            @Override
            public void onError(String message) {
                // Best-effort: se registra sin romper la pantalla.
                android.util.Log.w("RepositoryProvider",
                        "No se pudo guardar el expediente en Firestore: " + message);
            }
        });
    }
}
