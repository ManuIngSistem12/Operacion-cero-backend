package operacion_cero.demo.logica;

public class Virus extends AgenteJuego {

    public Virus() {
        super("virus", 90, 75, 40, 20,
                "Frío / espacios cerrados",
                "Vacunas, antivirales");
    }

    @Override
    public double factorPropagacion(String climaCiudad, int humedad,
                                    int densidad, int higiene,
                                    int salud, int altitud) {
        double factor = 1.0;
        // Se propaga mejor en clima frío (oceánico o continental)
        if (climaCiudad.equals("oceanico") || climaCiudad.equals("continental")) factor += 0.3;
        // Densidad urbana ayuda mucho (gotas, contacto)
        if (densidad > 8000) factor += 0.4;
        else if (densidad > 4000) factor += 0.2;
        // Higiene no ayuda tanto contra un virus respiratorio
        if (higiene <= 3) factor += 0.1;
        return factor;
    }

    @Override
    public double factorLetalidad(int salud, int altitud) {
        // Salud buena baja la letalidad
        double factor = 1.0;
        if (salud >= 5) factor -= 0.3;
        else if (salud <= 3) factor += 0.2;
        return Math.max(0.2, factor);
    }
}