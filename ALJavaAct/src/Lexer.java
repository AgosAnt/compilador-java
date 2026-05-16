import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Lexer {

    // ── Estados del autómata ──────────────────────────────────────────────────
    // 0  INICIAL
    // 1  IDENTIFICADOR / PALABRA RESERVADA
    // 2  ENTERO
    // 3  DECIMAL
    // 4  STRING LITERAL      ("...")
    // 5  DECISIÓN SLASH      (/ → comment o operador)
    // 6  COMENTARIO LÍNEA    (//)
    // 7  COMENTARIO BLOQUE   (/* ... */)
    // 8  OPERADOR COMPUESTO  (++, ==, !=, ->, etc.)
    // 9  CHAR LITERAL        ('...')
    // 10 ESCAPE EN STRING    ("...\X..." — consume el char tras '\')
    // 11 ESCAPE EN CHAR      ('\X'     — consume el char tras '\')
    // ─────────────────────────────────────────────────────────────────────────

    private static final List<String> RESERVADAS = Arrays.asList(
        // Tipos primitivos y void
        "void", "int", "long", "double", "float", "char", "boolean", "byte", "short",
        // Modificadores de acceso / clase
        "public", "private", "protected", "static", "final", "abstract",
        "synchronized", "transient", "volatile", "native", "strictfp",
        // Definición de tipos
        "class", "interface", "enum", "extends", "implements",
        // Control de flujo
        "if", "else", "for", "while", "do", "switch", "case", "break",
        "continue", "default", "return",
        // Manejo de excepciones
        "try", "catch", "finally", "throw", "throws",
        // Referencias
        "new", "this", "super", "instanceof",
        // Literales
        "true", "false", "null",
        // Paquetes / imports
        "import", "package",
        // Nombres muy usados del runtime de Java (para colorear igual que reservadas)
        "main", "String", "System", "out", "println", "print"
    );

    public List<Token> analizar(String codigoFuente) {
        List<Token> tokens = new ArrayList<>();
        // Añadir espacio al final para que el último token siempre se "cierre"
        codigoFuente = codigoFuente + " ";

        int estado       = 0;
        String lexema    = "";
        int i            = 0;
        int lineaActual  = 1;
        int colActual    = 1;
        int inicioToken  = 0;

        while (i < codigoFuente.length()) {
            char c = codigoFuente.charAt(i);

            switch (estado) {

                // ── ESTADO 0: INICIAL ─────────────────────────────────────
                case 0:
                    lexema      = "";
                    inicioToken = i;

                    if (c == ' ' || c == '\t' || c == '\r') {
                        // Espacios ignorados
                    } else if (c == '\n') {
                        lineaActual++;
                        colActual = 0;
                    } else if (Character.isLetter(c) || c == '_') {
                        estado  = 1;
                        lexema += c;
                    } else if (Character.isDigit(c)) {
                        estado  = 2;
                        lexema += c;
                    } else if (c == '"') {
                        estado  = 4;
                        lexema += c;
                    } else if (c == '\'') {
                        estado  = 9;
                        lexema += c;
                    } else if (c == '/') {
                        estado  = 5;
                        lexema += c;
                    } else if (esOperador(c)) {
                        estado  = 8;
                        lexema += c;
                    } else if (esDelimitador(c)) {
                        lexema += c;
                        tokens.add(new Token(Token.Tipo.DELIMITADOR, lexema,
                                lineaActual, colActual, inicioToken));
                    } else {
                        // Carácter no reconocido → ERROR léxico
                        lexema += c;
                        tokens.add(new Token(Token.Tipo.ERROR, lexema,
                                lineaActual, colActual, inicioToken));
                    }
                    break;

                // ── ESTADO 1: IDENTIFICADOR / RESERVADA ──────────────────
                case 1:
                    if (Character.isLetterOrDigit(c) || c == '_') {
                        lexema += c;
                    } else {
                        Token.Tipo tipo = RESERVADAS.contains(lexema)
                                ? Token.Tipo.PALABRA_RESERVADA
                                : Token.Tipo.IDENTIFICADOR;
                        tokens.add(new Token(tipo, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0; i--; colActual--;
                    }
                    break;

                // ── ESTADO 2: ENTERO ──────────────────────────────────────
                case 2:
                    if (Character.isDigit(c)) {
                        lexema += c;
                    } else if (c == '.') {
                        estado  = 3;
                        lexema += c;
                    } else if (c == 'L' || c == 'l') {
                        // Sufijo long: 1000L, 1000l
                        lexema += c;
                        tokens.add(new Token(Token.Tipo.LITERAL_NUM, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0;
                    } else {
                        tokens.add(new Token(Token.Tipo.LITERAL_NUM, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0; i--; colActual--;
                    }
                    break;

                // ── ESTADO 3: DECIMAL ─────────────────────────────────────
                case 3:
                    if (Character.isDigit(c)) {
                        lexema += c;
                    } else if (c == 'f' || c == 'F' || c == 'd' || c == 'D') {
                        // Sufijo float/double: 3.14f, 2.0d
                        lexema += c;
                        tokens.add(new Token(Token.Tipo.LITERAL_NUM, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0;
                    } else {
                        tokens.add(new Token(Token.Tipo.LITERAL_NUM, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0; i--; colActual--;
                    }
                    break;

                // ── ESTADO 4: STRING LITERAL ──────────────────────────────
                // BUG FIX: '\\' dentro del string pasaba directo a ERROR
                case 4:
                    lexema += c;
                    if (c == '\\') {
                        estado = 10;                    // → consumir char de escape
                    } else if (c == '"') {
                        tokens.add(new Token(Token.Tipo.LITERAL_STRING, lexema, lineaActual,
                                colActual - lexema.length() + 1, inicioToken));
                        estado = 0;
                    } else if (c == '\n') {
                        // String sin cerrar antes del salto de línea
                        tokens.add(new Token(Token.Tipo.ERROR, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        lineaActual++; colActual = 0; estado = 0;
                    }
                    break;

                // ── ESTADO 5: DECISIÓN SLASH ──────────────────────────────
                case 5:
                    if (c == '/') {
                        estado  = 6;
                        lexema += c;
                    } else if (c == '*') {
                        estado  = 7;
                        lexema += c;
                    } else {
                        tokens.add(new Token(Token.Tipo.OPERADOR, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0; i--; colActual--;
                    }
                    break;

                // ── ESTADO 6: COMENTARIO DE LÍNEA (//) ───────────────────
                case 6:
                    if (c == '\n') {
                        tokens.add(new Token(Token.Tipo.COMENTARIO, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        lineaActual++; colActual = 0; estado = 0;
                    } else {
                        lexema += c;
                    }
                    break;

                // ── ESTADO 7: COMENTARIO DE BLOQUE (/* ... */) ───────────
                case 7:
                    lexema += c;
                    if (c == '\n') {
                        lineaActual++; colActual = 0;
                    } else if (lexema.endsWith("*/")) {
                        tokens.add(new Token(Token.Tipo.COMENTARIO, lexema, lineaActual,
                                colActual - lexema.length() + 1, inicioToken));
                        estado = 0;
                    }
                    break;

                // ── ESTADO 8: OPERADORES COMPUESTOS (++, ==, !=, ->, etc.) ─
                case 8:
                    if (esOperador(c)) {
                        lexema += c;
                    } else {
                        tokens.add(new Token(Token.Tipo.OPERADOR, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        estado = 0; i--; colActual--;
                    }
                    break;

                // ── ESTADO 9: CHAR LITERAL ('a', '\n', '\\', '\'') ───────
                // BUG FIX: '\'' y '\\' cerraban el literal prematuramente
                case 9:
                    lexema += c;
                    if (c == '\\') {
                        estado = 11;                    // → consumir char de escape
                    } else if (c == '\'') {
                        tokens.add(new Token(Token.Tipo.LITERAL_CHAR, lexema, lineaActual,
                                colActual - lexema.length() + 1, inicioToken));
                        estado = 0;
                    } else if (c == '\n') {
                        tokens.add(new Token(Token.Tipo.ERROR, lexema, lineaActual,
                                colActual - lexema.length(), inicioToken));
                        lineaActual++; colActual = 0; estado = 0;
                    }
                    break;

                // ── ESTADO 10: ESCAPE DENTRO DE STRING ("...\X...") ──────
                // BUG FIX: este estado no existía; '\n', '\t', '\"', '\\' eran ERROR
                case 10:
                    lexema += c;
                    estado = 4;                         // volver al string normal
                    break;

                // ── ESTADO 11: ESCAPE DENTRO DE CHAR ('\X') ──────────────
                // BUG FIX: este estado no existía; '\n', '\t', '\\', '\'' eran ERROR
                case 11:
                    lexema += c;
                    estado = 9;                         // volver al char literal
                    break;
            }

            i++;
            colActual++;
        }

        return tokens;
    }

    // Helpers

    /**
     * Caracteres que pueden iniciar o continuar un operador Java.
     * BUG FIX: '?' añadido (operador ternario, wildcard en generics).
     * Añadidos también '^' (XOR bits) y '~' (NOT bits).
     */
    private boolean esOperador(char c) {
        return "+-*/=<>!&|%^~?".indexOf(c) != -1;
    }

    private boolean esDelimitador(char c) {
        return "(){}[];:,.".indexOf(c) != -1;
    }
}