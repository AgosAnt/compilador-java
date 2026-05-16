public class Simbolo {
    private String nombre;
    private String tipo;
    private int nivelAmbito;

    public Simbolo(String nombre, String tipo, int nivelAmbito) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.nivelAmbito = nivelAmbito;
    }

    public String getNombre() { return nombre; }
    public String getTipo() { return tipo; }
    public int getNivelAmbito() { return nivelAmbito; }

    @Override
    public String toString() {
        return "Simbolo{" + "nombre='" + nombre + "', tipo='" + tipo + "', ambito=" + nivelAmbito + '}';
    }
}

/*
La clase Simbolo representa una entrada en la tabla de símbolos, 
que almacena información sobre variables, métodos y clases durante el 
análisis semántico. Cada símbolo tiene un nombre, un tipo (por ejemplo, "int", "String", "MiClase")
y un nivel de ámbito (para manejar variables locales dentro de métodos o bloques). Esta clase es
fundamental para la verificación de tipos y la resolución de nombres en el proceso de compilación.
*/