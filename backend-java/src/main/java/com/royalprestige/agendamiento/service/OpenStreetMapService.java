package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.model.entity.Barrio;
import com.royalprestige.agendamiento.model.entity.CacheDistanciaMaps;
import com.royalprestige.agendamiento.repository.CacheDistanciaMapsRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;

@Service
public class OpenStreetMapService {

    public record ResultadoRuta(int distanciaMetros, int duracionSegundos) {}

    private final CacheDistanciaMapsRepository cacheRepo;
    private final RestClient restClient;

    public OpenStreetMapService(CacheDistanciaMapsRepository cacheRepo) {
        this.cacheRepo = cacheRepo;
        this.restClient = RestClient.create();
    }

    public ResultadoRuta calcularRuta(Barrio origen, Barrio destino) {
        if (origen == null || destino == null) {
            return new ResultadoRuta(5000, 1200);
        }
        if (origen.getIdBarrio().equals(destino.getIdBarrio())) {
            return new ResultadoRuta(800, 240);
        }

        var cached = cacheRepo.findByBarrioOrigenIdBarrioAndBarrioDestinoIdBarrio(
            origen.getIdBarrio(), destino.getIdBarrio()
        );
        if (cached.isPresent()) {
            return new ResultadoRuta(cached.get().getDistanciaMetros(), cached.get().getDuracionTraficoSeg());
        }

        try {
            String url = String.format(
                "https://router.project-osrm.org/route/v1/driving/%s,%s;%s,%s?overview=false",
                origen.getLongitud(), origen.getLatitud(),
                destino.getLongitud(), destino.getLatitud()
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

                    CacheDistanciaMaps entry = new CacheDistanciaMaps();
                    entry.setBarrioOrigen(origen);
                    entry.setBarrioDestino(destino);
                    entry.setDistanciaMetros(distMetros);
                    entry.setDuracionTraficoSeg(durSeg);
                    cacheRepo.save(entry);
                    return new ResultadoRuta(distMetros, durSeg);
                }
            }
        } catch (Exception ignored) {
            // Fallback Haversine
        }

        return calcularHaversine(origen, destino);
    }

    private ResultadoRuta calcularHaversine(Barrio origen, Barrio destino) {
        double lat1 = Math.toRadians(origen.getLatitud().doubleValue());
        double lon1 = Math.toRadians(origen.getLongitud().doubleValue());
        double lat2 = Math.toRadians(destino.getLatitud().doubleValue());
        double lon2 = Math.toRadians(destino.getLongitud().doubleValue());
        double dlat = lat2 - lat1;
        double dlon = lon2 - lon1;
        double a = Math.pow(Math.sin(dlat / 2), 2)
                 + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dlon / 2), 2);
        double km = 6371.0 * 2 * Math.asin(Math.sqrt(a));
        int metros = (int) Math.round(km * 1000);
        int seg = (int) Math.round((km / 25.0) * 3600);
        return new ResultadoRuta(metros, seg);
    }
}
