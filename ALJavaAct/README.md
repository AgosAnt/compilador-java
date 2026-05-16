# ALJava — Analizador Léxico · Sintáctico · Semántico

Aplicación de escritorio en Java que analiza código fuente Java **en tiempo real**, mostrando tokens, árbol sintáctico (AST) y errores semánticos a través de una interfaz gráfica con tema oscuro.

---

## Características

- **Análisis léxico** en tiempo real con resaltado de sintaxis (syntax highlighting) directamente en el editor.
- **Análisis sintáctico** descendente recursivo que genera un Árbol de Sintaxis Abstracta (AST) visualizable.
- **Análisis semántico** con detección de variables no declaradas, incompatibilidades de tipos y redeclaraciones.
- **Tabla de símbolos** con soporte de ámbitos anidados (scopes).
- Pestañas de resultados clasificadas: todos los tokens, palabras reservadas, identificadores, operadores, literales, delimitadores y errores.
- Exportación de tokens a archivo `.txt`.
- Apertura y guardado de archivos `.java` / `.txt`.
- Barra de estado con conteo de tokens, errores y posición del cursor (línea/columna).

---

## Requisitos

| Requisito | Versión mínima |
|-----------|---------------|
| Java JDK  | 11            |
| Swing     | Incluido en JDK |

No se requieren dependencias externas ni herramientas de build adicionales.

---

## Compilación y ejecución

```bash
# Compilar todos los archivos
javac *.java

# Ejecutar la aplicación
java Main
```

---

## Estructura del proyecto

```
.
├── Main.java                 # Interfaz gráfica (Swing) y punto de entrada
├── Lexer.java                # Analizador léxico (autómata de estados)
├── Token.java                # Definición de tokens y sus tipos
├── Parser.java               # Analizador sintáctico descendente recursivo
├── ASTNode.java              # Nodos del Árbol de Sintaxis Abstracta (AST)
├── AnalizadorSemantico.java  # Análisis semántico y verificación de tipos
├── TablaSimbolos.java        # Tabla de símbolos con soporte de ámbitos
└── Simbolo.java              # Representación de una entrada en la tabla de símbolos
```

---

## Descripción de componentes

### `Token.java`
Define la unidad léxica básica del análisis. Cada token contiene su tipo (`PALABRA_RESERVADA`, `IDENTIFICADOR`, `LITERAL_NUM`, `LITERAL_STRING`, `LITERAL_CHAR`, `OPERADOR`, `DELIMITADOR`, `COMENTARIO`, `ERROR`), el lexema (texto exacto), y la posición (línea y columna).

### `Lexer.java`
Implementa el análisis léxico mediante un autómata finito de 12 estados. Reconoce identificadores, palabras reservadas, literales numéricos (enteros, decimales, con sufijo `L`/`f`/`d`), literales de cadena y de carácter (incluyendo secuencias de escape como `\n`, `\\`, `\'`, `\"`), comentarios de línea (`//`) y de bloque (`/* */`), y operadores compuestos (`++`, `==`, `!=`, `->`, etc.).

Palabras reservadas reconocidas incluyen tipos primitivos, modificadores de acceso, estructuras de control, manejo de excepciones, y nombres frecuentes del runtime de Java (`System`, `String`, `println`, etc.).

### `Parser.java`
Implementa un parser **descendente recursivo** que consume la lista de tokens del Lexer (filtrando comentarios y errores) y construye el AST. Soporta:
- Clases con modificadores de acceso y miembros.
- Métodos con parámetros, tipos de retorno y cuerpo.
- Declaraciones y asignaciones de variables (tipos primitivos y tipos personalizados/genéricos).
- Estructuras de control: `if-else`, `while`, `for`, `switch`, `try-catch-finally`.
- Expresiones con operadores aritméticos y de comparación.
- Llamadas a métodos y acceso a miembros (`System.out.println(...)`).

### `ASTNode.java`
Define la jerarquía de nodos del AST. Cada subclase representa una construcción del lenguaje e implementa `toTreeNode()` para renderizarse en el `JTree` de la interfaz. Nodos disponibles:

| Nodo | Representa |
|------|-----------|
| `ClaseNode` | Declaración de clase |
| `MetodoNode` | Declaración de método |
| `BloqueNode` | Bloque de instrucciones `{ ... }` |
| `DeclaracionVarNode` | Declaración de variable (`int x = 5;`) |
| `AsignacionNode` | Asignación (`x = 5;`) |
| `IfNode` | Sentencia `if-else` |
| `WhileNode` | Sentencia `while` |
| `RetornoNode` | Sentencia `return` |
| `OperacionBinariaNode` | Operación binaria (`x + y`, `a < b`) |
| `LlamadaMetodoNode` | Llamada a método |
| `AccesoMiembroNode` | Acceso a campo o miembro (`.`) |
| `LiteralNode` | Literal numérico o de cadena |
| `IdentificadorNode` | Nombre de variable o clase |

### `AnalizadorSemantico.java`
Recorre el AST recursivamente para validar semántica. Detecta:

| Código | Error |
|--------|-------|
| `SEM-001` | Variable redeclarada en el mismo ámbito |
| `SEM-002` | Incompatibilidad de tipos en declaración o asignación |
| `SEM-003` | Operador no definido para los tipos operandos |
| `SEM-004` | Variable usada sin haber sido declarada |

Maneja correctamente la jerarquía de ámbitos (bloques anidados, métodos, clases) y permite la promoción de `int` a `double`. Nombres del sistema (`System`, `Math`, `String`, etc.) no generan errores de declaración.

### `TablaSimbolos.java`
Gestiona los símbolos mediante una **pila de diccionarios**, donde cada elemento de la pila representa un ámbito. Provee:
- `entrarAmbito()` / `salirAmbito()` para gestión de bloques.
- `insertar(nombre, tipo)` — retorna `false` si el símbolo ya existe en el ámbito actual.
- `buscar(nombre)` — búsqueda de adentro hacia afuera (del ámbito más local al global).

### `Simbolo.java`
Representa una entrada en la tabla de símbolos con nombre, tipo y nivel de ámbito.

### `Main.java`
Interfaz gráfica Swing con tema oscuro. Orquesta los tres analizadores en secuencia al detectar cambios en el editor (con debounce de 250 ms). Incluye:
- Editor de código con números de línea y resaltado de sintaxis.
- Panel de consola con resumen del análisis y tabla de símbolos.
- Pestañas de resultados (tokens clasificados, AST, errores léxicos y semánticos).
- Barra de herramientas con acciones: Abrir, Guardar, Exportar Tokens, Ejemplo y Limpiar.

---

## Flujo de análisis

```
Código fuente
      │
      ▼
   Lexer  ──────────────────► Lista de Tokens
      │                              │
      │               (filtra COMENTARIO y ERROR)
      │                              │
      ▼                              ▼
  Parser  ──────────────────► AST (árbol sintáctico)
                                     │
                                     ▼
                        AnalizadorSemantico
                                     │
                                     ▼
                          Lista de errores + Tabla de Símbolos
```

Si el Lexer detecta errores, el análisis se detiene y no se invoca el Parser ni el analizador semántico. Si el Parser lanza una excepción de sintaxis, el análisis semántico tampoco se ejecuta.

---

## Errores semánticos — ejemplos

```java
// SEM-001: redeclaración
int x = 5;
int x = 10;  // ⚠ SEM-001

// SEM-002: incompatibilidad de tipos
String nombre = 42;  // ⚠ SEM-002 (se esperaba String, se obtuvo int)

// SEM-004: variable no declarada
y = 3;  // ⚠ SEM-004 (y no fue declarada)
```
