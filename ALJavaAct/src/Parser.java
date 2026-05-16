import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/*
El parser implementa un análisis sintáctico descendente recursivo para el lenguaje Java para:
- Clases, métodos, campos con modificadores (public, static, etc.)
- Sentencias de control: if-else, while, for, switch, try-catch-finally
- Expresiones con operadores aritméticos y de comparación   
*/


public class Parser {
    private List<Token> tokens;
    private int posicion;

    private static final Set<String> MODIFICADORES = new HashSet<>(Arrays.asList(
            "public", "private", "protected", "static", "final", "abstract", "synchronized"
    ));

    private static final Set<String> TIPOS = new HashSet<>(Arrays.asList(
            "int", "String", "void", "boolean", "double", "float", "char", "long", "byte", "short"
    ));

    private static final Set<String> OPS_COMPARACION = new HashSet<>(Arrays.asList(
            "<", ">", "==", "!=", "<=", ">="
    ));

    public Parser(List<Token> tokens) {
        this.tokens = tokens.stream()
                .filter(t -> t.getTipo() != Token.Tipo.COMENTARIO && t.getTipo() != Token.Tipo.ERROR)
                .collect(Collectors.toList());
        this.posicion = 0;
    }

    // Métodos auxiliares


    //peek devuelve el token actual sin avanzar, o null si se llegó al final
    private Token peek() {
        if (posicion >= tokens.size()) return null;
        return tokens.get(posicion);
    }

    //peekAt permite mirar tokens con un offset sin avanzar la posición actual
    private Token peekAt(int offset) {
        int idx = posicion + offset;
        if (idx < 0 || idx >= tokens.size()) return null;
        return tokens.get(idx);
    }

    //consumir devuelve el token actual y avanza la posición, o null si se llegó al final
    private Token consumir() {
        Token t = peek();
        posicion++;
        return t;
    }

    //match verifica que el token actual tenga el lexema esperado y lo consume, o lanza error
    private void match(String lexemaEsperado) {
        Token actual = peek();
        if (actual != null && actual.getLexema().equals(lexemaEsperado)) {
            consumir();
        } else {
            String encontrado = (actual != null) ? "'" + actual.getLexema() + "'" : "fin de archivo";
            int linea = (actual != null) ? actual.getLinea() : -1;
            throw new RuntimeException(
                "Error Sintáctico en línea " + linea +
                ". Se esperaba '" + lexemaEsperado + "' pero se encontró " + encontrado);
        }
    }

    // Métodos para reconocer categorías léxicas específicas del lenguaje Java
    private boolean esModificador(String lex) { return MODIFICADORES.contains(lex); }
    private boolean esTipo(String lex)        { return TIPOS.contains(lex); }

    // =========================================================
    // BUG FIX #1 — Detectar declaraciones con tipo personalizado
    //   Reconoce el patrón:  Identificador [<...>] Identificador
    //   ej: Set<String> mods, List<Token> tokens, RuntimeException e
    // =========================================================
    private boolean esDeclaracionTipoCustomo() {
        Token t0 = peek();
        if (t0 == null || t0.getTipo() != Token.Tipo.IDENTIFICADOR) return false;

        Token t1 = peekAt(1);
        if (t1 == null) return false;

        // Caso simple: MiClase nombre
        if (t1.getTipo() == Token.Tipo.IDENTIFICADOR) return true;

        // Caso genérico: MiClase<…> nombre — escanear sin consumir
        if (t1.getLexema().equals("<")) {
            int depth = 0;
            int idx = 1;
            while (posicion + idx < tokens.size()) {
                String l = tokens.get(posicion + idx).getLexema();
                if (l.equals("<")) {
                    depth++;
                } else if (l.equals(">>")) {
                    // Java tokeniza Map<K,List<V>> como ... ">>" al final
                    depth -= 2;
                    if (depth <= 0) { idx++; break; }
                } else if (l.equals(">")) {
                    depth--;
                    if (depth <= 0) { idx++; break; }
                } else if (depth == 0) {
                    break; // carácter inesperado fuera de < >
                }
                idx++;
            }
            if (posicion + idx < tokens.size()) {
                Token afterGen = tokens.get(posicion + idx);
                // Puede venir [] antes del nombre: List<String>[] arr
                if (afterGen.getLexema().equals("[")) {
                    int skip = idx + 2; // salta [ ]
                    if (posicion + skip < tokens.size())
                        afterGen = tokens.get(posicion + skip);
                }
                return afterGen.getTipo() == Token.Tipo.IDENTIFICADOR;
            }
        }
        return false;
    }

    // =========================================================
    // BUG FIX #2 — Saltar parámetros genéricos <…> sin consumir el AST
    //   Se llama justo después de consumir el nombre del tipo.
    //   Maneja: Set<String>, Map<String,Integer>, List<? extends Foo>,
    //           Map<String, List<Integer>> (con ">>" al cierre)
    // =========================================================
    private void saltarGenericos() {
        if (peek() == null || !peek().getLexema().equals("<")) return;
        consumir(); // consume '<'
        int depth = 1;
        while (peek() != null && depth > 0) {
            String l = peek().getLexema();
            if (l.equals("<")) {
                consumir(); depth++;
            } else if (l.equals(">>")) {
                // Token ">>" cierra dos niveles (ej: Map<String,List<V>>)
                consumir(); depth -= 2;
            } else if (l.equals(">")) {
                consumir(); depth--;
            } else {
                consumir();
            }
        }
    }


    //Punto de entrada para el análisis sintáctico: devuelve el nodo raíz del AST
    public ASTNode parsear() {
        BloqueNode programa = new BloqueNode();
        while (posicion < tokens.size()) {
            ASTNode inst = parsearInstruccion();
            if (inst != null) programa.addInstruccion(inst);
        }
        return programa;
    }


    /*Instrucción puede ser una declaración de clase, método, variable, 
    o una sentencia de control o expresión
    */

    private ASTNode parsearInstruccion() {
        Token actual = peek();
        if (actual == null) return null;
        String lex = actual.getLexema();

        // --- Anotaciones Java (@Override, @Table(name="x"), etc.) ---
        if (lex.equals("@")) {
            consumir(); // consume '@'
            if (peek() != null) consumir(); // consume nombre de la anotación
            if (peek() != null && peek().getLexema().equals("(")) {
                consumir();
                int depth = 1;
                while (peek() != null && depth > 0) {
                    String l = consumir().getLexema();
                    if (l.equals("(")) depth++;
                    else if (l.equals(")")) depth--;
                }
            }
            return null;
        }

        // If
        if (lex.equals("if")) {
            consumir();
            match("(");
            ASTNode condicion = parsearExpresion();
            match(")");
            BloqueNode cuerpoIf = parsearCuerpoBloque();
            ASTNode cuerpoElse = null;
            if (peek() != null && peek().getLexema().equals("else")) {
                consumir();
                cuerpoElse = peek() != null && peek().getLexema().equals("if")
                        ? parsearInstruccion()
                        : parsearCuerpoBloque();
            }
            return new IfNode(condicion, cuerpoIf, cuerpoElse);
        }

        // While
        if (lex.equals("while")) {
            consumir();
            match("(");
            ASTNode condicion = parsearExpresion();
            match(")");
            return new WhileNode(condicion, parsearCuerpoBloque());
        }

        // For
        if (lex.equals("for")) {
            consumir();
            match("(");
            int depth = 1;
            while (peek() != null && depth > 0) {
                String l = peek().getLexema();
                if (l.equals("("))      { consumir(); depth++; }
                else if (l.equals(")")) { consumir(); depth--; }
                else consumir();
            }
            return parsearCuerpoBloque();
        }

        // Switch
        if (lex.equals("switch")) {
            consumir();
            match("(");
            parsearExpresion();
            match(")");
            match("{");
            int depth = 1;
            while (peek() != null && depth > 0) {
                String l = peek().getLexema();
                if (l.equals("{"))      { consumir(); depth++; }
                else if (l.equals("}")) { consumir(); depth--; }
                else consumir();
            }
            return null;
        }

        //Break y Continue
        if (lex.equals("break") || lex.equals("continue")) {
            consumir();
            if (peek() != null && peek().getLexema().equals(";")) consumir();
            return null;
        }

        // Return
        if (lex.equals("return")) {
            consumir();
            ASTNode expr = null;
            if (peek() != null && !peek().getLexema().equals(";")) {
                expr = parsearExpresion();
            }
            match(";");
            return new RetornoNode(expr);
        }

        // Throw
        if (lex.equals("throw")) {
            consumir();
            parsearExpresion();
            if (peek() != null && peek().getLexema().equals(";")) consumir();
            return null;
        }

        // Try-Catch-Finally
        if (lex.equals("try")) {
            consumir();
            parsearCuerpoBloque(); // bloque try
            while (peek() != null && peek().getLexema().equals("catch")) {
                consumir(); // consume 'catch'
                match("(");
                // Consume el parámetro de la excepción
                int depth = 1;
                while (peek() != null && depth > 0) {
                    String l = peek().getLexema();
                    if (l.equals("(")) { consumir(); depth++; }
                    else if (l.equals(")")) { consumir(); depth--; }
                    else consumir();
                }
                parsearCuerpoBloque();
            }
            if (peek() != null && peek().getLexema().equals("finally")) {
                consumir();
                parsearCuerpoBloque();
            }
            return null;
        }

        // Modificadores (public, static, etc.) pueden preceder a clases, métodos o variables
        if (esModificador(lex)) {
            List<String> mods = consumirModificadores();
            return parsearDeclaracionConModificadores(mods);
        }

        // Clase sin modificadores: public class MiClase { ... }
        if (lex.equals("class")) {
            return parsearClase(new ArrayList<>());
        }

        // Tipo primitivo o personalizado sin modificadores: int x;  String nombre;  MiClase obj;
        if (esTipo(lex)) {
            return parsearTipoYDeclaracion(new ArrayList<>());
        }

        // BUG FIX #1 — Tipo de clase personalizada: List<Token> tokens = ...; 
        if (actual.getTipo() == Token.Tipo.IDENTIFICADOR && esDeclaracionTipoCustomo()) {
            return parsearTipoYDeclaracion(new ArrayList<>());
        }

        // --- Asignación simple: x = expr; ---
        if (actual.getTipo() == Token.Tipo.IDENTIFICADOR && posicion + 1 < tokens.size()) {
            Token siguiente = peekAt(1);

            if (siguiente != null && siguiente.getLexema().equals("=")) {
                Token id = consumir();
                consumir(); // consume '='
                ASTNode expresion = parsearExpresion();
                match(";");
                return new AsignacionNode(id.getLexema(), expresion);
            }

            // Asignaciones compuestas: x += expr;
            if (siguiente != null && siguiente.getTipo() == Token.Tipo.OPERADOR) {
                String op = siguiente.getLexema();
                if (op.equals("+=") || op.equals("-=") || op.equals("*=")
                        || op.equals("/=") || op.equals("%=")) {
                    Token id = consumir();
                    consumir();
                    ASTNode expresion = parsearExpresion();
                    match(";");
                    String arithOp = String.valueOf(op.charAt(0));
                    return new AsignacionNode(id.getLexema(),
                            new OperacionBinariaNode(new IdentificadorNode(id.getLexema()), arithOp, expresion));
                }
                // Sentencias: x++; x--;
                if (op.equals("++") || op.equals("--")) {
                    Token id = consumir();
                    consumir();
                    if (peek() != null && peek().getLexema().equals(";")) consumir();
                    String arithOp = op.startsWith("+") ? "+" : "-";
                    return new AsignacionNode(id.getLexema(),
                            new OperacionBinariaNode(new IdentificadorNode(id.getLexema()), arithOp, new LiteralNode("1")));
                }
            }
        }

        // --- Expresión como instrucción (llamadas a métodos, etc.) ---
        ASTNode expr = parsearExpresion();
        if (peek() != null && peek().getLexema().equals(";")) consumir();
        return expr;
    }



    //Bloque de código: { instr1; instr2; ... }

    private BloqueNode parsearCuerpoBloque() {
        BloqueNode bloque = new BloqueNode();
        if (peek() != null && peek().getLexema().equals("{")) {
            match("{");
            while (peek() != null && !peek().getLexema().equals("}")) {
                bloque.addInstruccion(parsearInstruccion());
            }
            match("}");
        } else {
            ASTNode inst = parsearInstruccion();
            if (inst != null) bloque.addInstruccion(inst);
        }
        return bloque;
    }


    // Modificadores y declaración de clase, método o variable

    private List<String> consumirModificadores() {
        List<String> mods = new ArrayList<>();
        while (peek() != null && esModificador(peek().getLexema())) {
            mods.add(consumir().getLexema());
        }
        return mods;
    }

    private ASTNode parsearDeclaracionConModificadores(List<String> mods) {
        Token actual = peek();
        if (actual == null) return null;
        if (actual.getLexema().equals("class"))   return parsearClase(mods);
        if (esTipo(actual.getLexema()))           return parsearTipoYDeclaracion(mods);
        // BUG FIX #1 — tipo de clase personalizada tras modificadores
        // ej: private static final Set<String> MODS = ...;
        if (actual.getTipo() == Token.Tipo.IDENTIFICADOR) return parsearTipoYDeclaracion(mods);
        return null;
    }


    //Declaración de clase: public class MiClase { ... }

    private ASTNode parsearClase(List<String> mods) {
        match("class");
        Token nombre = consumir();

        // Saltar 'extends Foo' o 'implements Bar, Baz'
        while (peek() != null
                && (peek().getLexema().equals("extends") || peek().getLexema().equals("implements"))) {
            consumir();
            // Consume lista de tipos separados por comas hasta '{'
            while (peek() != null && !peek().getLexema().equals("{")) {
                consumir();
            }
        }

        match("{");
        List<ASTNode> miembros = new ArrayList<>();
        while (peek() != null && !peek().getLexema().equals("}")) {
            ASTNode miembro = parsearInstruccion();
            if (miembro != null) miembros.add(miembro);
        }
        match("}");
        return new ClaseNode(nombre.getLexema(), mods, miembros);
    }


    //Declaración de método o variable: int x;  String nombre;  MiClase obj;  void foo() { ... }

    private ASTNode parsearTipoYDeclaracion(List<String> mods) {
        Token tokenTipo = consumir(); // consume el nombre del tipo

        // BUG FIX #2 — Saltar parámetros genéricos: Set<String>, Map<K,V>, etc.
        saltarGenericos();

        // Soporte para arrays: int[], String[]
        boolean esArray = false;
        if (peek() != null && peek().getLexema().equals("[")) {
            consumir();
            if (peek() != null && peek().getLexema().equals("]")) consumir();
            esArray = true;
        }
        String tipoStr = tokenTipo.getLexema() + (esArray ? "[]" : "");

        // Después del tipo debe venir el nombre (IDENTIFICADOR)
        Token tokenNombre = peek();
        if (tokenNombre == null || tokenNombre.getTipo() != Token.Tipo.IDENTIFICADOR) {
            String encontrado = (tokenNombre != null) ? "'" + tokenNombre.getLexema() + "'" : "fin de archivo";
            throw new RuntimeException(
                "Error Sintáctico en línea " + tokenTipo.getLinea() +
                ": después del tipo '" + tipoStr + "' se esperaba el nombre, " +
                "pero se encontró " + encontrado + ". " +
                "Ejemplo: " + tipoStr + " miVariable = " + ejemploValor(tipoStr) + ";");
        }
        tokenNombre = consumir();

        // Es un método si sigue '('
        if (peek() != null && peek().getLexema().equals("(")) {
            match("(");
            List<String> params = parsearParametros();
            match(")");
            // Soporte throws: void foo() throws Ex { }
            if (peek() != null && peek().getLexema().equals("throws")) {
                consumir();
                while (peek() != null && !peek().getLexema().equals("{")) consumir();
            }
            // Método abstracto o de interfaz: termina en ';'
            if (peek() != null && peek().getLexema().equals(";")) {
                consumir();
                return new MetodoNode(tokenNombre.getLexema(), tipoStr, mods,
                        new ArrayList<>(), new BloqueNode());
            }
            BloqueNode cuerpo = parsearCuerpoBloque();
            return new MetodoNode(tokenNombre.getLexema(), tipoStr, mods, params, cuerpo);
        }

        // Es una variable
        ASTNode expresion = null;
        if (peek() != null && peek().getLexema().equals("=")) {
            consumir(); // consume '='
            expresion = parsearExpresion();
        }
        match(";");
        return new DeclaracionVarNode(tipoStr, tokenNombre.getLexema(), expresion);
    }

//Parametros y argumentos de métodos: (int x, String nombre, List<Token> tokens)

    private List<String> parsearParametros() {
        List<String> params = new ArrayList<>();
        while (peek() != null && !peek().getLexema().equals(")")) {
            Token tokenTipo = consumir();
            // Saltar generics en tipo de parámetro: List<String> nombres
            saltarGenericos();
            boolean esArray = false;
            if (peek() != null && peek().getLexema().equals("[")) {
                consumir();
                if (peek() != null && peek().getLexema().equals("]")) consumir();
                esArray = true;
            }
            String tipoParam = tokenTipo.getLexema() + (esArray ? "[]" : "");
            String nombreParam = "";
            if (peek() != null && !peek().getLexema().equals(")") && !peek().getLexema().equals(",")) {
                nombreParam = consumir().getLexema();
            }
            params.add(tipoParam + (nombreParam.isEmpty() ? "" : " " + nombreParam));
            if (peek() != null && peek().getLexema().equals(",")) consumir();
        }
        return params;
    }

    private List<ASTNode> parsearArgumentos() {
        List<ASTNode> args = new ArrayList<>();
        if (peek() != null && !peek().getLexema().equals(")")) {
            args.add(parsearExpresion());
            while (peek() != null && peek().getLexema().equals(",")) {
                consumir();
                args.add(parsearExpresion());
            }
        }
        return args;
    }

    
    //Expresiones con operadores aritméticos y de comparación

    private ASTNode parsearExpresion() {
        ASTNode nodoIzq = parsearSuma();
        Token actual = peek();
        // Operadores de comparación — NO incluir '<' y '>' aquí si podrían
        // ser paréntesis de genéricos; el contexto de expresión ya los resolvió
        while (actual != null && actual.getTipo() == Token.Tipo.OPERADOR &&
               OPS_COMPARACION.contains(actual.getLexema())) {
            Token op = consumir();
            ASTNode nodoDer = parsearSuma();
            nodoIzq = new OperacionBinariaNode(nodoIzq, op.getLexema(), nodoDer);
            actual = peek();
        }
        return nodoIzq;
    }

    // Suma y resta
    private ASTNode parsearSuma() {
        ASTNode nodoIzq = parsearTermino();
        Token actual = peek();
        while (actual != null && actual.getTipo() == Token.Tipo.OPERADOR &&
               (actual.getLexema().equals("+") || actual.getLexema().equals("-"))) {
            Token op = consumir();
            ASTNode nodoDer = parsearTermino();
            nodoIzq = new OperacionBinariaNode(nodoIzq, op.getLexema(), nodoDer);
            actual = peek();
        }
        return nodoIzq;
    }

    // Multiplicación, división y módulo
    private ASTNode parsearTermino() {
        ASTNode nodoIzq = parsearFactor();
        Token actual = peek();
        while (actual != null && actual.getTipo() == Token.Tipo.OPERADOR &&
               (actual.getLexema().equals("*") || actual.getLexema().equals("/"))) {
            Token op = consumir();
            ASTNode nodoDer = parsearFactor();
            nodoIzq = new OperacionBinariaNode(nodoIzq, op.getLexema(), nodoDer);
            actual = peek();
        }
        return nodoIzq;
    }

    // Factor: literales, identificadores, llamadas a métodos, paréntesis, operadores unarios
    private ASTNode parsearFactor() {
        Token actual = peek();
        if (actual == null) throw new RuntimeException("Fin de archivo inesperado en expresión.");
        String lex = actual.getLexema();

        // Literales numéricos y strings
        if (actual.getTipo() == Token.Tipo.LITERAL_NUM ||
            actual.getTipo() == Token.Tipo.LITERAL_STRING) {
            return new LiteralNode(consumir().getLexema());
        }

        // BUG FIX #3 — LITERAL_CHAR ahora reconocido ('a', '\n', etc.)
        if (actual.getTipo() == Token.Tipo.LITERAL_CHAR) {
            return new LiteralNode(consumir().getLexema());
        }

        // Literales booleanos y null
        if (lex.equals("true") || lex.equals("false") || lex.equals("null")) {
            return new LiteralNode(consumir().getLexema());
        }

        // Creación de objetos: new Clase(args) | new tipo[size]
        if (lex.equals("new")) {
            consumir();
            String className = (peek() != null) ? consumir().getLexema() : "Object";
            saltarGenericos(); // new ArrayList<>() o new HashMap<String,Integer>()
            if (peek() != null && peek().getLexema().equals("[")) {
                consumir();
                if (peek() != null && !peek().getLexema().equals("]")) parsearExpresion();
                if (peek() != null && peek().getLexema().equals("]")) consumir();
            } else if (peek() != null && peek().getLexema().equals("(")) {
                consumir();
                parsearArgumentos();
                match(")");
            }
            return new LiteralNode("new " + className);
        }

        // Expresión parentizada: (expr)
        if (lex.equals("(")) {
            consumir();
            ASTNode interno = parsearExpresion();
            match(")");
            return interno;
        }

        // Operadores unarios: !, -, +
        if (actual.getTipo() == Token.Tipo.OPERADOR) {
            if (lex.equals("!") || lex.equals("-") || lex.equals("+")) {
                consumir();
                ASTNode operando = parsearFactor();
                return new OperacionBinariaNode(new LiteralNode("0"), lex, operando);
            }
        }

        // Identificadores y palabras reservadas usables como expresión
        if (actual.getTipo() == Token.Tipo.IDENTIFICADOR ||
            actual.getTipo() == Token.Tipo.PALABRA_RESERVADA) {

            if (actual.getTipo() == Token.Tipo.PALABRA_RESERVADA && esPalabraDeControl(lex)) {
                throw new RuntimeException(
                    "Factor no válido -> '" + lex + "' en línea " + actual.getLinea());
            }

            String nombre = consumir().getLexema();
            ASTNode nodo;

            if (peek() != null && peek().getLexema().equals("(")) {
                consumir();
                List<ASTNode> args = parsearArgumentos();
                match(")");
                nodo = new LlamadaMetodoNode(null, nombre, args);
            } else {
                nodo = new IdentificadorNode(nombre);
            }

            // Acceso encadenado: obj.campo, obj.metodo(args), obj.campo.otro
            while (peek() != null && peek().getLexema().equals(".")) {
                consumir();
                Token tokenMiembro = peek();
                if (tokenMiembro == null) break;
                consumir();
                String nombreMiembro = tokenMiembro.getLexema();
                if (peek() != null && peek().getLexema().equals("(")) {
                    consumir();
                    List<ASTNode> args = parsearArgumentos();
                    match(")");
                    nodo = new LlamadaMetodoNode(nodo, nombreMiembro, args);
                } else {
                    nodo = new AccesoMiembroNode(nodo, nombreMiembro);
                }
            }

            // Operadores postfijos: x++, x--
            if (peek() != null && peek().getTipo() == Token.Tipo.OPERADOR) {
                String postOp = peek().getLexema();
                if (postOp.equals("++") || postOp.equals("--")) consumir();
            }

            return nodo;
        }

        throw new RuntimeException(
            "Factor no válido -> '" + lex + "' en línea " + actual.getLinea());
    }


    //Auxiliares para manejo de palabras reservadas y ejemplos de valores según tipo

    private boolean esPalabraDeControl(String lex) {
        switch (lex) {
            case "if": case "else": case "while": case "for":
            case "switch": case "case": case "break": case "default":
            case "return": case "class":
            case "public": case "private": case "protected":
            case "static": case "final": case "abstract":
            case "int": case "void": case "boolean":
            case "double": case "float": case "char": case "long":
                return true;
            default:
                return false;
        }
    }

    // Devuelve un ejemplo de valor literal para un tipo dado, útil para mensajes de error
    private static String ejemploValor(String tipo) {
        switch (tipo) {
            case "int":     case "long":  return "0";
            case "double":  case "float": return "0.0";
            case "boolean":               return "true";
            case "char":                  return "'a'";
            case "String":                return "\"texto\"";
            default:                      return "<valor>";
        }
    }
}