package operacion_cero.demo.logica;

public abstract class AgenteJuego {

    protected final String tipo;
    protected final int velocidadMutacion;
    protected final int infectividadBase;
    protected final int letalidadBase;
    protected final int resistenciaBase;
    protected final String climaFavorable;
    protected final String tratamiento;

    protected AgenteJuego(String tipo, int velocidadMutacion, int infectividadBase,
                          int letalidadBase, int resistenciaBase,
                          String climaFavorable, String tratamiento) {
        this.tipo = tipo;
        this.velocidadMutacion = velocidadMutacion;
        this.infectividadBase = infectividadBase;
        this.letalidadBase = letalidadBase;
        this.resistenciaBase = resistenciaBase;
        this.climaFavorable = climaFavorable;
        this.tratamiento = tratamiento;
    }

    /**
     * Calcula cuánto se propaga el agente en una ciudad, según sus atributos
     * (clima, humedad, densidad, higiene, salud). Cada subclase lo implementa
     * según su biología.
     *
     * @return factor multiplicador de la infectividad base (0.0 a 2.0 aprox.)
     */
    public abstract double factorPropagacion(String climaCiudad, int humedad,
                                             int densidad, int higiene,
                                             int salud, int altitud);

    /**
     * Calcula cuánto mata el agente, según su letalidad base y la salud de la ciudad.
     * Cada subclase lo ajusta a su propia biología.
     *
     * @return factor multiplicador de la letalidad base
     */
    public abstract double factorLetalidad(int salud, int altitud);

    // Getters sencillos
    public String getTipo() { return tipo; }
    public int getVelocidadMutacion() { return velocidadMutacion; }
    public int getInfectividadBase() { return infectividadBase; }
    public int getLetalidadBase() { return letalidadBase; }
    public int getResistenciaBase() { return resistenciaBase; }
    public String getClimaFavorable() { return climaFavorable; }
    public String getTratamiento() { return tratamiento; }
}