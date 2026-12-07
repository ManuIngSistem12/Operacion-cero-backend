package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.Partida;

import java.util.*;

/**
 * Todo lo que la lógica necesita de UNA partida, en memoria.
 *
 * JuegoService lo arma desde las BDs:
 *  - partida, ciudades (EstadoCiudad con su Ciudad cargada) y mutaciones -> Postgres
 *  - rutas con su tipo, estado y flujo en esta partida                  -> Neo4j
 *  - catálogo de mutaciones del agente (para las mutaciones espontáneas) -> Postgres
 *  - progresoCura y nivelAlerta -> columnas de partidas; puntosParciales -> historial_dias
 *
 * La lógica sólo modifica este objeto; guardar los cambios es tarea del servicio.
 */
public class EstadoJuego {

    private final Partida partida;
    private final AgenteJuego agente;
    private final List<EstadoCiudad> ciudades;
    private final List<Ruta> rutas;
    private final List<Mutacion> mutaciones = new ArrayList<>();
    private final List<Mutacion> catalogoMutaciones = new ArrayList<>();

    private double progresoCura;      // 0 a 100. Si llega a 100 el jugador pierde
    private int nivelAlerta;          // 0 normal, 1 vigilancia, 2 alerta, 3 emergencia
    private double puntosParciales;   // fracciones de punto que se acumulan entre días

    public EstadoJuego(Partida partida, AgenteJuego agente, List<EstadoCiudad> ciudades, List<Ruta> rutas) {
        this.partida = partida;
        this.agente = agente;
        this.ciudades = ciudades;
        this.rutas = new ArrayList<>(rutas);
    }

    // ---------- Ciudades ----------

    public EstadoCiudad buscarCiudad(int ciudadId) {
        for (EstadoCiudad ec : ciudades) {
            if (ec.getCiudad().getId() == ciudadId) return ec;
        }
        return null;
    }

    /** Sanos = los que todavía se pueden contagiar (los recuperados ya son inmunes y no cuentan). */
    public static long sanos(EstadoCiudad ec) {
        long resto = (long) ec.getCiudad().getPoblacion() - ec.getInfectados() - ec.getMuertos() - ec.getRecuperados();
        return Math.max(0, resto);
    }

    /** % de la ciudad afectada (infectados + muertos). */
    public static double porcentajeAfectado(EstadoCiudad ec) {
        return (ec.getInfectados() + (double) ec.getMuertos()) * 100.0 / ec.getCiudad().getPoblacion();
    }

    // ---------- Rutas ----------

    public List<Ruta> rutasDe(int ciudadId) {
        List<Ruta> lista = new ArrayList<>();
        for (Ruta r : rutas) {
            if (r.conecta(ciudadId)) lista.add(r);
        }
        return lista;
    }

    public Set<Integer> vecinosDe(int ciudadId) {
        Set<Integer> vecinos = new HashSet<>();
        for (Ruta r : rutasDe(ciudadId)) vecinos.add(r.otroExtremo(ciudadId));
        return vecinos;
    }

    public List<Ruta> rutasCambiadas() {
        List<Ruta> lista = new ArrayList<>();
        for (Ruta r : rutas) {
            if (r.isCambiada()) lista.add(r);
        }
        return lista;
    }

    // ---------- Mutaciones ----------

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

    /** Mutaciones del catálogo que se pueden adquirir ya (no se tienen y su requisito está cumplido). */
    public List<Mutacion> mutacionesDisponibles() {
        List<Mutacion> lista = new ArrayList<>();
        for (Mutacion m : catalogoMutaciones) {
            if (tieneMutacion(m.getId())) continue;
            if (m.getRequiere() != null && !tieneMutacion(m.getRequiere().getId())) continue;
            lista.add(m);
        }
        return lista;
    }

    // ---------- Totales ----------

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

    public long totalSanos() {
        long total = 0;
        for (EstadoCiudad ec : ciudades) total += sanos(ec);
        return total;
    }

    public int ciudadesInfectadas() {
        int n = 0;
        for (EstadoCiudad ec : ciudades) {
            if (ec.getInfectados() > 0) n++;
        }
        return n;
    }

    // ---------- Getters / setters ----------

    public Partida getPartida() { return partida; }
    public AgenteJuego getAgente() { return agente; }
    public List<EstadoCiudad> getCiudades() { return ciudades; }
    public List<Ruta> getRutas() { return rutas; }
    public List<Mutacion> getMutaciones() { return mutaciones; }
    public List<Mutacion> getCatalogoMutaciones() { return catalogoMutaciones; }

    public double getProgresoCura() { return progresoCura; }
    public void setProgresoCura(double progresoCura) { this.progresoCura = progresoCura; }

    public int getNivelAlerta() { return nivelAlerta; }
    public void setNivelAlerta(int nivelAlerta) { this.nivelAlerta = nivelAlerta; }

    public double getPuntosParciales() { return puntosParciales; }
    public void setPuntosParciales(double puntosParciales) { this.puntosParciales = puntosParciales; }
}
