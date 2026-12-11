package es.ies.claudiomoyano.dam2.elpastillero.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.AppExecutors;
import es.ies.claudiomoyano.dam2.elpastillero.FechaUtil;
import es.ies.claudiomoyano.dam2.elpastillero.R;
import es.ies.claudiomoyano.dam2.elpastillero.RegistroTomaActivity;
import es.ies.claudiomoyano.dam2.elpastillero.adapter.TomaAdapter;
import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;
import es.ies.claudiomoyano.dam2.elpastillero.clases.TomaDetalle;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;

/**
 * Pestaña de datos de la ficha del medicamento: información, favorito y tomas.
 *
 * <p>Se crea con {@link #newInstance(long)} y recibe el id del medicamento por
 * un {@link Bundle}. Para avisar a la actividad usa la interfaz
 * {@link CallbackFicha}, que se asigna en {@link #onAttach(Context)} y se
 * libera en {@link #onDetach()}.</p>
 */
public class DatosMedicamentoFragment extends Fragment {

    /**
     * Callback que implementa la actividad que contiene la ficha.
     * Equivale a {@code FichaFragment.CallbackFicha} del ejercicio.
     */
    public interface CallbackFicha {
        void onFavoritoCambiado(boolean favorito);
    }

    private static final String ARG_ID = "arg_id_medicamento";

    private long idMedicamento = -1;
    private Medicamento medicamento;
    private MedicamentoReposity repositorio;
    private TomaReposity tomaReposity;
    private CallbackFicha callback;

    private TomaAdapter adapter;
    private TextView txtSinTomas;
    private Button btnFavorito;

    public static DatosMedicamentoFragment newInstance(long idMedicamento) {
        DatosMedicamentoFragment fragment = new DatosMedicamentoFragment();
        Bundle argumentos = new Bundle();
        argumentos.putLong(ARG_ID, idMedicamento);
        fragment.setArguments(argumentos);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof CallbackFicha) {
            callback = (CallbackFicha) context;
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
        return inflater.inflate(R.layout.fragment_datos_medicamento, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            idMedicamento = getArguments().getLong(ARG_ID, -1);
        }
        repositorio = new MedicamentoReposity(requireContext());
        tomaReposity = new TomaReposity(requireContext());

        txtSinTomas = view.findViewById(R.id.txtSinTomas);
        btnFavorito = view.findViewById(R.id.btnFavorito);

        RecyclerView recyclerView = view.findViewById(R.id.rvTomas);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setNestedScrollingEnabled(false);
        adapter = new TomaAdapter(requireContext(), false, this::marcarToma);
        recyclerView.setAdapter(adapter);

        btnFavorito.setOnClickListener(v -> {
            // Se comprueba que la Activity implementa la interfaz antes de usarla.
            if (callback != null && medicamento != null) {
                callback.onFavoritoCambiado(!medicamento.favorito);
            }
        });

        // PartidaActivity del ejercicio -> RegistroTomaActivity.
        view.findViewById(R.id.btnAnadirToma).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RegistroTomaActivity.class);
            intent.putExtra(RegistroTomaActivity.EXTRA_ID_MEDICAMENTO, idMedicamento);
            startActivity(intent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    /** Vuelve a leer el medicamento y sus tomas de la base de datos. */
    public void recargar() {
        cargar();
    }

    /** La actividad llama a este método para mantener sincronizado el botón. */
    public void actualizarBotonFavorito(boolean favorito) {
        if (medicamento != null) {
            medicamento.favorito = favorito;
        }
        if (btnFavorito == null) {
            return;
        }
        btnFavorito.setText(favorito
                ? R.string.detalle_quitar_favorito
                : R.string.detalle_favorito);
    }

    private void cargar() {
        if (idMedicamento <= 0) {
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(() -> {
            Datos datos = new Datos();
            datos.medicamento = repositorio.porId(id);
            datos.tomas = tomaReposity.porMedicamento(id);
            return datos;
        }, datos -> {
            if (datos == null || datos.medicamento == null) {
                return;
            }
            if (!isAdded() || getView() == null) {
                return;
            }
            mostrar(datos.medicamento, datos.tomas);
        });
    }

    private void mostrar(Medicamento m, List<TomaDetalle> tomas) {
        View vista = getView();
        if (vista == null) {
            return;
        }

        medicamento = m;
        TextView txtNombre = vista.findViewById(R.id.txtNombreDetalle);
        TextView txtTipo = vista.findViewById(R.id.txtTipoDetalle);
        TextView txtPrincipio = vista.findViewById(R.id.txtPrincipioDetalle);
        TextView txtStock = vista.findViewById(R.id.txtStock);
        TextView txtDosis = vista.findViewById(R.id.txtDosis);
        TextView txtEstado = vista.findViewById(R.id.txtEstado);
        TextView txtFechaInicio = vista.findViewById(R.id.txtFechaInicio);
        TextView txtNotas = vista.findViewById(R.id.txtNotas);
        RatingBar rating = vista.findViewById(R.id.ratingDetalle);
        ProgressBar progreso = vista.findViewById(R.id.pbStockDetalle);

        txtNombre.setText(m.nombre);
        txtTipo.setText(getString(R.string.detalle_tipo, getString(textoTipo(m.tipo))));
        txtPrincipio.setText(TextUtils.isEmpty(m.principioActivo) ? "" : m.principioActivo);
        txtStock.setText(getResources().getQuantityString(
                R.plurals.detalle_stock_valor, m.stock, m.stock, m.stockMinimo));
        txtDosis.setText(TextUtils.isEmpty(m.dosis) ? getString(R.string.no_disponible) : m.dosis);
        txtEstado.setText(getString(textoEstado(m.estado)));
        txtFechaInicio.setText(FechaUtil.fechaHora(m.fechaInicio));
        txtNotas.setText(TextUtils.isEmpty(m.notas) ? getString(R.string.sin_notas) : m.notas);
        rating.setRating(m.valoracion);

        progreso.setMax(Math.max(1, Math.max(m.stock, m.stockMinimo)));
        progreso.setProgress(m.stock);

        actualizarBotonFavorito(m.favorito);

        adapter.setElementos(tomas);
        boolean vacio = tomas == null || tomas.isEmpty();
        txtSinTomas.setVisibility(vacio ? View.VISIBLE : View.GONE);
    }

    private void marcarToma(TomaDetalle detalle, boolean tomada) {
        if (detalle == null || detalle.toma == null) {
            return;
        }
        final long idToma = detalle.toma.id;
        AppExecutors.io(
                () -> tomaReposity.marcarTomada(idToma, tomada),
                resultado -> recargar());
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        TomaDetalle detalle = adapter == null ? null : adapter.getSeleccionado();
        if (detalle == null || detalle.toma == null) {
            return super.onContextItemSelected(item);
        }
        int itemId = item.getItemId();
        if (itemId == R.id.ctx_marcar_toma) {
            marcarToma(detalle, true);
            return true;
        }
        if (itemId == R.id.ctx_eliminar_toma) {
            final long idToma = detalle.toma.id;
            AppExecutors.io(
                    () -> tomaReposity.borrar(idToma),
                    resultado -> recargar());
            return true;
        }
        return super.onContextItemSelected(item);
    }

    private int textoTipo(String tipo) {
        if ("jarabe".equals(tipo)) {
            return R.string.tipo_jarabe;
        }
        if ("inyeccion".equals(tipo)) {
            return R.string.tipo_inyeccion;
        }
        return R.string.tipo_pastilla;
    }

    private int textoEstado(String estado) {
        if ("pausado".equals(estado)) {
            return R.string.estado_pausado;
        }
        if ("finalizado".equals(estado)) {
            return R.string.estado_finalizado;
        }
        return R.string.estado_activo;
    }

    private static class Datos {
        Medicamento medicamento;
        List<TomaDetalle> tomas;
    }
}
