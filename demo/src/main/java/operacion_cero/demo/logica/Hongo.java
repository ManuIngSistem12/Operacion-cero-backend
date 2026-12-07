package operacion_cero.demo.logica;

public class Hongo extends AgenteJuego {

    public Hongo() {
        super("hongo", 30, 40, 50, 85,
                "Cálido y húmedo",
                "Antifúngicos");
    }

    @Override
    public double factorPropagacion(String climaCiudad, int humedad,
                                    int densidad, int higiene,
                                    int salud, int altitud) {
        double factor = 1.0;
        // Humedad alta es el mayor amplificador
        if (humedad > 75) factor += 0.4;
        else if (humedad > 60) factor += 0.2;
        // Clima mediterráneo (cálido) también ayuda
        if (climaCiudad.equals("mediterraneo")) factor += 0.2;
        // Densidad apenas influye (no se transmite tan rápido entre personas)
        return factor;
    }

    @Override
    public double factorLetalidad(int salud, int altitud) {
        double factor = 1.0;
        // Mayor en inmunodeprimidos; salud baja le ayuda más
        if (salud <= 3) factor += 0.4;
        else if (salud >= 5) factor -= 0.2;
        return Math.max(0.2, factor);
    }
}