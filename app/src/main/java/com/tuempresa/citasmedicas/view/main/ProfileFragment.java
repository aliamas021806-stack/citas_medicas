package com.tuempresa.citasmedicas.view.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.tuempresa.citasmedicas.R;
import com.tuempresa.citasmedicas.data.RepositoryProvider;
import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.User;
import com.tuempresa.citasmedicas.util.ContadorDeCitas;
import com.tuempresa.citasmedicas.util.SessionManager;
import com.tuempresa.citasmedicas.viewmodel.AppointmentViewModel;

import java.util.List;

/**
 * Fragmento de perfil del paciente. Combina los datos de la sesión con la
 * información del paciente (incluida la EDAD) obtenida de la API mock.
 */
public class ProfileFragment extends Fragment {

    private AppointmentViewModel appointmentViewModel;
    private User currentUser;

    private TextView tvAvatar, tvName, tvEmail, tvAge, tvUpcoming, tvTotal, tvDataSource;
    private TextView tvInfoAge, tvInfoPhone, tvInfoBlood, tvInfoInsurance, tvInfoAllergies, tvInfoLoading;
    /** Tarjeta del expediente clínico: sólo se muestra a los pacientes. */
    private CardView cardExpediente;
    /** Tarjeta de la ficha profesional: sólo se muestra a los médicos. */
    private CardView cardFichaMedico;
    private TextView tvDoctorEspecialidad, tvDoctorHospital, tvDoctorTelefono;
    /** Evita pedir la agenda del médico más de una vez por visita al perfil. */
    private boolean medicoConsultado;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvAvatar = view.findViewById(R.id.tvAvatar);
        tvName = view.findViewById(R.id.tvName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvAge = view.findViewById(R.id.tvAge);
        tvDataSource = view.findViewById(R.id.tvDataSource);
        tvUpcoming = view.findViewById(R.id.tvUpcomingCount);
        tvTotal = view.findViewById(R.id.tvTotalCount);

        tvInfoAge = view.findViewById(R.id.tvInfoAge);
        tvInfoPhone = view.findViewById(R.id.tvInfoPhone);
        tvInfoBlood = view.findViewById(R.id.tvInfoBlood);
        tvInfoInsurance = view.findViewById(R.id.tvInfoInsurance);
        tvInfoAllergies = view.findViewById(R.id.tvInfoAllergies);
        tvInfoLoading = view.findViewById(R.id.tvInfoLoading);

        User user = SessionManager.getInstance(requireContext()).getUser();
        currentUser = user;
        if (user != null) {
            tvAvatar.setText(user.getInitials());
            tvName.setText(user.getFullName());
            tvEmail.setText(user.getEmail());
            if (user.getAge() > 0) {
                tvAge.setText(getResources().getQuantityString(
                        R.plurals.years, user.getAge(), user.getAge()));
            } else {
                tvAge.setText(R.string.age_not_registered);
            }
        }

        // Indicador del origen de datos: ayuda a verificar la conexión con Firebase.
        if (tvDataSource != null) {
            boolean firebase = com.tuempresa.citasmedicas.data.RepositoryProvider.isUsingFirebase();
            tvDataSource.setText(getString(
                    firebase ? R.string.data_source_firebase : R.string.data_source_mock,
                    com.tuempresa.citasmedicas.data.RepositoryProvider.describeDataSource()));
        }

        MaterialButton btnLogout = view.findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> logout());

        // Citas
        appointmentViewModel = new ViewModelProvider(this).get(AppointmentViewModel.class);
        appointmentViewModel.getAppointments().observe(getViewLifecycleOwner(), this::updateStats);

        cardExpediente = view.findViewById(R.id.cardExpediente);
        cardFichaMedico = view.findViewById(R.id.cardFichaMedico);
        tvDoctorEspecialidad = view.findViewById(R.id.tvDoctorEspecialidad);
        tvDoctorHospital = view.findViewById(R.id.tvDoctorHospital);
        tvDoctorTelefono = view.findViewById(R.id.tvDoctorTelefono);
        MaterialButton btnCompletarFicha = view.findViewById(R.id.btnCompletarFicha);
        if (btnCompletarFicha != null) {
            btnCompletarFicha.setOnClickListener(v -> abrirFormularioDeFicha());
        }

        // El perfil se pinta según el rol: un médico no tiene expediente clínico y un
        // administrador tampoco. Antes se les pintaba la misma tarjeta que a un paciente,
        // con grupo sanguíneo y aseguradora que nunca rellenaron.
        boolean esMedico = user != null && user.getRole() != null && user.getRole().isDoctor();
        boolean esAdmin = user != null && user.getRole() != null && user.getRole().isAdmin();
        if (cardFichaMedico != null) {
            cardFichaMedico.setVisibility(esMedico ? View.VISIBLE : View.GONE);
        }
        if (cardExpediente != null) {
            cardExpediente.setVisibility(
                    (esMedico || esAdmin) ? View.GONE : View.VISIBLE);
        }

        if (esMedico) {
            cargarFichaDelMedico();
            // Las tarjetas del médico se piden aquí de forma explícita. El observador de
            // arriba escucha las citas del PACIENTE (Room por ownerId), que para un médico
            // siempre está vacío: si se dejara sólo a ese observador, las dos cifras
            // quedarían en 0 aunque haya citas, que es justo lo que se reportó.
            cargarCitasDelMedico();
        } else {
            // El perfil del paciente se pinta en dos tiempos. Primero con lo que hay en
            // este teléfono (respuesta inmediata, funciona sin red) y después con el
            // resultado de fusionar el expediente de Firestore con la sesión. Antes se
            // pintaba sólo la sesión y se subía tal cual, así que un inicio de sesión
            // sin expediente vaciaba la ficha del paciente.
            renderPatientFromSession();
            sincronizarExpedienteConFirestore();
        }
    }

    /**
     * Trae la ficha del médico desde Firestore y la pinta.
     * <p>
     * <b>Por qué hay que leerla.</b> La sesión guarda lo que devolvió el login (correo y
     * poco más). La especialidad, el consultorio y el teléfono viven en {@code doctors};
     * sin esta lectura la tarjeta saldría con guiones y el médico no sabría qué le falta
     * por completar.
     */
    private void cargarFichaDelMedico() {
        final SessionManager session = SessionManager.getInstance(requireContext());
        final String doctorId = session.getDoctorId();
        if (doctorId == null || doctorId.trim().isEmpty()) {
            if (tvDoctorEspecialidad != null) {
                tvDoctorEspecialidad.setText(R.string.profile_sin_ficha);
            }
            return;
        }

        RepositoryProvider.doctors(requireContext().getApplicationContext())
                .getDoctorById(doctorId,
                        new com.tuempresa.citasmedicas.domain.repository
                                .RepositoryCallback<com.tuempresa.citasmedicas.model.Doctor>() {
                            @Override
                            public void onSuccess(
                                    com.tuempresa.citasmedicas.model.Doctor ficha) {
                                if (!isAdded() || ficha == null) {
                                    return;
                                }
                                renderFichaDeMedico(ficha);
                                // Se copia a la sesión para que el nombre y la edad del
                                // encabezado sean los de la ficha y no los del correo.
                                session.aplicarFichaDeMedico(ficha.getFullName(),
                                        ficha.getAge(), ficha.getPhone());
                                actualizarEncabezado();
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) {
                                    return;
                                }
                                // Sin red se mantienen los datos de la sesión: peor es
                                // dejar la tarjeta en blanco.
                                actualizarEncabezado();
                            }
                        });
    }

    /** Pinta especialidad, consultorio y teléfono de la ficha. */
    private void renderFichaDeMedico(
            @NonNull com.tuempresa.citasmedicas.model.Doctor ficha) {
        if (tvDoctorEspecialidad != null) {
            String esp = safe(ficha.getSpecialtyName());
            if (getString(R.string.value_placeholder).equals(esp)
                    && ficha.getSpecialtyId() != null
                    && !ficha.getSpecialtyId().trim().isEmpty()) {
                esp = ficha.getSpecialtyId();
            }
            tvDoctorEspecialidad.setText(esp);
        }
        if (tvDoctorHospital != null) {
            tvDoctorHospital.setText(safe(ficha.getHospital()));
        }
        if (tvDoctorTelefono != null) {
            tvDoctorTelefono.setText(safe(ficha.getPhone()));
        }
        MaterialButton btn = getView() != null
                ? getView().findViewById(R.id.btnCompletarFicha) : null;
        if (btn != null) {
            // El botón cambia de texto según falte algo o no: así el médico sabe si
            // tiene algo pendiente sin abrir el formulario.
            btn.setText(ficha.necesitaCompletarDatos()
                    ? R.string.profile_completar_ficha
                    : R.string.profile_editar_ficha);
        }
    }

    /** Vuelve a pintar avatar, nombre, correo y edad con lo que haya en la sesión. */
    private void actualizarEncabezado() {
        User user = SessionManager.getInstance(requireContext()).getUser();
        if (user == null || !isAdded()) {
            return;
        }
        currentUser = user;
        if (tvAvatar != null) {
            tvAvatar.setText(user.getInitials());
        }
        if (tvName != null) {
            tvName.setText(user.getFullName());
        }
        if (tvEmail != null) {
            tvEmail.setText(user.getEmail());
        }
        if (tvAge != null) {
            if (user.getAge() > 0) {
                tvAge.setText(getResources().getQuantityString(
                        R.plurals.years, user.getAge(), user.getAge()));
                tvAge.setVisibility(View.VISIBLE);
            } else {
                // Un médico del que no se conoce la edad no debe ver "Edad no
                // registrada" en su propio perfil: simplemente no se muestra.
                tvAge.setVisibility(View.GONE);
            }
        }
    }

    /**
     * Abre el formulario para que el médico complete su ficha (teléfono, consultorio,
     * reseña y tarifa).
     * <p>
     * <b>Es lo que cierra el círculo del alta.</b> El administrador crea la ficha con
     * el correo del médico; el médico entra con ese correo y aquí termina de rellenarla.
     * Sin esto último, la ficha se quedaba a medias para siempre.
     */
    private void abrirFormularioDeFicha() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        final String doctorId = SessionManager.getInstance(requireContext()).getDoctorId();
        if (doctorId == null || doctorId.trim().isEmpty()) {
            Toast.makeText(getContext(), R.string.profile_sin_ficha, Toast.LENGTH_LONG).show();
            return;
        }

        View form = LayoutInflater.from(getContext())
                .inflate(R.layout.dialog_ficha_medico, null);
        final android.widget.EditText etTelefono = form.findViewById(R.id.etFichaTelefono);
        final android.widget.EditText etHospital = form.findViewById(R.id.etFichaHospital);
        final android.widget.EditText etBio = form.findViewById(R.id.etFichaBio);
        final android.widget.EditText etTarifa = form.findViewById(R.id.etFichaTarifa);

        // Se precargan los valores que ya tenga la ficha: el formulario es para
        // completar, no para reescribir desde cero.
        if (tvDoctorTelefono != null) {
            etTelefono.setText(textoReal(tvDoctorTelefono.getText()));
        }
        if (tvDoctorHospital != null) {
            etHospital.setText(textoReal(tvDoctorHospital.getText()));
        }

        final androidx.appcompat.app.AlertDialog dialog =
                new androidx.appcompat.app.AlertDialog.Builder(getContext())
                        .setTitle(R.string.ficha_title)
                        .setMessage(R.string.ficha_subtitle)
                        .setView(form)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.ficha_guardar, null)
                        .create();

        dialog.setOnShowListener(d -> dialog.getButton(
                androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String telefono = etTelefono.getText().toString().trim();
                    if (telefono.isEmpty()) {
                        etTelefono.setError(getString(R.string.ficha_error_telefono));
                        return;
                    }
                    double tarifa = 0d;
                    try {
                        tarifa = Double.parseDouble(
                                etTarifa.getText().toString().trim().replace(",", "."));
                    } catch (NumberFormatException ignored) {
                        tarifa = 0d;
                    }
                    guardarFicha(doctorId, telefono, etHospital.getText().toString(),
                            etBio.getText().toString(), tarifa, dialog);
                }));
        dialog.show();
    }

    /** Envía los datos de la ficha y refresca la pantalla. */
    private void guardarFicha(@NonNull String doctorId, @NonNull String telefono,
                              @Nullable String hospital, @Nullable String bio,
                              double tarifa, @NonNull androidx.appcompat.app.AlertDialog dialog) {
        new com.tuempresa.citasmedicas.data.firebase.FirestoreUserRepository(requireContext())
                .actualizarMiFicha(doctorId, telefono, hospital, bio, tarifa,
                        new com.tuempresa.citasmedicas.data.firebase
                                .FirestoreUserRepository.FichaCallback() {
                            @Override
                            public void onOk() {
                                if (!isAdded()) {
                                    return;
                                }
                                dialog.dismiss();
                                // El teléfono se guarda también en la sesión para que el
                                // perfil no dependa de una segunda lectura a Firestore.
                                SessionManager.getInstance(requireContext())
                                        .actualizarTelefono(telefono);
                                if (tvDoctorTelefono != null) {
                                    tvDoctorTelefono.setText(telefono);
                                }
                                if (tvDoctorHospital != null && hospital != null
                                        && !hospital.trim().isEmpty()) {
                                    tvDoctorHospital.setText(hospital.trim());
                                }
                                Toast.makeText(getContext(), R.string.ficha_guardada,
                                        Toast.LENGTH_SHORT).show();
                                cargarFichaDelMedico();
                            }

                            @Override
                            public void onError(@NonNull String mensaje) {
                                if (!isAdded()) {
                                    return;
                                }
                                dialog.dismiss();
                                Toast.makeText(getContext(), mensaje, Toast.LENGTH_LONG).show();
                            }
                        });
    }

    /** Convierte el marcador "—" de la interfaz en cadena vacía. */
    @NonNull
    private String textoReal(@Nullable CharSequence cs) {
        if (cs == null) {
            return "";
        }
        String s = cs.toString().trim();
        return getString(R.string.value_placeholder).equals(s) ? "" : s;
    }

    /**
     * Pinta el expediente a partir de la sesión.
     * <p>
     * Es el primer trazo, con lo que ya está en el teléfono: así el perfil aparece
     * completo al instante y sigue siendo legible sin conexión. Después llega el
     * resultado de la fusión con Firestore ({@link #renderPatient(Patient)}) y, si
     * aporta algo, sustituye a este.
     */
    private void renderPatientFromSession() {
        if (currentUser == null) {
            return;
        }
        com.tuempresa.citasmedicas.model.Patient p =
                new com.tuempresa.citasmedicas.model.Patient();
        p.setId(currentUser.getId());
        p.setFullName(currentUser.getFullName());
        p.setEmail(currentUser.getEmail());
        p.setPhone(currentUser.getPhone());
        p.setAge(currentUser.getAge());
        p.setBloodType(currentUser.getBloodType());
        p.setInsurance(currentUser.getInsurance());
        p.setAllergies(currentUser.getAllergies());
        renderPatient(p);
    }

    /**
     * Pinta la tarjeta del expediente con los datos recibidos.
     * <p>
     * Recibe un {@link com.tuempresa.citasmedicas.model.Patient} y no un {@code User}
     * porque el perfil muestra el resultado de fusionar la sesión con el documento de
     * Firestore, y esa fusión ya no es un usuario: puede tener, por ejemplo, el teléfono
     * de la nube y la edad del teléfono.
     */
    private void renderPatient(@NonNull com.tuempresa.citasmedicas.model.Patient p) {
        if (tvInfoLoading != null) {
            tvInfoLoading.setVisibility(View.GONE);
        }
        int age = p.getAge() > 0 ? p.getAge() : 0;
        if (tvInfoAge != null) {
            tvInfoAge.setText(age > 0
                    ? getResources().getQuantityString(R.plurals.years, age, age)
                    : getString(R.string.value_placeholder));
        }
        if (tvInfoPhone != null) {
            tvInfoPhone.setText(safe(p.getPhone()));
        }
        if (tvInfoBlood != null) {
            tvInfoBlood.setText(safe(p.getBloodType()));
        }
        if (tvInfoInsurance != null) {
            tvInfoInsurance.setText(safe(p.getInsurance()));
        }
        if (tvInfoAllergies != null) {
            tvInfoAllergies.setText(safe(p.getAllergies()));
        }
    }

    /**
     * Trae el expediente remoto, lo fusiona con la sesión y decide si hay que guardar.
     * <p>
     * <b>El fallo que corrige.</b> Reportado así: «al crear la cuenta momentáneamente se
     * pueden ver los datos, pero al tercer o cuarto intento se pierden, queda
     * {@code fullName} vacío y en {@code patients} varios atributos en blanco que no
     * coinciden con los ingresados al registrarse».
     * <p>
     * Antes esto era una escritura a ciegas en cada visita al perfil: se construía un
     * {@code Patient} con lo que hubiera en la sesión y se subía. Como el inicio de
     * sesión no devuelve el expediente, la sesión llegaba vacía y la escritura borraba
     * el documento de la nube. Ahora se hace al revés:
     * <ol>
     *   <li>Se lee el expediente de Firestore.</li>
     *   <li>Se fusiona con la sesión ({@link ExpedienteMerge}): un dato en blanco nunca
     *       sustituye a uno que existe.</li>
     *   <li>Se pinta el resultado de la fusión, no la sesión sola.</li>
     *   <li>Sólo se guarda si la fusión aporta algo
     *       ({@link ExpedienteMerge#hayQueGuardar}). Un inicio de sesión normal, con el
     *       expediente ya completo en la nube, no genera ninguna escritura.</li>
     * </ol>
     * Si la lectura falla (sin red, 404 porque aún no existe) se mantiene lo pintado
     * desde la sesión y, si hay datos, se crea el documento.
     */
    private void sincronizarExpedienteConFirestore() {
        if (currentUser == null) {
            return;
        }
        // Sólo los pacientes tienen expediente clínico.
        if (currentUser.getRole() != null && currentUser.getRole().isDoctor()) {
            return;
        }
        if (currentUser.getRole() != null && currentUser.getRole().isAdmin()) {
            return;
        }
        final String userId = currentUser.getId();
        if (userId == null || userId.trim().isEmpty()) {
            return;
        }

        android.content.Context app = requireContext().getApplicationContext();
        RepositoryProvider.patients(app).getPatientById(userId,
                new com.tuempresa.citasmedicas.domain.repository
                        .RepositoryCallback<com.tuempresa.citasmedicas.model.Patient>() {
                    @Override
                    public void onSuccess(
                            com.tuempresa.citasmedicas.model.Patient remoto) {
                        if (!isAdded()) {
                            return;
                        }
                        aplicarFusion(remoto, userId);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) {
                            return;
                        }
                        // No hay expediente remoto (404) o no se pudo leer. Se intenta
                        // crearlo sólo si la sesión tiene datos con los que hacerlo;
                        // `guardarExpediente` ya descarta los expedientes sin nombre.
                        aplicarFusion(null, userId);
                    }
                });
    }

    /**
     * Aplica el resultado de fusionar el expediente remoto con la sesión: lo pinta, lo
     * copia a la sesión y lo guarda únicamente si aporta algo nuevo.
     *
     * @param remoto expediente de Firestore, o {@code null} si no existía o no se pudo
     *               leer
     */
    private void aplicarFusion(@Nullable com.tuempresa.citasmedicas.model.Patient remoto,
                               @NonNull String userId) {
        if (currentUser == null) {
            return;
        }
        com.tuempresa.citasmedicas.model.Patient fusionado =
                com.tuempresa.citasmedicas.data.firebase.ExpedienteMerge
                        .fusionar(remoto, currentUser);

        // 1) Pintar lo fusionado. Es lo que el paciente debe ver: el mejor dato
        //    disponible entre su teléfono y la nube.
        renderPatient(fusionado);
        actualizarEncabezadoConExpediente(fusionado);

        // 2) Copiar a la sesión para que el resto de la app (y la próxima apertura)
        //    vea los mismos datos sin depender de otra lectura.
        SessionManager.getInstance(requireContext()).aplicarExpediente(
                fusionado.getFullName(), fusionado.getPhone(), fusionado.getAge(),
                fusionado.getBloodType(), fusionado.getInsurance(),
                fusionado.getAllergies());

        // 3) Guardar sólo si la fusión mejora el documento remoto.
        if (com.tuempresa.citasmedicas.data.firebase.ExpedienteMerge
                .hayQueGuardar(remoto, fusionado)) {
            fusionado.setId(userId);
            RepositoryProvider.guardarExpediente(
                    requireContext().getApplicationContext(), fusionado);
            if (fusiónCorrigeNombre(remoto, fusionado)) {
                // El documento de rol también se quedó sin nombre en las cuentas
                // antiguas; se repara en cuanto se conoce, sin tocar el rol.
                repararNombreEnElPerfilDeRol(userId, fusionado.getFullName());
            }
        }
    }

    /** ¿La fusión recupera un nombre que el documento remoto había perdido? */
    private boolean fusiónCorrigeNombre(
            @Nullable com.tuempresa.citasmedicas.model.Patient remoto,
            @NonNull com.tuempresa.citasmedicas.model.Patient fusionado) {
        boolean sinNombreRemoto = remoto == null
                || remoto.getFullName() == null
                || remoto.getFullName().trim().isEmpty();
        return sinNombreRemoto
                && fusionado.getFullName() != null
                && !fusionado.getFullName().trim().isEmpty();
    }

    /** Pide al repositorio de rol que rellene el {@code fullName} vacío de {@code /users}. */
    private void repararNombreEnElPerfilDeRol(@NonNull String userId,
                                              @Nullable String nombre) {
        if (nombre == null || nombre.trim().isEmpty() || currentUser == null) {
            return;
        }
        new com.tuempresa.citasmedicas.data.firebase
                .FirestoreUserRepository(requireContext())
                .repararNombreDePerfil(userId, nombre,
                        new com.tuempresa.citasmedicas.data.firebase
                                .FirestoreUserRepository.RoleCallback() {
                            @Override
                            public void onRole(
                                    @NonNull com.tuempresa.citasmedicas.model.UserRole role,
                                    @Nullable String doctorId) {
                                // No cambia nada visible: el expediente ya está pintado.
                            }

                            @Override
                            public void onFallback(@NonNull String motivo) {
                                // Best-effort: si falla, la próxima sesión lo reintenta.
                            }
                        });
    }

    /** Vuelve a pintar nombre, avatar y edad con el expediente fusionado. */
    private void actualizarEncabezadoConExpediente(
            @NonNull com.tuempresa.citasmedicas.model.Patient p) {
        if (!isAdded()) {
            return;
        }
        User user = SessionManager.getInstance(requireContext()).getUser();
        if (user == null) {
            return;
        }
        currentUser = user;
        if (tvAvatar != null) {
            tvAvatar.setText(user.getInitials());
        }
        if (tvName != null) {
            tvName.setText(user.getFullName());
        }
        if (tvEmail != null) {
            tvEmail.setText(user.getEmail());
        }
        if (tvAge != null) {
            if (p.getAge() > 0) {
                tvAge.setText(getResources().getQuantityString(
                        R.plurals.years, p.getAge(), p.getAge()));
                tvAge.setVisibility(View.VISIBLE);
            } else {
                tvAge.setVisibility(View.GONE);
            }
        }
    }

    private String safe(String s) {
        if (s == null || s.trim().isEmpty()) {
            return getString(R.string.value_placeholder);
        }
        return s;
    }

    /**
     * Rellena las dos tarjetas del perfil.
     * <p>
     * <b>El fallo que corrige.</b> Las tarjetas se buscaban con {@code findViewById} y
     * nunca se volvían a escribir, así que el perfil mostraba <b>0 y 0</b> siempre. Y,
     * aunque se hubieran rellenado, el dato salía del sitio equivocado: este
     * {@code LiveData} observa las citas del <b>paciente</b> guardadas en el teléfono
     * ({@code ownerId} = usuario en sesión), que para un médico siempre está vacío. Por
     * eso la doctora con una cita confirmada para el 28 veía «0 próximas».
     * <p>
     * Ahora cada rol cuenta lo suyo: el médico su agenda (desde Firestore, como la
     * pantalla «Mi Agenda»), el paciente sus propias citas. En los dos casos la cuenta
     * la hace {@link ContadorDeCitas}, que separa <b>próximas</b> (días futuros) de
     * <b>de hoy</b> e ignora canceladas y atendidas.
     */
    private void updateStats(List<Appointment> list) {
        boolean esMedico = currentUser != null && currentUser.getRole() != null
                && currentUser.getRole().isDoctor();
        if (esMedico) {
            // La agenda del médico la pide cargarCitasDelMedico() desde onViewCreated.
            // Este observador sólo trae las citas del paciente guardadas en el teléfono.
            return;
        }
        pintarResumen(ContadorDeCitas.resumir(list));
    }

    /**
     * Cuenta las citas del médico desde Firestore.
     * <p>
     * No se usa {@link AppointmentViewModel} porque ese ViewModel observa Room filtrado
     * por {@code ownerId}, que es el identificador del paciente. La agenda del médico
     * vive en Firestore bajo su {@code doctorId}: es la misma fuente que usa la pantalla
     * «Mi Agenda», así que las dos cifras coinciden con lo que se ve ahí.
     */
    private void cargarCitasDelMedico() {
        if (!isAdded()) {
            return;
        }
        String doctorId = SessionManager.getInstance(requireContext()).getDoctorId();
        if (doctorId == null || doctorId.trim().isEmpty()) {
            // Sin ficha vinculada no hay citas que contar. Se deja 0 y no se inventa.
            pintarResumen(new ContadorDeCitas.Resumen(0, 0));
            return;
        }
        if (medicoConsultado) {
            return;     // ya se pidió en esta visita al perfil
        }
        medicoConsultado = true;

        new com.tuempresa.citasmedicas.data.firebase.FirestoreDoctorAgendaRepository(
                requireContext().getApplicationContext())
                .cargarAgenda(doctorId,
                        new com.tuempresa.citasmedicas.data.firebase
                                .FirestoreDoctorAgendaRepository.AgendaCallback() {
                            @Override
                            public void onAgenda(@NonNull List<Appointment> citas,
                                                 boolean desdeNube,
                                                 @Nullable String aviso) {
                                if (!isAdded()) {
                                    return;
                                }
                                // Las citas llegan con independencia de que Firestore
                                // haya avisado de un problema de permisos o de red: si
                                // es el respaldo local, es lo único que hay y vale más
                                // que mostrar un 0 que no es cierto.
                                pintarResumen(ContadorDeCitas.resumir(citas));
                            }

                            @Override
                            public void onError(@NonNull String mensaje) {
                                if (!isAdded()) {
                                    return;
                                }
                                pintarResumen(new ContadorDeCitas.Resumen(0, 0));
                            }
                        });
    }

    /** Escribe las dos cifras en sus tarjetas. */
    private void pintarResumen(@NonNull ContadorDeCitas.Resumen resumen) {
        if (tvUpcoming != null) {
            tvUpcoming.setText(String.valueOf(resumen.proximas));
        }
        if (tvTotal != null) {
            tvTotal.setText(String.valueOf(resumen.deHoy));
        }
    }

    private void logout() {
        SessionManager.getInstance(requireContext()).logout();
        // Se cierra la base local para que el siguiente usuario que entre abra una
        // instancia limpia y no pueda ver en memoria las citas del anterior.
        com.tuempresa.citasmedicas.data.local.AppDatabase.reset();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).goToLogin();
        }
    }
}
