package es.ies.claudiomoyano.dam2.elpastillero.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.TextView;
import android.widget.TimePicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Calendar;

import es.ies.claudiomoyano.dam2.elpastillero.AppExecutors;
import es.ies.claudiomoyano.dam2.elpastillero.FechaUtil;
import es.ies.claudiomoyano.dam2.elpastillero.R;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;

/**
 * Fragment para registrar una toma (equivalente a PartidaFragment).
 *
 * <p>Recibe el id del medicamento por un {@link Bundle} creado en
 * {@link #newInstance(long)} y avisa a la actividad mediante
 * {@link CallbackToma}. La actividad es la que inserta la toma y actualiza el
 * contador, igual que PartidaActivity actualiza el contador de partidas.</p>
 */
public class RegistroTomaFragment extends Fragment {

    /**
     * Callback que implementa la actividad contenedora.
     * Equivale a {@code PartidaFragment.CallbackPartida}.
     */
    public interface CallbackToma {
        void onTomaGuardada(long fechaHoraMillis);
    }

    private static final String ARG_ID = "arg_id_medicamento";

    private long idMedicamento = -1;
    private CallbackToma callback;
    private MedicamentoReposity repositorio;
    private TextView txtNombre;
    private DatePicker selectorFecha;
    private TimePicker selectorHora;

    public static RegistroTomaFragment newInstance(long idMedicamento) {
        RegistroTomaFragment fragment = new RegistroTomaFragment();
        Bundle argumentos = new Bundle();
        argumentos.putLong(ARG_ID, idMedicamento);
        fragment.setArguments(argumentos);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof CallbackToma) {
            callback = (CallbackToma) context;
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        callback = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_registro_toma, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            idMedicamento = getArguments().getLong(ARG_ID, -1);
        }
        repositorio = new MedicamentoReposity(requireContext());

        txtNombre = view.findViewById(R.id.txtNombreRegistro);
        selectorFecha = view.findViewById(R.id.datePickerRegistro);
        selectorHora = view.findViewById(R.id.timePickerRegistro);

        Calendar ahora = Calendar.getInstance();
        selectorFecha.init(
                ahora.get(Calendar.YEAR),
                ahora.get(Calendar.MONTH),
                ahora.get(Calendar.DAY_OF_MONTH),
                null);
        selectorHora.setIs24HourView(true);
        selectorHora.setHour(ahora.get(Calendar.HOUR_OF_DAY));
        selectorHora.setMinute(ahora.get(Calendar.MINUTE));

        view.findViewById(R.id.btnGuardarToma).setOnClickListener(v -> {
            // Se comprueba que la Activity implementa la interfaz antes de usarla.
            if (callback == null) {
                return;
            }
            long millis = FechaUtil.aMillis(
                    selectorFecha.getYear(),
                    selectorFecha.getMonth(),
                    selectorFecha.getDayOfMonth(),
                    selectorHora.getHour(),
                    selectorHora.getMinute());
            callback.onTomaGuardada(millis);
        });

        cargarMedicamento();
    }

    private void cargarMedicamento() {
        if (idMedicamento <= 0) {
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(() -> repositorio.porId(id), m -> {
            if (m == null || !isAdded() || getView() == null || txtNombre == null) {
                return;
            }
            txtNombre.setText(getString(R.string.toma_medicamento, m.nombre));
        });
    }
}
