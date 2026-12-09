package operacion_cero.demo.logica;

public class Parasito extends AgenteJuego {

    public Parasito() {
        super("parasito", 35, 50, 45, 70,
                "Tierras bajas y cálidas",
                "Antiparasitarios y control del vector");
    }

    @Override
    public double factorPropagacion(String climaCiudad, int humedad,
                                    int densidad, int higiene,
                                    int salud, int altitud) {
        double factor = 1.0;
        // Fuerte en tierras bajas y cálidas (vectores: mosquitos, chinches)
        if (altitud < 100 && climaCiudad.equals("mediterraneo")) factor += 0.5;
        else if (altitud < 100) factor += 0.2;
        // Débil en montaña
        if (altitud > 300) factor -= 0.3;
        // Higiene baja (agua, saneamiento) ayuda a helmintos
        if (higiene <= 3) factor += 0.2;
        return Math.max(0.1, factor);
    }

    @Override
    public double factorLetalidad(int salud, int altitud) {
        double factor = 1.0;
        if (salud <= 3) factor += 0.2;
        else if (salud >= 5) factor -= 0.1;
        return Math.max(0.2, factor);
    }
}