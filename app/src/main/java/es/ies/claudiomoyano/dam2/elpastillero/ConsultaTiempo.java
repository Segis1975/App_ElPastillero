package es.ies.claudiomoyano.dam2.elpastillero;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Tiempo;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;
public class ConsultaTiempo {

  private static final String URL_GEOCODING = "https://geocoding-api.open-meteo.com/";
  private static final String URL_TIEMPO = "https://api.open-meteo.com/";
  private final GeocodingApi geoApi;
  private final TiempoApi tiempoApi;

  public ConsultaTiempo() {
    Retrofit retrofitGeo = new Retrofit.Builder()
       .baseUrl(URL_GEOCODING)
       .addConverterFactory(GsonConverterFactory.create())
       .build();
    geoApi = retrofitGeo.create(GeocodingApi.class);
    Retrofit retrofitTiempo = new Retrofit.Builder()
       .baseUrl(URL_TIEMPO)
       .addConverterFactory(GsonConverterFactory.create())
       .build();
       tiempoApi = retrofitTiempo.create(TiempoApi.class);
  }

    public void consultar(String localidad, String fecha, String hora, ResultadoCallback callback){
        // 1. Buscar coordenadas de la localidad
        geoApi.buscarLocalidad(localidad, "ES")
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            callback.onError("Error buscando localidad");
                            return;
                        }
                        JsonObject json = response.body();
                        if (!json.has("results")
                                || json.getAsJsonArray("results").size() == 0) {
                            callback.onError("Localidad no encontrada");
                            return;
                        }

                        JsonObject lugar = json.getAsJsonArray("results")
                                .get(0).getAsJsonObject();

                        double latitud = lugar.get("latitude").getAsDouble();
                        double longitud = lugar.get("longitude").getAsDouble();

                        // 2. Consultar el tiempo con las coordenadas
                        obtenerTiempo(localidad, latitud, longitud,
                                fecha, hora, callback);
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call, Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    // Consulta meteorológica
    private void obtenerTiempo(
            String localidad,
            double latitud,
            double longitud,
            String fecha,
            String hora,
            ResultadoCallback callback) {

        tiempoApi.consultar(
                latitud,
                longitud,
                "temperature_2m,apparent_temperature,"
                        + "relative_humidity_2m,"
                        + "precipitation_probability,precipitation,"
                        + "weather_code,wind_speed_10m",
                fecha,
                fecha,
                "Europe/Madrid"
        ).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(
                    Call<JsonObject> call,
                    Response<JsonObject> response) {

                if (!response.isSuccessful()
                        || response.body() == null) {
                    callback.onError("Error consultando el tiempo");
                    return;
                }

                JsonObject json = response.body();

                if (!json.has("hourly")) {
                    callback.onError("No hay datos meteorológicos");
                    return;
                }

                JsonObject hourly = json.getAsJsonObject("hourly");

                JsonArray horas = hourly.getAsJsonArray("time");

                // Normalizar hora: 18:00
                String horaBuscada = hora.length() == 4
                        ? "0" + hora : hora;

                String fechaHora = fecha + "T" + horaBuscada;

                int posicion = -1;

                for (int i = 0; i < horas.size(); i++) {

                    if (horas.get(i).getAsString()
                            .equals(fechaHora)) {
                        posicion = i;
                        break;
                    }
                }

                if (posicion == -1) {
                    callback.onError("No hay datos para esa hora");
                    return;
                }

                try {

                    double temperatura = valor(
                            hourly, "temperature_2m", posicion);

                    double sensacion = valor(
                            hourly, "apparent_temperature", posicion);

                    int humedad = (int) valor(
                            hourly, "relative_humidity_2m", posicion);

                    int probabilidad = (int) valor(
                            hourly, "precipitation_probability", posicion);

                    double precipitacion = valor(
                            hourly, "precipitation", posicion);

                    int codigo = (int) valor(
                            hourly, "weather_code", posicion);

                    double viento = valor(
                            hourly, "wind_speed_10m", posicion);

                    Tiempo tiempo = new Tiempo(
                            localidad,
                            fechaHora,
                            temperatura,
                            sensacion,
                            humedad,
                            probabilidad,
                            precipitacion,
                            codigo,
                            viento
                    );

                    callback.onResultado(tiempo);

                } catch (Exception e) {
                    callback.onError("Error leyendo los datos meteorológicos");
                }
            }

            @Override
            public void onFailure(
                    Call<JsonObject> call, Throwable t) {
                callback.onError(t.getMessage());
            }
        });
    }

    private double valor(JsonObject json,
                         String campo, int posicion) {

        JsonArray array = json.getAsJsonArray(campo);

        if (array.get(posicion).isJsonNull()) {
            return 0;
        }

        return array.get(posicion).getAsDouble();
    }

    // Interfaz de geolocalización
    private interface GeocodingApi {

        @GET("v1/search")
        Call<JsonObject> buscarLocalidad(
                @Query("name") String localidad,
                @Query("countryCode") String pais
        );
    }

    // Interfaz meteorológica
    private interface TiempoApi {

        @GET("v1/forecast")
        Call<JsonObject> consultar(
                @Query("latitude") double latitud,
                @Query("longitude") double longitud,
                @Query("hourly") String variables,
                @Query("start_date") String fechaInicio,
                @Query("end_date") String fechaFin,
                @Query("timezone") String zona
        );
    }

    // Devolución de resultados
    // /public interface ResultadoCallback {
  public interface ResultadoCallback{

        void onResultado(Tiempo tiempo);

        void onError(String error);
    }
}
