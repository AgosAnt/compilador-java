import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AnalizadorSemantico {
    private TablaSimbolos tabla;
    private List<String> errores;

    // Operadores que producen resultado booleano
    private static final Set<String> OPS_COMPARACION = new HashSet<>(Arrays.asList(
            "<", ">", "==", "!=", "<=", ">="
    ));

    public AnalizadorSemantico() {
        this.tabla = new TablaSimbolos();
        this.errores = new ArrayList<>();
    }

    public void analizar(ASTNode raiz) {
        visitar(raiz);
    }

    public List<String> getErrores() { return errores; }
    public TablaSimbolos getTablaSimbolos() { return tabla; }


    /*Recorrido recursivo del AST
- Cada nodo se procesa según su tipo, realizando las validaciones semánticas correspondientes.*/
    private String visitar(ASTNode nodo) {
        if (nodo == null) return "void";

        //Si es un bloque de código, se crea un nuevo ámbito para las variables declaradas dentro del bloque.
        if (nodo instanceof BloqueNode) {
            tabla.entrarAmbito();
            for (ASTNode inst : ((BloqueNode) nodo).instrucciones) {
                visitar(inst);
            }
            tabla.salirAmbito();
            return "void";
        }

        // Declaración de clase  ->  visitar sus miembros en nuevo ámbito
        if (nodo instanceof ClaseNode) {
            ClaseNode clase = (ClaseNode) nodo;
            tabla.entrarAmbito();
            for (ASTNode miembro : clase.miembros) {
                visitar(miembro);
            }
            tabla.salirAmbito();
            return "void";
        }


        // Declaración de método  ->  registrar parámetros y visitar cuerpo
        if (nodo instanceof MetodoNode) {
            MetodoNode metodo = (MetodoNode) nodo;
            tabla.entrarAmbito();
            // Registrar parámetros en la tabla de símbolos
            for (String param : metodo.parametros) {
                // Formato esperado: "tipo nombre"  (ej. "int a", "String[] args")
                String[] partes = param.split(" ", 2);
                if (partes.length == 2 && !partes[1].isEmpty()) {
                    tabla.insertar(partes[1].trim(), partes[0].trim());
                }
            }
            visitar(metodo.cuerpo);
            tabla.salirAmbito();
            return metodo.tipoRetorno;
        }


        // Declaración de variable   tipo id [= expr];
        if (nodo instanceof DeclaracionVarNode) {
            DeclaracionVarNode dec = (DeclaracionVarNode) nodo;

            // Validar que no esté declarada en el mismo ámbito
            boolean insertado = tabla.insertar(dec.identificador, dec.tipoDato);
            if (!insertado) {
                errores.add("SEM-001: La variable '" + dec.identificador +
                        "' ya está declarada en este ámbito.");
            }

            // Chequeo de tipos en la inicialización
            if (dec.expresion != null) {
                String tipoExpresion = visitar(dec.expresion);
                if (!sonTiposCompatibles(dec.tipoDato, tipoExpresion)) {
                    errores.add("SEM-002: Incompatibilidad de tipos en declaración de '" +
                            dec.identificador + "'. Se esperaba '" + dec.tipoDato +
                            "' " + ejemploValorSem(dec.tipoDato) +
                            " pero se obtuvo '" + tipoExpresion + "'.");
                }
            }
            return dec.tipoDato;
        }

        // Asignación   id = expr;
        if (nodo instanceof AsignacionNode) {
            AsignacionNode asig = (AsignacionNode) nodo;
            Simbolo sim = tabla.buscar(asig.identificador);
            if (sim == null) {
                errores.add("SEM-004: La variable '" + asig.identificador +
                        "' no ha sido declarada antes de asignarse.");
            } else {
                String tipoExpr = visitar(asig.expresion);
                if (!sonTiposCompatibles(sim.getTipo(), tipoExpr)) {
                    errores.add("SEM-002: Incompatibilidad de tipos en asignación a '" +
                            asig.identificador + "'. Se esperaba '" + sim.getTipo() +
                            "' " + ejemploValorSem(sim.getTipo()) +
                            " pero se obtuvo '" + tipoExpr + "'.");
                }
            }
            return "void";
        }

        // Operación binaria   x + y  |  a < b
        if (nodo instanceof OperacionBinariaNode) {
            OperacionBinariaNode op = (OperacionBinariaNode) nodo;
            String tipoIzq = visitar(op.izquierda);
            String tipoDer = visitar(op.derecha);
            boolean esComparacion = OPS_COMPARACION.contains(op.operador);

            /* Estos ifs validan las combinaciones de tipos permitidas para operadores binarios:
               - Operadores aritméticos y de comparación entre int -> resultado int o boolean
               - Concatenación de strings con +
               - Operadores lógicos entre booleanos
               - Cualquier combinación que no sea compatible reporta error (si no viene ya de un error previo)
             */

            if (tipoIzq.equals("int") && tipoDer.equals("int")) {
                // Los operadores de comparación producen boolean; los aritméticos, int
                return esComparacion ? "boolean" : "int";
            } else if (tipoIzq.equals("String") && tipoDer.equals("String") && op.operador.equals("+")) {
                // Concatenación de strings
                return "String";
            } else if (tipoIzq.equals("boolean") || tipoDer.equals("boolean")) {
                // Operaciones lógicas entre booleanos
                return "boolean";
            } else if (!tipoIzq.equals("error") && !tipoDer.equals("error")) {
                // Solo reportamos error si no viene ya de un error previo (para evitar cascadas)
                errores.add("SEM-003: Operador '" + op.operador +
                        "' no definido para los tipos '" + tipoIzq + "' y '" + tipoDer + "'.");
                return "error";
            }
            return "error";
        }


        /* Identificador   x  |  System.out
              - Se busca en la tabla de símbolos; si no se encuentra, se reporta error a menos que parezca un nombre de clase/sistema (System, String, etc.)
              - El tipo del identificador se obtiene de la tabla de símbolos para validaciones posteriores. 
              */
        if (nodo instanceof IdentificadorNode) {
            IdentificadorNode id = (IdentificadorNode) nodo;
            Simbolo sim = tabla.buscar(id.nombre);
            if (sim == null) {
                // Solo reportamos si no parece ser un nombre de clase/sistema
                if (!esNombreSistema(id.nombre)) {
                    errores.add("SEM-004: La variable '" + id.nombre + "' no ha sido declarada.");
                }
                return "error";
            }
            return sim.getTipo();
        }


        // Literal   5  |  "hola"
        if (nodo instanceof LiteralNode) {
            LiteralNode lit = (LiteralNode) nodo;
            if (lit.valor.startsWith("\"")) return "String";
            if (lit.valor.contains("."))    return "double";
            return "int";
        }


        /* Llamada a método   System.out.println(x)  |  foo(a) 
        ayuda a validar que los argumentos pasados a un método sean compatibles con los parámetros 
        esperados, aunque sin una tabla de métodos completa solo podemos asumir "void" como tipo 
        de retorno para no generar errores adicionales.
        */
        if (nodo instanceof LlamadaMetodoNode) {
            LlamadaMetodoNode call = (LlamadaMetodoNode) nodo;
            if (call.objeto != null) visitar(call.objeto);
            for (ASTNode arg : call.argumentos) {
                visitar(arg);
            }
            return "void"; // El tipo de retorno real requeriría tabla de métodos
        }


        // Acceso a miembro   System.out  |  obj.campo
        if (nodo instanceof AccesoMiembroNode) {
            AccesoMiembroNode acc = (AccesoMiembroNode) nodo;
            visitar(acc.objeto);
            return "void"; // No tenemos info de tipos de campos sin análisis profundo
        }

        //If
        if (nodo instanceof IfNode) {
            IfNode ifn = (IfNode) nodo;
            visitar(ifn.condicion);
            visitar(ifn.cuerpo);
            if (ifn.cuerpoElse != null) visitar(ifn.cuerpoElse);
            return "void";
        }

        //While 
        if (nodo instanceof WhileNode) {
            WhileNode wn = (WhileNode) nodo;
            visitar(wn.condicion);
            visitar(wn.cuerpo);
            return "void";
        }

        //Return
        if (nodo instanceof RetornoNode) {
            RetornoNode ret = (RetornoNode) nodo;
            if (ret.expresion != null) return visitar(ret.expresion);
            return "void";
        }

        return "void";
    }


    // Auxiliares

    /*
     - Compatibilidad de tipos: "error" siempre es compatible para no generar cascadas.
     - "void" es compatible con cualquier tipo esperado (para no marcar llamadas a método).
     */
    private boolean sonTiposCompatibles(String tipoEsperado, String tipoObtenido) {
        if (tipoObtenido.equals("error") || tipoObtenido.equals("void")) return true;
        if (tipoEsperado.equals("double") && tipoObtenido.equals("int")) return true; // int → double es válido
        return tipoEsperado.equals(tipoObtenido);
    }

    /*
     - Nombres de clases del sistema Java que no necesitan declaración.
     - Evita falsos positivos en "SEM-004" para System, String, Math, etc.
     */
    private boolean esNombreSistema(String nombre) {
        switch (nombre) {
            case "System": case "Math": case "String": case "Integer":
            case "Double": case "Boolean": case "Character": case "Long":
            case "out": case "in": case "err": case "println": case "print":
            case "args": case "main":
                return true;
            default:
                return false;
        }
    }

    /*
      Devuelve un hint de ejemplo para el tipo esperado — mejora los mensajes SEM-002.
      los hints ayudan a los estudiantes a entender qué tipo de valor se esperaba, 
      lo que facilita la corrección de errores de tipo.
     */
    private String ejemploValorSem(String tipo) {
        switch (tipo) {
            case "int":     return "(número entero, ej: 5)";
            case "long":    return "(número entero largo, ej: 1000L)";
            case "double":  return "(número decimal, ej: 3.14)";
            case "float":   return "(número decimal, ej: 3.14)";
            case "boolean": return "(true o false)";
            case "char":    return "(carácter, ej: 'a')";
            case "String":  return "(cadena de texto, ej: \"hola\")";
            default:        return "";
        }
    }
}