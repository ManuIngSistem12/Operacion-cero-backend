package operacion_cero.demo.logica;

public class Bacteria extends AgenteJuego {

    public Bacteria() {
        super("bacteria", 50, 60, 55, 55,
                "Agua contaminada, calor",
                "Antibióticos, vacunas");
    }

    @Override
    public double factorPropagacion(String climaCiudad, int humedad,
                                    int densidad, int higiene,
                                    int salud, int altitud) {
        double factor = 1.0;
        // Higiene baja le favorece mucho (agua y alimentos contaminados)
        if (higiene <= 2) factor += 0.5;
        else if (higiene == 3) factor += 0.2;
        // Humedad alta ayuda
        if (humedad > 75) factor += 0.2;
        // Clima mediterráneo (calor) favorece
        if (climaCiudad.equals("mediterraneo")) factor += 0.2;
        return factor;
    }

    @Override
    public double factorLetalidad(int salud, int altitud) {
        double factor = 1.0;
        if (salud >= 5) factor -= 0.2;      // antibióticos y UCI
        else if (salud <= 3) factor += 0.3;
        return Math.max(0.2, factor);
    }
}