import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;


//La clase TablaSimbolos es responsable de gestionar los símbolos (variables, métodos, clases) 
//durante el análisis semántico.

public class TablaSimbolos {
    // Pila de diccionarios. Cada elemento en la pila es un nuevo ámbito (scope)
    private Stack<Map<String, Simbolo>> pilaAmbitos;
    private int nivelActual;
    
    // Lista para el entregable final (ver todos los símbolos registrados)
    private List<Simbolo> todosLosSimbolos;

    public TablaSimbolos() {
        pilaAmbitos = new Stack<>();
        todosLosSimbolos = new ArrayList<>();
        nivelActual = 0;
        entrarAmbito(); // Ámbito global
    }

    // GESTIÓN DE ÁMBITOS (Scope)
    public void entrarAmbito() {
        pilaAmbitos.push(new HashMap<>());
        nivelActual++;
    }

    public void salirAmbito() {
        if (!pilaAmbitos.isEmpty()) {
            pilaAmbitos.pop();
            nivelActual--;
        }
    }

    // DECLARACIÓN PREVIA: Insertar y buscar
    public boolean insertar(String nombre, String tipo) {
        Map<String, Simbolo> ambitoActual = pilaAmbitos.peek();
        
        // Validar que no exista en el ámbito ACTUAL (no se puede declarar dos veces)
        if (ambitoActual.containsKey(nombre)) {
            return false; 
        }

        Simbolo nuevoSimbolo = new Simbolo(nombre, tipo, nivelActual);
        ambitoActual.put(nombre, nuevoSimbolo);
        todosLosSimbolos.add(nuevoSimbolo);
        return true;
    }

    public Simbolo buscar(String nombre) {
        // Busca de adentro hacia afuera (del ámbito más local al global)
        for (int i = pilaAmbitos.size() - 1; i >= 0; i--) {
            Map<String, Simbolo> ambito = pilaAmbitos.get(i);
            if (ambito.containsKey(nombre)) {
                return ambito.get(nombre);
            }
        }
        return null; // No ha sido declarada
    }

    public List<Simbolo> getTodosLosSimbolos() {
        return todosLosSimbolos;
    }
}