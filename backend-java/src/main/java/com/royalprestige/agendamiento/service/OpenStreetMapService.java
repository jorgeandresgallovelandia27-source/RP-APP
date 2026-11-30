package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.model.entity.Barrio;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class OpenStreetMapService {

    public record ResultadoRuta(int distanciaMetros, int duracionSegundos) {}

    private final RestClient restClient;

    public OpenStreetMapService() {
        this.restClient = RestClient.create();
    }

    public ResultadoRuta calcularRutaCoordenadas(
            BigDecimal latOrigen, BigDecimal lonOrigen,
            BigDecimal latDestino, BigDecimal lonDestino) {
        if (latOrigen == null || lonOrigen == null || latDestino == null || lonDestino == null) {
            return new ResultadoRuta(5000, 1200);
        }

        try {
            String url = String.format(
                "https://router.project-osrm.org/route/v1/driving/%s,%s;%s,%s?overview=false",
                lonOrigen, latOrigen, lonDestino, latDestino
            );
            @SuppressWarnings("unchecked")
            Map<String, Object> body = restClient.get().uri(url).retrieve().body(Map.class);
            if (body != null && "Ok".equals(body.get("code"))) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> routes = (List<Map<String, Object>>) body.get("routes");
                if (routes != null && !routes.isEmpty()) {
                    Map<String, Object> route = routes.get(0);
                    int distMetros = ((Number) route.get("distance")).intValue();
                    int durSeg = ((Number) route.get("duration")).intValue();
                    return new ResultadoRuta(distMetros, durSeg);
                }
            }
        } catch (Exception ignored) {
        }

        return calcularHaversine(
            latOrigen.doubleValue(), lonOrigen.doubleValue(),
            latDestino.doubleValue(), lonDestino.doubleValue()
        );
    }

    public ResultadoRuta calcularRuta(Barrio origen, Barrio destino) {
        if (origen == null || destino == null) return new ResultadoRuta(5000, 1200);
        return calcularRutaCoordenadas(origen.getLatitud(), origen.getLongitud(), destino.getLatitud(), destino.getLongitud());
    }

    private ResultadoRuta calcularHaversine(double lat1, double lon1, double lat2, double lon2) {
        double rLat1 = Math.toRadians(lat1);
        double rLon1 = Math.toRadians(lon1);
        double rLat2 = Math.toRadians(lat2);
        double rLon2 = Math.toRadians(lon2);
        double dlat = rLat2 - rLat1;
        double dlon = rLon2 - rLon1;
        double a = Math.pow(Math.sin(dlat / 2), 2)
                 + Math.cos(rLat1) * Math.cos(rLat2) * Math.pow(Math.sin(dlon / 2), 2);
        double km = 6371.0 * 2 * Math.asin(Math.sqrt(a));
        return new ResultadoRuta((int) Math.round(km * 1000), (int) Math.round((km / 25.0) * 3600));
    }
}
