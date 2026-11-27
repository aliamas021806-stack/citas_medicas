package com.tuempresa.citasmedicas.data.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/**
 * API REST de <b>Cloud Firestore</b> (v1), definida con Retrofit.
 * <p>
 * <b>Java puro.</b> Igual que con Authentication, se usa REST en lugar del SDK
 * {@code firebase-firestore} (que arrastra {@code kotlin-stdlib} y
 * {@code kotlinx-coroutines}). Zero dependencias nuevas: Retrofit y Gson ya estaban.
 * <p>
 * <b>Forma de los datos.</b> Firestore no devuelve JSON plano: cada campo viene
 * envuelto en un objeto con un tipo ({@code stringValue}, {@code integerValue},
 * {@code timestampValue}...). Por eso los documentos se modelan como
 * {@code Map<String, Value>} y la conversión la hace {@code FirestoreMapper}.
 */
public interface FirestoreApi {

    /**
     * Lista los documentos de una colección.
     * <p>
     * {@code pageSize} evita traer colecciones enteras de golpe (Firestore devuelve
     * 20 por defecto).
     */
    @GET("{collection}")
    Call<DocumentList> listDocuments(@Path("collection") String collection);
    // Nota: la collection se pasa como path relativo a la base URL configurada en
    // FirebaseConfig.firestoreBaseUrl(), que ya incluye projects/{id}/databases/(default)/documents/

    /** Lee un documento concreto por su id. */
    @GET("{collection}/{documentId}")
    Call<FirestoreDocument> getDocument(@Path("collection") String collection,
                                        @Path("documentId") String documentId);

    /**
     * Crea un documento con id generado automáticamente por Firestore.
     * <p>
     * Es un POST a la colección: Firestore asigna el id y lo devuelve en {@code name}.
     */
    @POST("{collection}")
    Call<FirestoreDocument> createDocument(@Path("collection") String collection,
                                           @NonNull @Body FirestoreDocument body);

    /**
     * Consulta estructurada (equivalente a {@code where(...)}).
     * <p>
     * <b>Ruta correcta de la API REST.</b> {@code documents:runQuery} cuelga de la
     * <i>base de datos</i>, no de la colección: la colección viaja dentro del cuerpo, en
     * {@code structuredQuery.from[].collectionId}. La URL completa es
     * {@code .../databases/(default)/documents:runQuery} y la construye
     * {@link FirebaseConfig#firestoreQueryUrl()}.
     * <p>
     * <b>Por qué se recibe la URL entera con {@link Url} y no se compone con
     * {@code @Path}</b> (fallo corregido en la v6.4). La versión anterior declaraba
     * {@code @POST("./{collection}:runQuery")}. Retrofit valida <b>todos</b> los valores
     * de {@code @Path} contra la expresión regular de travesía de rutas
     * ({@code PATH_TRAVERSAL} en {@code retrofit2.RequestBuilder}): si el valor
     * sustituido empieza por {@code ./} o contiene {@code ../}, lanza
     * <i>"@Param parameters shouldn't perform path traversal ('.' or '..')"</i>
     * <b>antes de enviar la petición</b>. Como el {@code ./} formaba parte de la
     * plantilla, el valor final siempre empezaba por {@code ./} y la consulta
     * <b>nunca</b> salió del teléfono: la agenda aparecía siempre vacía.
     * <p>
     * Con {@link Url} no hay comprobación de travesía que pueda fallar, no depende de
     * cómo resuelva OkHttp una ruta relativa que empieza por dos puntos, y la URL queda
     * en un único sitio comprobable por una prueba.
     */
    @POST
    Call<List<QueryResult>> runQuery(@NonNull @Url String url,
                                     @NonNull @Body QueryRequest body);

    /**
     * Actualiza campos de un documento existente.
     * <p>
     * Se usa {@code PATCH} con {@code updateMask} para enviar <b>sólo</b> los campos
     * que cambian (por ejemplo el estado al cancelar una cita): sin la máscara,
     * Firestore reemplazaría el documento entero y se perderían los demás campos.
     */
    @PATCH("{collection}/{documentId}")
    Call<FirestoreDocument> updateDocument(@Path("collection") String collection,
                                           @Path("documentId") String documentId,
                                           @Query("updateMask.fieldPaths") List<String> updateMask,
                                           @NonNull @Body FirestoreDocument body);

    /** Borra un documento de Firestore. */
    @DELETE("{collection}/{documentId}")
    Call<Void> deleteDocument(@Path("collection") String collection,
                              @Path("documentId") String documentId);

    // ───────────────────────── Modelos de Firestore ─────────────────────────

    /** Respuesta de listar documentos. */
    class DocumentList {
        @SerializedName("documents")
        public List<FirestoreDocument> documents;
    }

    /** Un documento de Firestore. */
    class FirestoreDocument {
        /** Ruta completa: {@code projects/{p}/databases/(default)/documents/{col}/{id}} */
        @SerializedName("name")
        public String name;

        /** Campos del documento. */
        @SerializedName("fields")
        public Map<String, Value> fields;

        @SerializedName("createTime")
        public String createTime;

        @SerializedName("updateTime")
        public String updateTime;
    }

    /**
     * Un valor de Firestore.
     * <p>
     * Sólo se declaran los tipos que usa la app. Se usan envoltorios ({@link String},
     * {@link Long}, {@link Double}, {@link Boolean}) para poder distinguir "campo
     * ausente" de "campo con valor cero".
     */
    class Value {
        @SerializedName("stringValue")
        public String stringValue;

        @SerializedName("integerValue")
        public String integerValue;

        @SerializedName("doubleValue")
        public Double doubleValue;

        @SerializedName("booleanValue")
        public Boolean booleanValue;

        @SerializedName("timestampValue")
        public String timestampValue;

        @SerializedName("nullValue")
        public String nullValue;

        @SerializedName("arrayValue")
        public ArrayValue arrayValue;

        @SerializedName("mapValue")
        public MapValue mapValue;
    }

    class ArrayValue {
        @SerializedName("values")
        public List<Value> values;
    }

    class MapValue {
        @SerializedName("fields")
        public Map<String, Value> fields;
    }

    // ───────────────────────── Consultas ─────────────────────────

    /** Cuerpo de una consulta estructurada ({@code runQuery}). */
    class QueryRequest {
        @SerializedName("structuredQuery")
        public StructuredQuery structuredQuery;

        public QueryRequest(@NonNull StructuredQuery structuredQuery) {
            this.structuredQuery = structuredQuery;
        }
    }

    class StructuredQuery {
        @SerializedName("from")
        public List<CollectionSelector> from;

        @SerializedName("where")
        public CompositeFilter where;

        @SerializedName("limit")
        public Integer limit;

        public StructuredQuery(@NonNull String collectionId) {
            this.from = java.util.Collections.singletonList(new CollectionSelector(collectionId));
        }
    }

    class CollectionSelector {
        @SerializedName("collectionId")
        public String collectionId;

        public CollectionSelector(@NonNull String collectionId) {
            this.collectionId = collectionId;
        }
    }

    class CompositeFilter {
        @SerializedName("compositeFilter")
        public CompositeFilterBody compositeFilter;

        public CompositeFilter(@NonNull CompositeFilterBody compositeFilter) {
            this.compositeFilter = compositeFilter;
        }
    }

    class CompositeFilterBody {
        @SerializedName("op")
        public String op = "AND";

        @SerializedName("filters")
        public List<FieldFilter> filters;

        public CompositeFilterBody(@NonNull List<FieldFilter> filters) {
            this.filters = filters;
        }
    }

    class FieldFilter {
        @SerializedName("fieldFilter")
        public FieldFilterBody fieldFilter;

        public FieldFilter(@NonNull FieldFilterBody fieldFilter) {
            this.fieldFilter = fieldFilter;
        }
    }

    class FieldFilterBody {
        @SerializedName("field")
        public FieldReference field;

        @SerializedName("op")
        public String op;

        @SerializedName("value")
        public Value value;

        public FieldFilterBody(@NonNull String fieldPath, @NonNull String op,
                               @NonNull Value value) {
            this.field = new FieldReference(fieldPath);
            this.op = op;
            this.value = value;
        }
    }

    class FieldReference {
        @SerializedName("fieldPath")
        public String fieldPath;

        public FieldReference(@NonNull String fieldPath) {
            this.fieldPath = fieldPath;
        }
    }

    /** Resultado de {@code runQuery}: puede venir vacío o sin documento. */
    class QueryResult {
        @SerializedName("document")
        public FirestoreDocument document;

        @SerializedName("readTime")
        public String readTime;
    }

    // ───────────────────────── Constructores de valores ─────────────────────────

    /** Envuelve un texto como valor de Firestore. */
    @NonNull
    static Value ofString(@Nullable String s) {
        Value v = new Value();
        v.stringValue = s != null ? s : "";
        return v;
    }

    /** Envuelve un entero como valor de Firestore (viaja como texto). */
    @NonNull
    static Value ofInteger(long n) {
        Value v = new Value();
        v.integerValue = String.valueOf(n);
        return v;
    }

    /** Envuelve un decimal como valor de Firestore. */
    @NonNull
    static Value ofDouble(double d) {
        Value v = new Value();
        v.doubleValue = d;
        return v;
    }

    /** Envuelve un booleano como valor de Firestore. */
    @NonNull
    static Value ofBoolean(boolean b) {
        Value v = new Value();
        v.booleanValue = b;
        return v;
    }
}
