package com.tuempresa.citasmedicas.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.domain.repository.IPatientRepository;
import com.tuempresa.citasmedicas.domain.repository.RepositoryCallback;
import com.tuempresa.citasmedicas.model.Patient;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Repositorio de pacientes contra <b>Cloud Firestore</b> (REST).
 * <p>
 * Implementa {@link IPatientRepository}. {@code PatientViewModel} y la pantalla de
 * perfil no cambian.
 */
public class FirestorePatientRepository implements IPatientRepository {

    private final FirestoreApi api;

    /**
     * @param context contexto de aplicación, necesario para enviar el {@code idToken}
     *                del usuario en las peticiones (ver {@code AuthHeaderInterceptor}).
     */
    public FirestorePatientRepository(@NonNull android.content.Context context) {
        this.api = FirestoreClient.getApi(context.getApplicationContext());
    }

    /**
     * Constructor sin contexto.
     * <p>
     * No puede leer el token, así que con reglas endurecidas las peticiones serán
     * rechazadas. Se conserva por compatibilidad.
     *
     * @deprecated usar {@link #FirestorePatientRepository(android.content.Context)}
     */
    @Deprecated
    public FirestorePatientRepository() {
        this.api = FirestoreClient.getApi();
    }

    @Override
    public void getPatients(@NonNull final RepositoryCallback<List<Patient>> callback) {
        api.listDocuments(FirebaseConfig.COLLECTION_PATIENTS)
                .enqueue(new retrofit2.Callback<FirestoreApi.DocumentList>() {
                    @Override
                    public void onResponse(@NonNull Call<FirestoreApi.DocumentList> call,
                                           @NonNull Response<FirestoreApi.DocumentList> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Patient> lista =
                                    FirestoreMapper.toPatients(response.body().documents);
                            if (lista.isEmpty()) {
                                callback.onError("La colección 'patients' está vacía en Firestore");
                                return;
                            }
                            callback.onSuccess(lista);
                        } else {
                            callback.onError(mensajeDeError(response.code(),
                                    FirebaseErrors.cuerpoDeError(response)));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FirestoreApi.DocumentList> call,
                                          @NonNull Throwable t) {
                        callback.onError(mensajeDeRed(t));
                    }
                });
    }

    @Override
    public void getPatientById(@NonNull String patientId,
                               @NonNull final RepositoryCallback<Patient> callback) {
        api.getDocument(FirebaseConfig.COLLECTION_PATIENTS, patientId)
                .enqueue(new retrofit2.Callback<FirestoreApi.FirestoreDocument>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<FirestoreApi.FirestoreDocument> call,
                            @NonNull Response<FirestoreApi.FirestoreDocument> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Patient p = FirestoreMapper.toPatient(response.body());
                            if (p == null) {
                                callback.onError("No se encontró el paciente solicitado");
                                return;
                            }
                            callback.onSuccess(p);
                        } else {
                            callback.onError(mensajeDeError(response.code(),
                                    FirebaseErrors.cuerpoDeError(response)));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FirestoreApi.FirestoreDocument> call,
                                          @NonNull Throwable t) {
                        callback.onError(mensajeDeRed(t));
                    }
                });
    }

    /**
     * Guarda el expediente en Firestore.
     * <p>
     * Usa {@code PATCH} con {@code updateMask.fieldPaths} para no perder campos: sin
     * la máscara, Firestore <b>reemplaza</b> el documento completo y borraría los
     * campos que no se envían.
     * <p>
     * Estrategia: primero se intenta actualizar (el caso normal, el paciente ya
     * existe); si responde 404 se crea.
     */
    @Override
    public void savePatient(@NonNull final Patient patient,
                            @NonNull final RepositoryCallback<Void> callback) {
        if (patient == null || patient.getId() == null || patient.getId().trim().isEmpty()) {
            callback.onError("El expediente no tiene identificador de paciente");
            return;
        }
        final String id = patient.getId().trim();
        final Map<String, FirestoreApi.Value> campos = aCampos(patient);

        // Sin nombre no se crea nada: la regla de `patients` exige `fullName` y, sobre
        // todo, un documento vacío en la nube no aporta y sí confunde (parece que el
        // paciente borró sus datos).
        final boolean tieneNombre = campos.containsKey("fullName");

        api.updateDocument(FirebaseConfig.COLLECTION_PATIENTS, id,
                        new java.util.ArrayList<>(campos.keySet()), documentoCon(campos))
                .enqueue(new retrofit2.Callback<FirestoreApi.FirestoreDocument>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<FirestoreApi.FirestoreDocument> call,
                            @NonNull Response<FirestoreApi.FirestoreDocument> response) {
                        if (response.isSuccessful()) {
                            callback.onSuccess(null);
                        } else if (response.code() == 404 && tieneNombre) {
                            crear(id, campos, callback);
                        } else if (response.code() == 404) {
                            callback.onError("El expediente no tiene nombre: no se creó");
                        } else {
                            callback.onError(mensajeDeError(response.code(),
                                    FirebaseErrors.cuerpoDeError(response)));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FirestoreApi.FirestoreDocument> call,
                                          @NonNull Throwable t) {
                        callback.onError(mensajeDeRed(t));
                    }
                });
    }

    /** Crea el documento del expediente cuando aún no existía. */
    private void crear(@NonNull String id,
                       @NonNull Map<String, FirestoreApi.Value> campos,
                       @NonNull final RepositoryCallback<Void> callback) {
        api.createDocument(FirebaseConfig.COLLECTION_PATIENTS + "/" + id,
                        documentoCon(campos))
                .enqueue(new retrofit2.Callback<FirestoreApi.FirestoreDocument>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<FirestoreApi.FirestoreDocument> call,
                            @NonNull Response<FirestoreApi.FirestoreDocument> response) {
                        if (response.isSuccessful()) {
                            callback.onSuccess(null);
                        } else {
                            callback.onError(mensajeDeError(response.code(),
                                    FirebaseErrors.cuerpoDeError(response)));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<FirestoreApi.FirestoreDocument> call,
                                          @NonNull Throwable t) {
                        callback.onError(mensajeDeRed(t));
                    }
                });
    }

    /** Envuelve los campos en el documento que espera la API REST. */
    @NonNull
    private FirestoreApi.FirestoreDocument documentoCon(
            @NonNull Map<String, FirestoreApi.Value> campos) {
        FirestoreApi.FirestoreDocument doc = new FirestoreApi.FirestoreDocument();
        doc.fields = campos;
        return doc;
    }

    /**
     * Convierte el expediente al formato de campos de Firestore.
     * <p>
     * Se usa el mismo nombre de campo que ya existe en la colección {@code patients}
     * para no romper los documentos anteriores.
     * <p>
     * <b>Sólo se envían los datos que existen.</b> {@code savePatient} hace un
     * {@code PATCH} con {@code updateMask}, y la máscara sale de las claves de este
     * mapa: si un campo no aparece aquí, Firestore lo deja <i>intacto</i>. Antes se
     * enviaban todos siempre, incluidos los vacíos, así que un guardado desde una
     * sesión que no conocía el expediente (el login no lo devuelve) <b>borraba</b> el
     * teléfono, el grupo sanguíneo, la aseguradora y las alergias que el paciente había
     * escrito al registrarse. Ese era el «quedan varios atributos en blanco y no
     * coinciden con los datos ingresados» que se reportó.
     * <p>
     * El correo sí se envía siempre: es la identidad del documento y nunca es un dato
     * clínico que pueda «perderse».
     */
    @NonNull
    public static Map<String, FirestoreApi.Value> aCampos(@NonNull Patient p) {
        Map<String, FirestoreApi.Value> f = new java.util.HashMap<>();
        if (!isBlank(p.getFullName())) {
            f.put("fullName", FirestoreApi.ofString(p.getFullName().trim()));
        }
        f.put("email", FirestoreApi.ofString(p.getEmail() != null ? p.getEmail() : ""));
        if (!isBlank(p.getPhone())) {
            f.put("phone", FirestoreApi.ofString(p.getPhone().trim()));
        }
        if (p.getAge() > 0) {
            f.put("age", FirestoreApi.ofInteger(p.getAge()));
        }
        if (!isBlank(p.getBloodType())) {
            f.put("bloodType", FirestoreApi.ofString(p.getBloodType().trim()));
        }
        if (!isBlank(p.getInsurance())) {
            f.put("insurance", FirestoreApi.ofString(p.getInsurance().trim()));
        }
        if (!isBlank(p.getAllergies())) {
            f.put("allergies", FirestoreApi.ofString(p.getAllergies().trim()));
        }
        return f;
    }

    /** ¿El dato está vacío? Un vacío nunca debe viajar: borraría lo que ya había. */
    private static boolean isBlank(@Nullable String s) {
        return s == null || s.trim().isEmpty();
    }

    @NonNull
    private String mensajeDeError(int httpCode, @Nullable String jsonError) {
        String detalle = FirebaseErrors.describirErrorFirestore(httpCode, jsonError);
        if (!detalle.isEmpty() && !detalle.equals(jsonError == null ? "" : jsonError.trim())) {
            return detalle;
        }
        switch (httpCode) {
            case 401:
            case 403:
                return "Firestore ha rechazado la lectura (" + httpCode
                        + "). Revisa las Reglas de seguridad de 'patients'";
            case 404:
                return "No se encontró la colección 'patients' en Firestore (404)";
            case 429:
                return "Demasiadas peticiones a Firestore (429). Espera unos segundos";
            default:
                return "Firestore respondió con HTTP " + httpCode + " al leer pacientes";
        }
    }

    @NonNull
    private String mensajeDeRed(@NonNull Throwable t) {
        String causa = t.getMessage() != null ? t.getMessage() : "";
        if (causa.contains("Unable to resolve host") || causa.contains("UnknownHost")) {
            return "Sin conexión a internet: no se pudo contactar con Firestore";
        }
        return "Error de conexión con Firestore: " + causa;
    }
}
