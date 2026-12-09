package es.ies.claudiomoyano.dam2.elpastillero.Fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import es.ies.claudiomoyano.dam2.elpastillero.R;

/**
 * Pestaña de foto de la ficha del medicamento. Muestra únicamente el icono
 * del medicamento a mayor tamaño.
 */
public class FotoMedicamentoFragment extends Fragment {

    private static final String ARG_ID = "arg_id_medicamento";

    public static FotoMedicamentoFragment nuevaInstancia(long idMedicamento) {
        FotoMedicamentoFragment fragment = new FotoMedicamentoFragment();
        Bundle argumentos = new Bundle();
        argumentos.putLong(ARG_ID, idMedicamento);
        fragment.setArguments(argumentos);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_foto_medicamento, container, false);
    }
}
