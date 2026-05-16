import javax.swing.tree.DefaultMutableTreeNode;
import java.util.ArrayList;
import java.util.List;

public abstract class ASTNode {
    // Convierte el nodo lógico en un nodo visual para JTree
    public abstract DefaultMutableTreeNode toTreeNode();
}

/* La funcion de cada nodo es representar una construcción del lenguaje Java y permitir convertirla
   a un nodo visual para el JTree. 
   Cada nodo tiene campos específicos según su tipo (clase, método, asignación, etc.) y 
   una implementación de toTreeNode() que construye la representación visual adecuada.
*/

//NODO: Bloque de código   { ... }
class BloqueNode extends ASTNode {
    List<ASTNode> instrucciones = new ArrayList<>();

    public void addInstruccion(ASTNode instruccion) {
        if (instruccion != null) {
            instrucciones.add(instruccion);
        }
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode raiz = new DefaultMutableTreeNode("Bloque de Código");
        for (ASTNode inst : instrucciones) {
            raiz.add(inst.toTreeNode());
        }
        return raiz;
    }
}

//Nodo de clase   public class MiClase { ... }
class ClaseNode extends ASTNode {
    String nombre;
    List<String> modificadores;
    List<ASTNode> miembros;

    public ClaseNode(String nombre, List<String> modificadores, List<ASTNode> miembros) {
        this.nombre = nombre;
        this.modificadores = modificadores;
        this.miembros = miembros;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        String mods = modificadores.isEmpty() ? "" : String.join(" ", modificadores) + " ";
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Clase: " + mods + nombre);
        for (ASTNode miembro : miembros) {
            nodo.add(miembro.toTreeNode());
        }
        return nodo;
    }
}

//Nodo de método   public void miMetodo() { ... }
class MetodoNode extends ASTNode {
    String nombre;
    String tipoRetorno;
    List<String> modificadores;
    List<String> parametros;
    ASTNode cuerpo;

    public MetodoNode(String nombre, String tipoRetorno, List<String> modificadores,
                      List<String> parametros, ASTNode cuerpo) {
        this.nombre = nombre;
        this.tipoRetorno = tipoRetorno;
        this.modificadores = modificadores;
        this.parametros = parametros;
        this.cuerpo = cuerpo;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        String mods = modificadores.isEmpty() ? "" : String.join(" ", modificadores) + " ";
        String params = parametros.isEmpty() ? "" : String.join(", ", parametros);
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode(
            "Método: " + mods + tipoRetorno + " " + nombre + "(" + params + ")");
        if (cuerpo != null) nodo.add(cuerpo.toTreeNode());
        return nodo;
    }
}

//Nodo de llamada a método   System.out.println(x)  |  foo(a)
class LlamadaMetodoNode extends ASTNode {
    ASTNode objeto;       // Puede ser null para llamadas directas como foo()
    String nombreMetodo;
    List<ASTNode> argumentos;

    public LlamadaMetodoNode(ASTNode objeto, String nombreMetodo, List<ASTNode> argumentos) {
        this.objeto = objeto;
        this.nombreMetodo = nombreMetodo;
        this.argumentos = argumentos;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Llamada: " + nombreMetodo + "(...)");
        if (objeto != null) {
            DefaultMutableTreeNode nodoObj = new DefaultMutableTreeNode("Objeto");
            nodoObj.add(objeto.toTreeNode());
            nodo.add(nodoObj);
        }
        if (!argumentos.isEmpty()) {
            DefaultMutableTreeNode nodoArgs = new DefaultMutableTreeNode("Argumentos");
            for (ASTNode arg : argumentos) {
                nodoArgs.add(arg.toTreeNode());
            }
            nodo.add(nodoArgs);
        }
        return nodo;
    }
}

//Nodo de acceso a miembro   System.out,  x.length
class AccesoMiembroNode extends ASTNode {
    ASTNode objeto;
    String miembro;

    public AccesoMiembroNode(ASTNode objeto, String miembro) {
        this.objeto = objeto;
        this.miembro = miembro;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Acceso: ." + miembro);
        if (objeto != null) nodo.add(objeto.toTreeNode());
        return nodo;
    }
}

//Nodo de declaración de variable   int x = 5;
class DeclaracionVarNode extends ASTNode {
    String tipoDato;
    String identificador;
    ASTNode expresion;

    public DeclaracionVarNode(String tipoDato, String identificador, ASTNode expresion) {
        this.tipoDato = tipoDato;
        this.identificador = identificador;
        this.expresion = expresion;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode(
            "Declaración: " + tipoDato + " " + identificador);
        if (expresion != null) {
            nodo.add(new DefaultMutableTreeNode("="));
            nodo.add(expresion.toTreeNode());
        }
        return nodo;
    }
}

//Nodo de asignación   x = 5;
class AsignacionNode extends ASTNode {
    String identificador;
    ASTNode expresion;

    public AsignacionNode(String identificador, ASTNode expresion) {
        this.identificador = identificador;
        this.expresion = expresion;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Asignación: " + identificador);
        nodo.add(new DefaultMutableTreeNode("="));
        nodo.add(expresion.toTreeNode());
        return nodo;
    }
}

//Nodo de sentencia if 
class IfNode extends ASTNode {
    ASTNode condicion;
    ASTNode cuerpo;
    ASTNode cuerpoElse; // null si no hay else

    public IfNode(ASTNode condicion, ASTNode cuerpo, ASTNode cuerpoElse) {
        this.condicion = condicion;
        this.cuerpo = cuerpo;
        this.cuerpoElse = cuerpoElse;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Estructura: if");

        DefaultMutableTreeNode nodoCondicion = new DefaultMutableTreeNode("Condición");
        if (condicion != null) nodoCondicion.add(condicion.toTreeNode());
        nodo.add(nodoCondicion);

        DefaultMutableTreeNode nodoCuerpo = new DefaultMutableTreeNode("Cuerpo (then)");
        if (cuerpo != null) nodoCuerpo.add(cuerpo.toTreeNode());
        nodo.add(nodoCuerpo);

        if (cuerpoElse != null) {
            DefaultMutableTreeNode nodoElse = new DefaultMutableTreeNode("Cuerpo (else)");
            nodoElse.add(cuerpoElse.toTreeNode());
            nodo.add(nodoElse);
        }

        return nodo;
    }
}

//Nodo de sentencia while
class WhileNode extends ASTNode {
    ASTNode condicion;
    ASTNode cuerpo;

    public WhileNode(ASTNode condicion, ASTNode cuerpo) {
        this.condicion = condicion;
        this.cuerpo = cuerpo;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Estructura: while");

        DefaultMutableTreeNode nodoCondicion = new DefaultMutableTreeNode("Condición");
        if (condicion != null) nodoCondicion.add(condicion.toTreeNode());
        nodo.add(nodoCondicion);

        DefaultMutableTreeNode nodoCuerpo = new DefaultMutableTreeNode("Cuerpo");
        if (cuerpo != null) nodoCuerpo.add(cuerpo.toTreeNode());
        nodo.add(nodoCuerpo);

        return nodo;
    }
}

//Nodo de sentencia return
class RetornoNode extends ASTNode {
    ASTNode expresion; // null si es solo "return;"

    public RetornoNode(ASTNode expresion) {
        this.expresion = expresion;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("return");
        if (expresion != null) nodo.add(expresion.toTreeNode());
        return nodo;
    }
}

//Nodo de operación binaria   x + y,  a * b
class OperacionBinariaNode extends ASTNode {
    ASTNode izquierda;
    String operador;
    ASTNode derecha;

    public OperacionBinariaNode(ASTNode izquierda, String operador, ASTNode derecha) {
        this.izquierda = izquierda;
        this.operador = operador;
        this.derecha = derecha;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        DefaultMutableTreeNode nodo = new DefaultMutableTreeNode("Operación: " + operador);
        if (izquierda != null) nodo.add(izquierda.toTreeNode());
        if (derecha != null) nodo.add(derecha.toTreeNode());
        return nodo;
    }
}

//Nodo de literal   5, 3.14, "hola"
class LiteralNode extends ASTNode {
    String valor;

    public LiteralNode(String valor) {
        this.valor = valor;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        return new DefaultMutableTreeNode("Literal: " + valor);
    }
}


//Nodo de identificador   x, System, Math
class IdentificadorNode extends ASTNode {
    String nombre;

    public IdentificadorNode(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public DefaultMutableTreeNode toTreeNode() {
        return new DefaultMutableTreeNode("ID: " + nombre);
    }
}