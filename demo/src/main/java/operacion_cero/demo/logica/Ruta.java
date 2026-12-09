package operacion_cero.demo.logica;

/**
 * Una ruta del mapa (AUTOROUTE, TGV, VUELO o MARITIMO) con su estado EN UNA PARTIDA.
 *
 * El país no la cierra de golpe: la va restringiendo por pasos
 *   abierta (flujo 100 %) -> restringida (30 %) -> casi cerrada (10 %)
 * y a veces la vuelve a abrir. El flujo es el % de viajeros que sigue pasando y multiplica
 * la probabilidad de que la enfermedad salte por esa ruta.
 *
 * origenId siempre es el menor de los dos ids, así A-B y B-A son la misma ruta.
 */
public class Ruta {

    public enum Estado {
        ABIERTA("abierta", 100),
        RESTRINGIDA("restringida", 30),
        CASI_CERRADA("casi_cerrada", 10);

        private final String texto;
        private final int flujo;

        Estado(String texto, int flujo) {
            this.texto = texto;
            this.flujo = flujo;
        }

        public String texto() { return texto; }
        public int flujo() { return flujo; }

        public Estado masRestringido() {
            return this == ABIERTA ? RESTRINGIDA : CASI_CERRADA;
        }

        public Estado masAbierto() {
            return this == CASI_CERRADA ? RESTRINGIDA : ABIERTA;
        }

        /** Acepta lo que venga de Neo4j; "cerrada" (versión anterior) se toma como casi cerrada. */
        public static Estado desde(String texto) {
            if (texto == null) return ABIERTA;
            return switch (texto.toLowerCase()) {
                case "restringida" -> RESTRINGIDA;
                case "casi_cerrada", "cerrada" -> CASI_CERRADA;
                default -> ABIERTA;
            };
        }
    }

    private final int origenId;
    private final int destinoId;
    private final String tipo;
    private Estado estado;
    private boolean cambiada;   // true si el país la cambió hoy (hay que guardarla en Neo4j)

    public Ruta(int ciudadA, int ciudadB, String tipo, Estado estado) {
        this.origenId = Math.min(ciudadA, ciudadB);
        this.destinoId = Math.max(ciudadA, ciudadB);
        this.tipo = tipo == null ? "AUTOROUTE" : tipo.toUpperCase();
        this.estado = estado == null ? Estado.ABIERTA : estado;
    }

    public Ruta(int ciudadA, int ciudadB, String tipo) {
        this(ciudadA, ciudadB, tipo, Estado.ABIERTA);
    }

    // ---------- Reglas por tipo de ruta ----------

    /** Orden en que el país las restringe: primero vuelos y puertos, luego TGV, al final autopistas. */
    public int nivelAlertaMinimo() {
        return switch (tipo) {
            case "VUELO", "MARITIMO" -> 1;
            case "TGV" -> 2;
            default -> 3;   // AUTOROUTE
        };
    }

    /** Cuánto ayuda cada tipo de ruta a que la enfermedad salte (un avión mueve más gente lejos). */
    public double factorViaje() {
        return switch (tipo) {
            case "VUELO" -> 1.3;
            case "TGV" -> 1.0;
            case "MARITIMO" -> 0.5;
            default -> 0.8;  // AUTOROUTE
        };
    }

    public String nombreTipo() {
        return switch (tipo) {
            case "VUELO" -> "vuelos";
            case "MARITIMO" -> "puertos";
            case "TGV" -> "TGV";
            default -> "autopistas";
        };
    }

    public boolean conecta(int ciudadId) {
        return origenId == ciudadId || destinoId == ciudadId;
    }

    public int otroExtremo(int ciudadId) {
        return ciudadId == origenId ? destinoId : origenId;
    }

    // ---------- Getters / setters ----------

    public int getOrigenId() { return origenId; }
    public int getDestinoId() { return destinoId; }
    public String getTipo() { return tipo; }
    public Estado getEstado() { return estado; }
    public int getFlujo() { return estado.flujo(); }
    public boolean isCambiada() { return cambiada; }

    public void setEstado(Estado nuevo) {
        if (nuevo != estado) {
            estado = nuevo;
            cambiada = true;
        }
    }

    @Override
    public String toString() {
        return tipo + " " + origenId + "-" + destinoId + " (" + estado.texto() + ", " + getFlujo() + "%)";
    }
}
