package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.provider.BaseColumns;

public final class MedicamentoContract {
    private MedicamentoContract(){}

    public static class MedicamentoEntry implements BaseColumns{
        public static final String TABLE_NAME = "medicamento";
        public static final String COLUMN_idmedicamento = "idMedicamento";
        public static final String COLUMN_idusuario= "idUsuario";

        public static final String COLUMN_nombre = "nombre";
        public static final String COLUMN_principioActivo = "principioActivo";
        public static final String COLUMN_dosis = "dosis";
        public static final String COLUMN_unidadesToma = "unidadesPorToma";
        public static final String COLUMN_stock = "stock";
        public static final String COLUMN_stockMinimo = "stockMinimo";
        public static final String COLUMN_frecuenciaHoras = "frecuenciaHoras";
        public static final String COLUMN_tipo = "tipo";
        public static final String COLUMN_presentacion = "presentacion";
        public static final String COLUMN_favorito = "favorito";
        public static final String COLUMN_valoracion = "valoracion";
        public static final String COLUMN_estado= "estado";
        public static final String COLUMN_notas = "notas";
        public static final String COLUMN_fechainicio = "fechaInicio";
        public static final String COLUMN_recordatorio = "recordatorio";
        public static final String COLUMN_creado= "creado";

            }
        }

