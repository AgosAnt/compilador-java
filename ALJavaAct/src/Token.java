
public class Token {

    public enum Tipo {
        PALABRA_RESERVADA,
        IDENTIFICADOR,
        LITERAL_NUM,        // 5, 3.14, 1000L, 3.14f
        LITERAL_STRING,     // "hola mundo"
        LITERAL_CHAR,       // 'a', '\n', '\\'   ← BUG FIX: antes se usaba LITERAL_NUM
        OPERADOR,
        DELIMITADOR,
        COMENTARIO,
        ERROR
    }

    private final Tipo   tipo;
    private final String lexema;
    private final int    linea;
    private final int    columna;
    private final int    inicio;

    public Token(Tipo tipo, String lexema, int linea, int columna, int inicio) {
        this.tipo   = tipo;
        this.lexema = lexema;
        this.linea  = linea;
        this.columna = columna;
        this.inicio = inicio;
    }

    public String getLexema()  { return lexema;  }
    public Tipo   getTipo()    { return tipo;     }
    public int    getLinea()   { return linea;    }
    public int    getColumna() { return columna;  }
    public int    getInicio()  { return inicio;   }

    @Override
    public String toString() {
        return String.format("%-18s %-20s Ln %-4d Col %d",
                tipo, "'" + lexema + "'", linea, columna);
    }
}

/*
La clase token representa la unidad léxica más básica del análisis de código fuente.
Cada token tiene un tipo (por ejemplo, palabra reservada, identificador, literal), un lexema
(el texto exacto que se encontró), y una posición (línea y columna) para facilitar la detección de 
errores y la construcción del árbol sintáctico. Esta clase es fundamental para el proceso de análisis 
léxico, ya que permite al analizador sintáctico trabajar con una representación estructurada del código fuente.      
*/
