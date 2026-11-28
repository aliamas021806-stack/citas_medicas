package com.tuempresa.citasmedicas.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tuempresa.citasmedicas.data.firebase.FirestoreDoctorAgendaRepository;
import com.tuempresa.citasmedicas.model.Appointment;
import com.tuempresa.citasmedicas.model.AppointmentStatus;
import com.tuempresa.citasmedicas.util.Resource;
import com.tuempresa.citasmedicas.util.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * ViewModel de la <b>agenda del médico</b>: las citas que le tocan hoy.
 * <p>
 * A diferencia del ViewModel del paciente, aquí no se observa Room: la fuente es
 * Firestore, porque un paciente puede haber agendado desde otro teléfono y esa cita
 * no existe en la base local del consultorio. Room queda como respaldo cuando no hay
 * red (lo resuelve {@link FirestoreDoctorAgendaRepository}).
 */
public class DoctorAgendaViewModel extends AndroidViewModel {

    private final FirestoreDoctorAgendaRepository repositorio;

    private final MutableLiveData<Resource<List<Appointment>>> agenda = new MutableLiveData<>();
    /**
     * Citas pendientes de atender (las de hoy primero).
     * <p>
     * Va en un LiveData aparte de {@link #atendidas} porque la pantalla las pinta en dos
     * secciones: lo que falta por resolver arriba y el histórico del día abajo. Si
     * fueran una sola lista, una cita ya atendida de las 09:00 empujaría hacia abajo la
     * de las 12:00 que aún hay que ver.
     */
    private final MutableLiveData<List<Appointment>> pendientes = new MutableLiveData<>();
    /** Citas ya atendidas del día consultado. */
    private final MutableLiveData<List<Appointment>> atendidasS = new MutableLiveData<>();
    /**
     * Citas <b>canceladas</b> del día consultado.
     * <p>
     * No se pintan como tarjetas (una cita cancelada no pide trabajo), pero se cuentan
     * para que el estado vacío pueda decir la verdad: «este día no tiene citas» y «la
     * cita de este día está cancelada» son cosas distintas. Confundirlas fue el motivo
     * del reporte de la v6.6.
     */
    private final MutableLiveData<Integer> canceladasDelDia = new MutableLiveData<>(0);
    /** Fecha del día que se está mostrando, en formato {@code yyyy-MM-dd}. */
    private final MutableLiveData<String> dia = new MutableLiveData<>();
    /** {@code true} si los datos vienen de Firestore y no del respaldo local. */
    private final MutableLiveData<Boolean> deNube = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<String> doctorId = new MutableLiveData<>();
    /** Último error al cambiar el estado de una cita. */
    private final MutableLiveData<String> errorEstado = new MutableLiveData<>();
    /**
     * Aviso de que Firestore <b>no dejó leer</b> la agenda (distinto de «no hay citas»).
     * <p>
     * Sin esto, una cuenta sin ficha vinculada veía «No tienes citas este día» y el
     * usuario no tenía forma de saber que el problema era de permisos.
     */
    private final MutableLiveData<String> avisoLectura = new MutableLiveData<>();
    /**
     * Sugerencia cuando el día consultado está vacío pero el médico <b>sí tiene citas</b>
     * en otras fechas.
     * <p>
     * <b>Por qué existe.</b> La agenda trae todas las citas del médico y filtra el día en
     * memoria. Si el paciente agendó para el 27 y el teléfono muestra el 27, la lista
     * sale — pero si el filtro falla por un formato de fecha distinto (o el médico está
     * mirando otro día sin darse cuenta), antes sólo veía «No tienes citas este día», que
     * es falso. Con esto la pantalla dice cuántas citas hay y en qué fecha está la
     * próxima, y el usuario puede navegar a ella.
     */
    private final MutableLiveData<String> otrasFechas = new MutableLiveData<>();

    /** Todas las citas del médico (sin filtrar por día), ya ordenadas. */
    private List<Appointment> todas = new ArrayList<>();

    public DoctorAgendaViewModel(@NonNull Application application) {
        super(application);
        this.repositorio = new FirestoreDoctorAgendaRepository(application.getApplicationContext());
        this.dia.setValue(hoy());
    }

    public LiveData<Resource<List<Appointment>>> getAgenda() {
        return agenda;
    }

    /** Citas pendientes de atender, con las del día consultado primero. */
    public LiveData<List<Appointment>> getPendientes() {
        return pendientes;
    }

    /** Citas ya atendidas del día consultado. */
    public LiveData<List<Appointment>> getAtendidas() {
        return atendidasS;
    }

    /**
     * Cuántas citas del día consultado están <b>canceladas</b>.
     * <p>
     * La pantalla lo usa para explicar el día vacío: si hay una cita y no se ve ninguna
     * tarjeta, el usuario tiene que saber que está cancelada y no que la app la ha
     * perdido.
     */
    public LiveData<Integer> getCanceladasDelDia() {
        return canceladasDelDia;
    }

    public LiveData<String> getDia() {
        return dia;
    }

    public LiveData<Boolean> getDeNube() {
        return deNube;
    }

    public LiveData<String> getDoctorId() {
        return doctorId;
    }

    /** Fecha de hoy en el formato que usa la app para las citas. */
    @NonNull
    public static String hoy() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /**
     * Carga la agenda del médico en sesión.
     * <p>
     * El {@code doctorId} se toma de la sesión (lo escribe el resolutor de rol al
     * iniciar sesión). Si no hay vínculo, se informa con un mensaje claro en lugar de
     * mostrar una pantalla vacía sin explicación.
     */
    public void cargar() {
        String id = SessionManager.getInstance(getApplication()).getDoctorId();
        if (id == null || id.trim().isEmpty()) {
            agenda.setValue(Resource.error(
                    "Esta cuenta no está vinculada a ningún médico. "
                            + "Pide a un administrador que registre tu correo."));
            return;
        }
        doctorId.setValue(id);

        agenda.setValue(Resource.loading());
        avisoLectura.setValue(null);
        repositorio.cargarAgenda(id, new FirestoreDoctorAgendaRepository.AgendaCallback() {
            @Override
            public void onAgenda(@NonNull List<Appointment> citas, boolean desdeNube,
                                 @Nullable String aviso) {
                deNube.setValue(desdeNube);
                todas = citas;
                avisoLectura.setValue(aviso);
                publicarDelDia();
            }

            @Override
            public void onError(@NonNull String mensaje) {
                agenda.setValue(Resource.error(mensaje));
            }
        });
    }

    /** Cambia el día que se está consultando (navegación día anterior / siguiente). */
    public void seleccionarDia(@NonNull String nuevoDia) {
        dia.setValue(nuevoDia);
        publicarDelDia();
    }

    /** Recalcula lo que se muestra para el día seleccionado. */
    private void publicarDelDia() {
        String actual = dia.getValue() != null ? dia.getValue() : hoy();
        List<Appointment> delDia = FirestoreDoctorAgendaRepository.deHoy(todas, actual);

        // Tres grupos explícitos, todos acotados al día consultado. Antes las pendientes
        // no se filtraban por fecha, así que abrir el 27 mostraba la cita del 28: el
        // médico veía un día que no era el que tenía delante.
        pendientes.setValue(FirestoreDoctorAgendaRepository.pendientes(todas, actual));
        atendidasS.setValue(FirestoreDoctorAgendaRepository.atendidas(todas, actual));
        canceladasDelDia.setValue(
                FirestoreDoctorAgendaRepository.canceladas(todas, actual).size());
        otrasFechas.setValue(sugerenciaDeOtrasFechas(delDia, todas, actual));

        // La señal de «carga terminada» va la última a propósito: la pantalla repinta
        // con las tres listas ya actualizadas, así no se ve un fotograma con los datos
        // del día anterior al cambiar de fecha.
        agenda.setValue(Resource.success(delDia));
    }

    /**
     * Si el día consultado está vacío pero el médico tiene citas <b>pendientes</b> en
     * otras fechas, explica cuántas y cuál es la más próxima.
     * <p>
     * Evita el mensaje engañoso «No tienes citas este día» cuando la agenda sí tiene
     * contenido: es lo que se reportó (la doctora Carmen tenía una cita confirmada y su
     * pantalla decía que no tenía ninguna).
     * <p>
     * <b>Sólo cuentan las citas que requieren trabajo.</b> Desde la v6.6 se descartan las
     * canceladas y las ya atendidas: si el médico cancela la cita del día, la pantalla
     * debe decir que ese día no tiene nada, no mandarle a otra fecha por una cita que ya
     * no existe. Una cita cancelada en <i>otro</i> día tampoco es una sugerencia útil.
     * <p>
     * Y sólo se sugieren fechas <b>distintas</b> a la consultada: repetir la misma fecha
     * («tienes 0 citas el 27, la más próxima el 27») no aportaría nada.
     *
     * @return el texto a mostrar, o {@code null} si no hay nada que sugerir
     */
    @Nullable
    static String sugerenciaDeOtrasFechas(@Nullable List<Appointment> delDia,
                                          @Nullable List<Appointment> todas,
                                          @NonNull String diaConsultado) {
        if (delDia != null && !delDia.isEmpty()) {
            return null;    // el día tiene contenido: no hay nada que sugerir
        }
        if (todas == null || todas.isEmpty()) {
            return null;
        }
        // Sólo se cuenta lo que sigue pendiente y cae en otra fecha.
        List<Appointment> candidatas = new ArrayList<>();
        for (Appointment a : todas) {
            if (a == null || a.getDate() == null || a.getDate().trim().isEmpty()) {
                continue;
            }
            AppointmentStatus estado = a.getStatus() != null
                    ? a.getStatus() : AppointmentStatus.CONFIRMED;
            if (!estado.esPendiente()) {
                continue;   // cancelada o ya atendida: no es una cita por ver
            }
            if (diaConsultado.equals(a.getDate())) {
                continue;
            }
            candidatas.add(a);
        }
        if (candidatas.isEmpty()) {
            return null;
        }
        // La más cercana al día consultado: es a la que el médico querrá saltar.
        Appointment proxima = null;
        for (Appointment a : candidatas) {
            if (proxima == null) {
                proxima = a;
                continue;
            }
            int cmp = a.getDate().compareTo(proxima.getDate());
            if (cmp < 0 || (cmp == 0
                    && a.getTime() != null && proxima.getTime() != null
                    && a.getTime().compareTo(proxima.getTime()) < 0)) {
                proxima = a;
            }
        }
        if (proxima == null) {
            return null;
        }
        int total = candidatas.size();
        return "Tienes " + total + (total == 1 ? " cita" : " citas")
                + " en otra" + (total == 1 ? " fecha" : "s fecha")
                + ", la más próxima el " + proxima.getDate()
                + (proxima.getTime() != null && !proxima.getTime().trim().isEmpty()
                    ? " a las " + proxima.getTime() : "")
                + ". Usa las flechas para cambiar de día.";
    }

    /**
     * Marca una cita como atendida o como no acudida.
     * <p>
     * Se actualiza primero la copia en memoria para que la lista responda al instante, y
     * después se confirma contra Firestore. Si el servidor falla, se recarga la agenda:
     * es preferible un parpadeo a dejar en pantalla un estado que no es real.
     */
    public void cambiarEstado(@NonNull Appointment cita, @NonNull AppointmentStatus nuevo) {
        repositorio.cambiarEstado(cita, nuevo,
                new FirestoreDoctorAgendaRepository.EstadoCallback() {
                    @Override
                    public void onOk() {
                        cita.setStatus(nuevo);
                        publicarDelDia();
                    }

                    @Override
                    public void onError(@NonNull String mensaje) {
                        errorEstado.setValue(mensaje);
                        cargar();
                    }
                });
    }

    /** Último error al cambiar el estado (la vista lo consume una sola vez). */
    public LiveData<String> getErrorEstado() {
        return errorEstado;
    }

    /**
     * Aviso de lectura bloqueada por las reglas, o {@code null} si Firestore respondió.
     * <p>
     * La vista lo usa para no limitarse a mostrar «no hay citas» cuando en realidad la
     * consulta fue rechazada.
     */
    public LiveData<String> getAvisoLectura() {
        return avisoLectura;
    }

    /**
     * Mensaje cuando el día consultado está vacío pero <b>sí hay citas en otras fechas</b>.
     *
     * @return {@code null} si el día tiene citas o si el médico no tiene ninguna
     */
    public LiveData<String> getOtrasFechas() {
        return otrasFechas;
    }

    /** Consume el error para que no se repita al rotar la pantalla. */
    public void limpiarErrorEstado() {
        errorEstado.setValue(null);
    }

    /** Número de citas activas (no canceladas) de hoy. Útil para la cabecera. */
    public int activasDeHoy() {
        String actual = dia.getValue() != null ? dia.getValue() : hoy();
        return FirestoreDoctorAgendaRepository
                .activas(FirestoreDoctorAgendaRepository.deHoy(todas, actual)).size();
    }

    /** Total de citas que tiene el médico, de cualquier día. */
    public int total() {
        return todas.size();
    }

    /** Día anterior en formato {@code yyyy-MM-dd}. */
    @NonNull
    public static String diaAnterior(@NonNull String fecha) {
        return desplazar(fecha, -1);
    }

    /** Día siguiente en formato {@code yyyy-MM-dd}. */
    @NonNull
    public static String diaSiguiente(@NonNull String fecha) {
        return desplazar(fecha, 1);
    }

    /**
     * Suma días a una fecha {@code yyyy-MM-dd}.
     * <p>
     * Se usa {@code java.util.Calendar} y no {@code java.time} porque {@code java.time}
     * exige API 26 y el proyecto mantiene {@code minSdk 24}. Aunque el <i>desugaring</i>
     * lo reescribe, estas fechas también se calculan en pruebas unitarias donde el
     * desugaring no siempre está activo.
     */
    @NonNull
    static String desplazar(@NonNull String fecha, int dias) {
        try {
            SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            formato.setLenient(false);
            Date parsed = formato.parse(fecha);
            if (parsed == null) {
                return fecha;
            }
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.setTime(parsed);
            cal.add(java.util.Calendar.DAY_OF_YEAR, dias);
            return formato.format(cal.getTime());
        } catch (java.text.ParseException e) {
            return fecha;
        }
    }

    /** Recarga manual (botón de refrescar / gesto de deslizar). */
    public void refrescar() {
        cargar();
    }

    @Nullable
    public List<Appointment> citasCargadas() {
        return todas;
    }
}
