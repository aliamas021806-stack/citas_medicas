package com.tuempresa.citasmedicas.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.tuempresa.citasmedicas.model.User;
import com.tuempresa.citasmedicas.model.UserRole;

/**
 * Gestiona la sesión del usuario y su <b>expediente</b> persistidos con
 * SharedPreferences.
 * <p>
 * Guarda no sólo las credenciales básicas, sino también el teléfono, el grupo
 * sanguíneo, la aseguradora y las alergias que el paciente escribe al registrarse.
 * Antes esos datos se tomaban del mock y el perfil mostraba los de otro paciente.
 */
public class SessionManager {

    private static final String PREF_NAME = "citas_medicas_session";
    private static final String KEY_LOGGED = "logged_in";
    private static final String KEY_ID = "user_id";
    private static final String KEY_NAME = "user_name";
    private static final String KEY_LAST_NAME = "user_last_name";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_PHONE = "user_phone";
    private static final String KEY_AGE = "user_age";
    private static final String KEY_BLOOD = "user_blood_type";
    private static final String KEY_INSURANCE = "user_insurance";
    private static final String KEY_ALLERGIES = "user_allergies";
    private static final String KEY_ROLE = "user_role";
    private static final String KEY_DOCTOR_ID = "user_doctor_id";

    private final SharedPreferences prefs;
    private static SessionManager instance;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    /**
     * Guarda la sesión <b>sin borrar con vacíos lo que ya estaba guardado</b>.
     * <p>
     * <b>El fallo que corrige.</b> Reportado así: «al crear la cuenta se ven los datos,
     * pero al tercer o cuarto intento los datos se pierden, queda {@code fullName}
     * vacío y en {@code patients} varios atributos en blanco que no coinciden con los
     * que se ingresaron al registrarse».
     * <p>
     * La causa estaba aquí. El inicio de sesión <i>no</i> devuelve el expediente —el
     * formulario de acceso sólo pide correo y contraseña—, así que el {@link User} que
     * llega desde Firebase trae teléfono, edad, grupo sanguíneo, aseguradora y alergias
     * en blanco. Al guardarlo tal cual, cada inicio de sesión <b>sobrescribía con
     * vacíos</b> los datos que el paciente sí había escrito al registrarse. El perfil,
     * que se pinta desde la sesión, aparecía entonces vacío, y como acto seguido ese
     * estado vacío se copiaba a {@code patients}, el expediente de la nube se perdía
     * también. Un solo inicio de sesión bastaba para destruirlo para siempre.
     * <p>
     * <b>Regla.</b> Un dato en blanco nunca sustituye a uno que ya existía. El
     * identificador y el correo sí se escriben siempre (son la identidad de la cuenta),
     * y la contraseña no se guarda nunca.
     */
    public void saveSession(User user) {
        User previo = getUser();
        SharedPreferences.Editor editor = prefs.edit()
                .putBoolean(KEY_LOGGED, true)
                .putString(KEY_ID, user.getId())
                .putString(KEY_EMAIL, user.getEmail());

        // Nombre y apellidos: sólo se escriben si llegan con contenido.
        if (!isBlank(user.getFirstName())) {
            editor.putString(KEY_NAME, user.getFirstName());
            editor.putString(KEY_LAST_NAME, user.getLastName() != null ? user.getLastName() : "");
        } else if (previo == null) {
            editor.putString(KEY_NAME, user.getFirstName());
            editor.putString(KEY_LAST_NAME, user.getLastName());
        }

        // Expediente clínico: el login no lo trae, así que un vacío significa
        // «no lo sé», no «el paciente lo borró».
        escriturarSiHay(editor, KEY_PHONE, user.getPhone());
        escriturarSiHay(editor, KEY_BLOOD, user.getBloodType());
        escriturarSiHay(editor, KEY_INSURANCE, user.getInsurance());
        escriturarSiHay(editor, KEY_ALLERGIES, user.getAllergies());
        // La edad sigue la misma regla: 0 significa «no la sé», no «tiene cero años».
        if (user.getAge() > 0 || previo == null) {
            editor.putInt(KEY_AGE, user.getAge());
        }

        editor.putString(KEY_ROLE, user.getRole().getValue());
        editor.putString(KEY_DOCTOR_ID,
                user.getDoctorId() != null ? user.getDoctorId() : "");
        editor.apply();
    }

    /** Escribe la preferencia sólo si el valor trae contenido (no borra con vacío). */
    private void escriturarSiHay(SharedPreferences.Editor editor, String clave, String valor) {
        if (!isBlank(valor)) {
            editor.putString(clave, valor);
        }
    }

    /**
     * Copia a la sesión un expediente ya fusionado.
     * <p>
     * Lo usa el perfil cuando el documento de {@code patients} de Firestore aporta
     * datos que la sesión no tenía (por ejemplo, después de entrar en otro teléfono).
     * Igual que {@link #saveSession}, nunca escribe vacíos.
     */
    public void aplicarExpediente(@Nullable String fullName, @Nullable String phone, int age,
                                  @Nullable String bloodType, @Nullable String insurance,
                                  @Nullable String allergies) {
        SharedPreferences.Editor editor = prefs.edit();
        if (!isBlank(fullName)) {
            editor.putString(KEY_NAME, fullName.trim());
            editor.putString(KEY_LAST_NAME, "");
        }
        escriturarSiHay(editor, KEY_PHONE, phone);
        escriturarSiHay(editor, KEY_BLOOD, bloodType);
        escriturarSiHay(editor, KEY_INSURANCE, insurance);
        escriturarSiHay(editor, KEY_ALLERGIES, allergies);
        if (age > 0) {
            editor.putInt(KEY_AGE, age);
        }
        editor.apply();
    }

    /**
     * Guarda el rol del usuario cuando llega desde Firestore.
     * <p>
     * Se usa al iniciar sesión: el rol del servidor es el que manda, así que si un
     * administrador asciende a alguien, la app lo refleja en el siguiente acceso sin
     * necesidad de reinstalar.
     */
    public void updateRole(UserRole role, String doctorId) {
        prefs.edit()
                .putString(KEY_ROLE, (role != null ? role : UserRole.PATIENT).getValue())
                .putString(KEY_DOCTOR_ID, doctorId)
                .apply();
    }

    /** Rol del usuario en sesión. Sin sesión o sin dato, {@link UserRole#PATIENT}. */
    public UserRole getRole() {
        return UserRole.fromValue(prefs.getString(KEY_ROLE, UserRole.PATIENT.getValue()));
    }

    /**
     * Copia a la sesión los datos de la <b>ficha del médico</b>.
     * <p>
     * <b>El problema que resuelve.</b> Firebase Authentication no devuelve el nombre ni
     * la edad: al iniciar sesión sólo llega el correo. La sesión se quedaba con un
     * nombre derivado del correo («medico.demo01» → «Medico Demo01»), la edad en 0 y el
     * teléfono vacío, aunque la ficha tuviera «Ana Suárez», 35 años y su consultorio.
     * Con esto, la sesión refleja la ficha y el perfil muestra la verdad.
     * <p>
     * No se toca la contraseña ni nada de Firebase: sólo los datos de presentación.
     */
    public void aplicarFichaDeMedico(@Nullable String fullName, int age, @Nullable String phone) {
        SharedPreferences.Editor editor = prefs.edit();
        if (fullName != null && !fullName.trim().isEmpty()) {
            // El nombre de la ficha llega completo; se guarda como nombre y se vacía el
            // apellido para que `getFullName()` no lo duplique.
            editor.putString(KEY_NAME, fullName.trim());
            editor.putString(KEY_LAST_NAME, "");
        }
        if (age > 0) {
            editor.putInt(KEY_AGE, age);
        }
        if (phone != null && !phone.trim().isEmpty()) {
            editor.putString(KEY_PHONE, phone.trim());
        }
        editor.apply();
    }

    /** ¿Ya hay un teléfono guardado para esta cuenta? */
    public boolean hasPhone() {
        return !isBlank(prefs.getString(KEY_PHONE, ""));
    }

    /** Guarda sólo el teléfono (lo usa el médico al completar su ficha). */
    public void actualizarTelefono(@Nullable String phone) {
        prefs.edit().putString(KEY_PHONE, phone != null ? phone : "").apply();
    }

    /** Id del médico vinculado a esta cuenta (vacío si no lo es). */
    public String getDoctorId() {
        return prefs.getString(KEY_DOCTOR_ID, "");
    }

    /**
     * Actualiza sólo el expediente médico, sin tocar las credenciales.
     * <p>
     * Se usa cuando el perfil se rellena por primera vez o se edita.
     */
    public void updateMedicalRecord(String phone, String bloodType, String insurance,
                                    String allergies) {
        prefs.edit()
                .putString(KEY_PHONE, phone)
                .putString(KEY_BLOOD, bloodType)
                .putString(KEY_INSURANCE, insurance)
                .putString(KEY_ALLERGIES, allergies)
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED, false);
    }

    /**
     * Id del usuario en sesión, o {@code null} si no hay sesión.
     * <p>
     * Es la clave para filtrar las citas: cada paciente debe ver sólo las suyas.
     */
    public String getUserId() {
        if (!isLoggedIn()) {
            return null;
        }
        return prefs.getString(KEY_ID, null);
    }

    public User getUser() {
        if (!isLoggedIn()) {
            return null;
        }
        User user = new User(
                prefs.getString(KEY_ID, ""),
                prefs.getString(KEY_NAME, "Paciente"),
                prefs.getString(KEY_EMAIL, ""),
                prefs.getString(KEY_PHONE, ""),
                prefs.getInt(KEY_AGE, 0));
        user.setLastName(prefs.getString(KEY_LAST_NAME, ""));
        user.setBloodType(prefs.getString(KEY_BLOOD, ""));
        user.setInsurance(prefs.getString(KEY_INSURANCE, ""));
        user.setAllergies(prefs.getString(KEY_ALLERGIES, ""));
        user.setRole(UserRole.fromValue(prefs.getString(KEY_ROLE, UserRole.PATIENT.getValue())));
        user.setDoctorId(prefs.getString(KEY_DOCTOR_ID, ""));
        return user;
    }

    /**
     * ¿El expediente está completo?
     * <p>
     * Sirve para que el perfil no muestre huecos y para saber si hay que pedir los
     * datos antes de sincronizar con Firestore.
     */
    public boolean hasMedicalRecord() {
        return !isBlank(prefs.getString(KEY_PHONE, ""))
                && !isBlank(prefs.getString(KEY_BLOOD, ""));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}
