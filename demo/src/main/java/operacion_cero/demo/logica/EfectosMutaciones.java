package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.Mutacion;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduce las mutaciones compradas a números que usa el motor.
 *
 * Cada mutación hace DOS cosas medibles:
 *  1. Su clase: infeccion (+contagio), letalidad (+muertes) o resistencia (frena recuperación y cura).
 *     El porcentaje sale del texto "efecto" (ej. "+20 % infectividad" -> 20 %). Sin número: 15 %.
 *  2. Un efecto propio si el nombre/efecto lo menciona:
 *     - asintomático / detección  -> el país detecta la enfermedad N días más tarde
 *     - cura ... lenta / MDR      -> la cura avanza un X % más lento
 *     - altitud / montaña         -> el agente deja de sufrir en ciudades altas
 *     - agua                      -> más contagio en ciudades con higiene baja
 *     - durmiente / latente / quiste -> rebrotes en ciudades ya limpias
 *     - desinfectante / vector / antifúngico / vacuna / cloro -> anula la medida sanitaria del país
 *
 * describir() devuelve en texto lo que hace cada una (sirve para la presentación y para la API).
 */
public class EfectosMutaciones {

    static final double PORCENTAJE_POR_DEFECTO = 15.0;
    static final double CRECIMIENTO_DIARIO = 1.35;   // para convertir "N días de retraso" en un umbral

    private static final Pattern PORCENTAJE = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*%");
    private static final Pattern DIAS = Pattern.compile("(\\d+)\\s*dia");

    private double contagio = 1.0;        // multiplica la tasa de contagio
    private double letalidad = 1.0;       // multiplica la tasa de muerte
    private double resistencia = 0.0;     // se resta de la recuperación y de la velocidad de la cura
    private double cura = 1.0;            // multiplica la velocidad de la cura (< 1 = más lenta)
    private double deteccion = 1.0;       // multiplica el umbral para que el país detecte la enfermedad
    private double aguaSucia = 0.0;       // contagio extra en ciudades con higiene < 3
    private boolean ignoraAltitud;
    private boolean latente;
    private boolean contraMedida;

    public static EfectosMutaciones de(List<Mutacion> mutaciones) {
        EfectosMutaciones ef = new EfectosMutaciones();
        for (Mutacion m : mutaciones) ef.aplicar(m, null);
        return ef;
    }

    /** Lista en español de lo que hace una mutación en el motor. */
    public static List<String> describir(Mutacion m) {
        List<String> texto = new ArrayList<>();
        new EfectosMutaciones().aplicar(m, texto);
        return texto;
    }

    private void aplicar(Mutacion m, List<String> texto) {
        String t = normalizar(m.getNombre() + " " + m.getEfecto());
        String efecto = normalizar(m.getEfecto());
        double pct = porcentaje(efecto);

        // 1) Efecto de clase
        String clase = m.getClase() == null ? "" : m.getClase().toLowerCase();
        switch (clase) {
            case "infeccion" -> {
                contagio *= 1 + pct / 100;
                anotar(texto, "+" + fmt(pct) + " % de contagio");
            }
            case "letalidad" -> {
                letalidad *= 1 + pct / 100;
                anotar(texto, "+" + fmt(pct) + " % de letalidad");
            }
            case "resistencia" -> {
                resistencia += pct / 100 / 5;   // 15 % -> recuperación y cura un 3 % más lentas
                anotar(texto, "-" + fmt(pct / 5) + " % de recuperación y velocidad de la cura");
            }
            default -> { }
        }

        // 2) Efecto propio
        if (t.contains("asintomat") || t.contains("deteccion") || t.contains("detecta")) {
            int dias = dias(efecto, 2);
            deteccion *= Math.pow(CRECIMIENTO_DIARIO, dias);
            anotar(texto, "el país detecta la enfermedad unos " + dias + " días más tarde");
        }
        if (t.contains("cura") && (t.contains("lent") || t.contains("retras"))
                || t.contains("mdr") || t.contains("multirresist")) {
            double menos = PORCENTAJE.matcher(efecto).find() && efecto.contains("cura") ? pct : 50;
            cura *= Math.max(0.2, 1 - menos / 100);
            anotar(texto, "la cura avanza un " + fmt(menos) + " % más lento");
        }
        if (t.contains("altitud") || t.contains("montan")) {
            ignoraAltitud = true;
            anotar(texto, "infecta ciudades de montaña sin penalización por altitud");
        }
        if (t.contains("agua")) {
            aguaSucia += 0.3;
            anotar(texto, "+30 % de contagio en ciudades con higiene baja (< 3)");
        }
        if (t.contains("durmient") || t.contains("latent") || t.contains("quiste")) {
            latente = true;
            anotar(texto, "puede rebrotar en ciudades que ya estaban limpias");
        }
        if (t.contains("desinfect") || t.contains("vector") || t.contains("antifung")
                || t.contains("vacuna") || t.contains("cloro") || t.contains("fumig")) {
            contraMedida = true;
            anotar(texto, "anula la medida sanitaria del país contra este agente");
        }
    }

    // ---------- Auxiliares ----------

    private static void anotar(List<String> texto, String linea) {
        if (texto != null) texto.add(linea);
    }

    static String normalizar(String s) {
        if (s == null) return "";
        String sinTildes = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    private static double porcentaje(String efecto) {
        Matcher m = PORCENTAJE.matcher(efecto);
        if (!m.find()) return PORCENTAJE_POR_DEFECTO;
        double v = Double.parseDouble(m.group(1).replace(',', '.'));
        return Math.max(1, Math.min(100, v));
    }

    private static int dias(String efecto, int porDefecto) {
        Matcher m = DIAS.matcher(efecto);
        return m.find() ? Math.max(1, Math.min(10, Integer.parseInt(m.group(1)))) : porDefecto;
    }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    // ---------- Getters ----------

    public double getContagio() { return contagio; }
    public double getLetalidad() { return letalidad; }
    public double getResistencia() { return resistencia; }
    public double getCura() { return cura; }
    public double getDeteccion() { return deteccion; }
    public double getAguaSucia() { return aguaSucia; }
    public boolean isIgnoraAltitud() { return ignoraAltitud; }
    public boolean isLatente() { return latente; }
    public boolean isContraMedida() { return contraMedida; }
}
