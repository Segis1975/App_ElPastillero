package es.ies.claudiomoyano.dam2.elpastillero;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Acceso a la API gratuita de Open-Meteo (sin clave de API).
 * 1. Geocodificación: localidad -> latitud/longitud.
 * 2. Forecast: clima actual de esas coordenadas.
 */
public final class ClimaApi {

    private static final String URL_GEOCODIFICACION = "https://geocoding-api.open-meteo.com/v1/search";
    private static final String URL_CLIMA = "https://api.open-meteo.com/v1/forecast";

    private ClimaApi() {
        // Clase de utilidades: no se instancia.
    }

    /** Datos que se muestran en pantalla. */
    public static class Resultado {
        public String lugar = "";
        public String horaLocal = "";
        public double temperatura;
        public double sensacion = Double.NaN;
        public double humedad = Double.NaN;
        public double viento = Double.NaN;
        public double lluvia;
        public int codigoClima = -1;
        public boolean deDia = true;
    }

    /**
     * @return los datos del clima, o null si la localidad no existe.
     * @throws IOException   si falla la conexión.
     * @throws JSONException si la respuesta no tiene el formato esperado.
     */
    public static Resultado consultar(String localidad) throws IOException, JSONException {
        // 1) Localidad -> coordenadas.
        String urlGeo = URL_GEOCODIFICACION
                + "?name=" + codificar(localidad)
                + "&count=10&language=es&format=json";
        JSONObject geo = new JSONObject(leer(urlGeo));

        JSONArray resultados = geo.optJSONArray("results");
        if (resultados == null || resultados.length() == 0) {
            return null;
        }

        // Si hay varias localidades con el mismo nombre (por ejemplo, Zamora en
        // España y en México), se prefiere la de España; si no, la primera.
        JSONObject sitio = null;
        for (int i = 0; i < resultados.length(); i++) {
            JSONObject candidato = resultados.getJSONObject(i);
            if ("ES".equalsIgnoreCase(candidato.optString("country_code"))) {
                sitio = candidato;
                break;
            }
        }
        if (sitio == null) {
            sitio = resultados.getJSONObject(0);
        }
        double latitud = sitio.getDouble("latitude");
        double longitud = sitio.getDouble("longitude");

        Resultado resultado = new Resultado();
        resultado.lugar = describirLugar(sitio, localidad);

        // 2) Coordenadas -> clima actual.
        String urlClima = String.format(Locale.US,
                "%s?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,"
                        + "precipitation,weather_code,wind_speed_10m,is_day"
                        + "&timezone=auto",
                URL_CLIMA, latitud, longitud);

        JSONObject raiz = new JSONObject(leer(urlClima));
        JSONObject actual = raiz.getJSONObject("current");

        resultado.temperatura = actual.getDouble("temperature_2m");
        resultado.sensacion = actual.optDouble("apparent_temperature", Double.NaN);
        resultado.humedad = actual.optDouble("relative_humidity_2m", Double.NaN);
        resultado.viento = actual.optDouble("wind_speed_10m", Double.NaN);
        resultado.lluvia = actual.optDouble("precipitation", 0);
        resultado.codigoClima = actual.optInt("weather_code", -1);
        resultado.deDia = actual.optInt("is_day", 1) == 1;
        resultado.horaLocal = actual.optString("time", "").replace('T', ' ');

        return resultado;
    }

    /** Construye el texto "Ciudad, Región, País". */
    private static String describirLugar(JSONObject sitio, String localidadPedida) {
        String nombre = sitio.optString("name", localidadPedida);
        String region = sitio.optString("admin1", "");
        String pais = sitio.optString("country", "");

        StringBuilder lugar = new StringBuilder(nombre);
        if (!region.isEmpty() && !region.equalsIgnoreCase(nombre)) {
            lugar.append(", ").append(region);
        }
        if (!pais.isEmpty()) {
            lugar.append(", ").append(pais);
        }
        return lugar.toString();
    }

    /** Traduce el código WMO de Open-Meteo a una descripción en español. */
    public static String descripcionCielo(int codigo, boolean deDia) {
        switch (codigo) {
            case 0:  return deDia ? "Despejado" : "Despejado (noche)";
            case 1:  return "Mayormente despejado";
            case 2:  return "Parcialmente nublado";
            case 3:  return "Nublado";
            case 45:
            case 48: return "Niebla";
            case 51: return "Llovizna ligera";
            case 53: return "Llovizna moderada";
            case 55: return "Llovizna densa";
            case 56:
            case 57: return "Llovizna helada";
            case 61: return "Lluvia ligera";
            case 63: return "Lluvia moderada";
            case 65: return "Lluvia fuerte";
            case 66:
            case 67: return "Lluvia helada";
            case 71: return "Nieve ligera";
            case 73: return "Nieve moderada";
            case 75: return "Nieve fuerte";
            case 77: return "Granos de nieve";
            case 80: return "Chubascos ligeros";
            case 81: return "Chubascos moderados";
            case 82: return "Chubascos fuertes";
            case 85:
            case 86: return "Chubascos de nieve";
            case 95: return "Tormenta";
            case 96:
            case 99: return "Tormenta con granizo";
            default: return "Sin datos";
        }
    }

    /** Codifica el texto para poder usarlo dentro de una URL. */
    private static String codificar(String valor) throws IOException {
        return URLEncoder.encode(valor.trim(), "UTF-8").replace("+", "%20");
    }

    /** Hace una petición GET y devuelve el cuerpo de la respuesta. */
    private static String leer(String urlTexto) throws IOException {
        HttpURLConnection conexion = (HttpURLConnection) new URL(urlTexto).openConnection();
        try {
            conexion.setRequestMethod("GET");
            conexion.setConnectTimeout(10_000);
            conexion.setReadTimeout(15_000);
            conexion.setRequestProperty("Accept", "application/json");

            int codigo = conexion.getResponseCode();
            boolean correcta = codigo >= 200 && codigo < 300;
            InputStream flujo = correcta ? conexion.getInputStream() : conexion.getErrorStream();
            if (flujo == null) {
                throw new IOException("La API respondió con código " + codigo);
            }

            StringBuilder texto = new StringBuilder();
            try (BufferedReader lector = new BufferedReader(
                    new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = lector.readLine()) != null) {
                    texto.append(linea);
                }
            }

            if (!correcta) {
                throw new IOException("La API respondió con código " + codigo);
            }
            return texto.toString();
        } finally {
            conexion.disconnect();
        }
    }
}