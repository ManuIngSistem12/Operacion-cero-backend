package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.Partida;

import java.util.*;

/**
 * Todo lo que la lógica necesita de UNA partida, en memoria.
 *
 * Cris lo arma desde las BDs:
 *  - partida, ciudades (EstadoCiudad con su Ciudad cargada) y mutaciones -> Postgres
 *  - rutas (ciudadId -> vecinos)                                       -> Neo4j
 *  - progresoCura, nivelAlerta, rutasCerradas, puntosParciales        -> Redis (no tienen columna en Postgres)
 *
 * La lógica sólo modifica este objeto; guardar los cambios es tarea del servicio.
 */
public class EstadoJuego {

    private final Partida partida;
    private final AgenteJuego agente;
    private final List<EstadoCiudad> ciudades;
    private final Map<Integer, Set<Integer>> rutas;
    private final List<Mutacion> mutaciones = new ArrayList<>();
    private final Set<String> rutasCerradas = new HashSet<>();

    private double progresoCura;      // 0 a 100. Si llega a 100 el jugador pierde
    private int nivelAlerta;          // 0 = tranquilo ... 3 = emergencia nacional
    private double puntosParciales;   // fracciones de punto que se acumulan entre días

    public EstadoJuego(Partida partida, AgenteJuego agente,
                       List<EstadoCiudad> ciudades, Map<Integer, Set<Integer>> rutas) {
        this.partida = partida;
        this.agente = agente;
        this.ciudades = ciudades;
        this.rutas = rutas;
    }

    // ---------- Consultas útiles ----------

    public EstadoCiudad buscarCiudad(int ciudadId) {
        for (EstadoCiudad ec : ciudades) {
            if (ec.getCiudad().getId() == ciudadId) return ec;
        }
        return null;
    }

    public Set<Integer> vecinosDe(int ciudadId) {
        return rutas.getOrDefault(ciudadId, Collections.emptySet());
    }

    /** Clave única de una ruta sin importar el sentido: "3-7" == "7-3". */
    public static String claveRuta(int a, int b) {
        return Math.min(a, b) + "-" + Math.max(a, b);
    }

    public boolean rutaAbierta(int a, int b) {
        return !rutasCerradas.contains(claveRuta(a, b));
    }

    public void cerrarRuta(int a, int b) {
        rutasCerradas.add(claveRuta(a, b));
    }

    public int contarMutaciones(String clase) {
        int n = 0;
        for (Mutacion m : mutaciones) {
            if (clase.equals(m.getClase())) n++;
        }
        return n;
    }

    public boolean tieneMutacion(Integer mutacionId) {
        for (Mutacion m : mutaciones) {
            if (Objects.equals(m.getId(), mutacionId)) return true;
        }
        return false;
    }

    public long poblacionTotal() {
        long total = 0;
        for (EstadoCiudad ec : ciudades) total += ec.getCiudad().getPoblacion();
        return total;
    }

    public long totalInfectados() {
        long total = 0;
        for (EstadoCiudad ec : ciudades) total += ec.getInfectados();
        return total;
    }

    public long totalMuertos() {
        long total = 0;
        for (EstadoCiudad ec : ciudades) total += ec.getMuertos();
        return total;
    }

    // ---------- Getters / setters ----------

    public Partida getPartida() { return partida; }
    public AgenteJuego getAgente() { return agente; }
    public List<EstadoCiudad> getCiudades() { return ciudades; }
    public Map<Integer, Set<Integer>> getRutas() { return rutas; }
    public List<Mutacion> getMutaciones() { return mutaciones; }
    public Set<String> getRutasCerradas() { return rutasCerradas; }

    public double getProgresoCura() { return progresoCura; }
    public void setProgresoCura(double progresoCura) { this.progresoCura = progresoCura; }

    public int getNivelAlerta() { return nivelAlerta; }
    public void setNivelAlerta(int nivelAlerta) { this.nivelAlerta = nivelAlerta; }

    public double getPuntosParciales() { return puntosParciales; }
    public void setPuntosParciales(double puntosParciales) { this.puntosParciales = puntosParciales; }
}
