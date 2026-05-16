import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class Main extends JFrame {

    // ── Paleta dark theme ────────────────────────────────────────────────────
    private static final Color BG_DARK        = new Color(0x1A, 0x1A, 0x2E);
    private static final Color BG_PANEL       = new Color(0x16, 0x16, 0x28);
    private static final Color BG_EDITOR      = new Color(0x11, 0x11, 0x1E);
    private static final Color BG_TOOLBAR     = new Color(0x0D, 0x0D, 0x1C);
    private static final Color BG_TAB_ACTIVE  = new Color(0x26, 0x26, 0x44);
    private static final Color BG_TABLE_ROW   = new Color(0x1A, 0x1A, 0x2E);
    private static final Color BG_TABLE_ALT   = new Color(0x1E, 0x1E, 0x36);
    private static final Color BG_HEADER      = new Color(0x14, 0x14, 0x26);
    private static final Color BG_LINENOS     = new Color(0x0C, 0x0C, 0x1A);

    private static final Color ACCENT_BLUE    = new Color(0x7C, 0xAF, 0xFF);
    private static final Color ACCENT_PURPLE  = new Color(0xB0, 0x7A, 0xFF);
    private static final Color ACCENT_GREEN   = new Color(0x4E, 0xC9, 0x8C);
    private static final Color ACCENT_ORANGE  = new Color(0xFF, 0xA0, 0x45);
    private static final Color ACCENT_RED     = new Color(0xFF, 0x5C, 0x5C);
    private static final Color ACCENT_CYAN    = new Color(0x45, 0xD8, 0xE8);
    private static final Color ACCENT_YELLOW  = new Color(0xFF, 0xD7, 0x00);

    private static final Color TEXT_PRIMARY   = new Color(0xCC, 0xCC, 0xE0);
    private static final Color TEXT_SECONDARY = new Color(0x77, 0x77, 0x99);
    private static final Color BORDER_COLOR   = new Color(0x2C, 0x2C, 0x4C);

    // ── Syntax highlighting ───────────────────────────────────────────────────
    private static final Color COLOR_KEYWORD  = new Color(0x7C, 0xAF, 0xFF);
    private static final Color COLOR_STRING   = new Color(0xFF, 0xC8, 0x7C);
    private static final Color COLOR_COMMENT  = new Color(0x55, 0x77, 0x55);
    private static final Color COLOR_NUMBER   = new Color(0x45, 0xD8, 0xE8);
    private static final Color COLOR_OPERATOR = new Color(0xB0, 0x7A, 0xFF);
    private static final Color COLOR_DELIMITER= new Color(0xFF, 0xA0, 0x45);
    private static final Color COLOR_ERROR    = new Color(0xFF, 0x5C, 0x5C);
    private static final Color COLOR_DEFAULT  = new Color(0xCC, 0xCC, 0xE0);

    // ── Fuentes ───────────────────────────────────────────────────────────────
    private static final Font FONT_UI        = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_UI_BOLD   = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_TITLE     = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_SMALL     = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_MONO      = new Font("Consolas", Font.PLAIN, 15); // Aumentado ligeramente para mejor lectura
    private static final Font FONT_MONO_SM   = new Font("Consolas", Font.PLAIN, 12);

    // ── Componentes ───────────────────────────────────────────────────────────
    private JTextPane areaCodigo;
    private JTextArea areaInfo;
    private JTabbedPane pestañasResultados;
    private DefaultTableModel modeloTodos, modeloReservadas, modeloIds,
            modeloOperadores, modeloLiterales, modeloDelimitadores, modeloErrores,
            modeloErroresSemanticos;
    private Lexer lexer;
    private JTree arbolSintactico;
    private List<Token> tokensActuales;
    private JLabel lblTokenCount, lblErrorCount, lblStatus, lblLinCol;
    private LineNumberPanel panelLineas;
    private File archivoActual = null;

    // Timer anti-bounce para no analizar en cada pulsación de tecla
    private Timer analizadorTimer;

    public Main() {
        setTitle("ALJava  —  Analizador Léxico · Sintáctico · Semántico");
        setSize(1360, 860);
        setMinimumSize(new Dimension(960, 640));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setIconImage(crearIcono());

        aplicarTemaGlobal();

        lexer = new Lexer();
        tokensActuales = new ArrayList<>();

        // Timer de debounce (250ms) para evitar análisis excesivo al escribir rápido
        analizadorTimer = new Timer(250, e -> analizarCodigo());
        analizadorTimer.setRepeats(false);

        construirUI();
    }

    // ── Tema global ───────────────────────────────────────────────────────────
    private void aplicarTemaGlobal() {
        UIManager.put("Panel.background",             BG_DARK);
        UIManager.put("OptionPane.background",        BG_DARK);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("Button.background",            BG_TAB_ACTIVE);
        UIManager.put("Button.foreground",            TEXT_PRIMARY);
        UIManager.put("Button.focus",                 new Color(0, 0, 0, 0));
        UIManager.put("ScrollPane.background",        BG_DARK);
        UIManager.put("ScrollBar.background",         BG_PANEL);
        UIManager.put("TabbedPane.background",        BG_DARK);
        UIManager.put("TabbedPane.foreground",        TEXT_SECONDARY);
        UIManager.put("TabbedPane.selected",          BG_TAB_ACTIVE);
        UIManager.put("TabbedPane.selectedForeground",TEXT_PRIMARY);
        UIManager.put("TabbedPane.contentAreaColor",  BG_PANEL);
        UIManager.put("TabbedPane.borderHightlightColor", BORDER_COLOR);
        UIManager.put("TabbedPane.shadow",            BG_DARK);
        UIManager.put("TabbedPane.darkShadow",        BG_DARK);
        UIManager.put("TabbedPane.light",             BORDER_COLOR);
        UIManager.put("TabbedPane.highlight",         BG_TAB_ACTIVE);
        UIManager.put("Table.background",             BG_TABLE_ROW);
        UIManager.put("Table.foreground",             TEXT_PRIMARY);
        UIManager.put("Table.selectionBackground",    new Color(0x36, 0x36, 0x58));
        UIManager.put("Table.selectionForeground",    Color.WHITE);
        UIManager.put("Table.gridColor",              BORDER_COLOR);
        UIManager.put("TableHeader.background",       BG_HEADER);
        UIManager.put("TableHeader.foreground",       TEXT_PRIMARY);
        UIManager.put("Tree.background",              BG_PANEL);
        UIManager.put("Tree.foreground",              TEXT_PRIMARY);
        UIManager.put("Tree.selectionBackground",     new Color(0x36, 0x36, 0x58));
        UIManager.put("Tree.selectionForeground",     TEXT_PRIMARY);
        UIManager.put("Tree.hash",                    BORDER_COLOR);
        UIManager.put("SplitPane.background",         BG_DARK);
        UIManager.put("SplitPane.dividerSize",        5);
        UIManager.put("List.background",              BG_DARK);
        UIManager.put("List.foreground",              TEXT_PRIMARY);
        UIManager.put("FileChooser.background",       BG_DARK);
        UIManager.put("FileChooser.foreground",       TEXT_PRIMARY);
    }

    // ── Construcción UI ───────────────────────────────────────────────────────
    private void construirUI() {
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_DARK);

        add(crearToolbar(), BorderLayout.NORTH);

        JSplitPane splitPrincipal = new JSplitPane(JSplitPane.VERTICAL_SPLIT, crearPanelSuperior(), crearPanelInferior());
        splitPrincipal.setResizeWeight(0.58);
        splitPrincipal.setBackground(BG_DARK);
        splitPrincipal.setBorder(null);
        splitPrincipal.setDividerSize(6);
        add(splitPrincipal, BorderLayout.CENTER);

        add(crearStatusBar(), BorderLayout.SOUTH);
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────
    private JPanel crearToolbar() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BG_TOOLBAR);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(BORDER_COLOR);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        bar.setOpaque(false);

        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
        izq.setOpaque(false);

        JLabel logo = new JLabel(" ALJava");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 15));
        logo.setForeground(ACCENT_BLUE);
        logo.setBorder(new EmptyBorder(0, 8, 0, 16));
        izq.add(logo);
        izq.add(crearSep());

        JButton btnAbrir    = crearBoton("  Abrir", ACCENT_BLUE, new Color(0x18, 0x25, 0x3A));
        JButton btnGuardar  = crearBoton("  Guardar", ACCENT_CYAN, new Color(0x12, 0x28, 0x30));
        JButton btnExportar = crearBoton("  Exportar Tokens", ACCENT_GREEN, new Color(0x14, 0x28, 0x1E));
        JButton btnLimpiar  = crearBoton("  Limpiar", ACCENT_RED, new Color(0x28, 0x12, 0x12));
        JButton btnEjemplo  = crearBoton("  Ejemplo", ACCENT_YELLOW, new Color(0x28, 0x24, 0x10));

        btnAbrir.addActionListener(e -> abrirArchivo());
        btnGuardar.addActionListener(e -> guardarArchivo());
        btnExportar.addActionListener(e -> exportarTokens());
        btnLimpiar.addActionListener(e -> limpiarTodo());
        btnEjemplo.addActionListener(e -> cargarEjemplo());

        izq.add(btnAbrir);
        izq.add(btnGuardar);
        izq.add(crearSep());
        izq.add(btnExportar);
        izq.add(crearSep());
        izq.add(btnEjemplo);
        izq.add(btnLimpiar);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 7));
        der.setOpaque(false);
        JLabel version = new JLabel("v2.0 — Léxico · Sintáctico · Semántico");
        version.setFont(FONT_SMALL);
        version.setForeground(TEXT_SECONDARY);
        der.add(version);

        bar.add(izq, BorderLayout.WEST);
        bar.add(der, BorderLayout.EAST);
        return bar;
    }

    private JSeparator crearSep() {
        JSeparator s = new JSeparator(JSeparator.VERTICAL);
        s.setPreferredSize(new Dimension(1, 22));
        s.setForeground(BORDER_COLOR);
        return s;
    }

    private JButton crearBoton(String texto, Color fg, Color bg) {
        final Color[] bgRef = {bg};
        JButton btn = new JButton(texto) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgRef[0]);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(fg.darker());
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_UI_BOLD);
        btn.setForeground(fg);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { bgRef[0] = bg.brighter(); btn.repaint(); }
            public void mouseExited(MouseEvent e)  { bgRef[0] = bg;            btn.repaint(); }
        });
        return btn;
    }

    // ── Panel superior (editor + consola) ────────────────────────────────────
    private JSplitPane crearPanelSuperior() {
        areaCodigo = new JTextPane();
        areaCodigo.setFont(FONT_MONO);
        areaCodigo.setBackground(BG_EDITOR);
        areaCodigo.setForeground(COLOR_DEFAULT);
        areaCodigo.setCaretColor(ACCENT_BLUE);
        areaCodigo.setSelectionColor(new Color(0x38, 0x38, 0x60));
        areaCodigo.setBorder(new EmptyBorder(10, 10, 10, 14));

        panelLineas = new LineNumberPanel(areaCodigo);

        
        JScrollPane scrollEd = new JScrollPane(areaCodigo);
        scrollEd.setRowHeaderView(panelLineas); // Sincroniza el scroll vertical automáticamente
        scrollEd.setBackground(BG_EDITOR);
        scrollEd.getViewport().setBackground(BG_EDITOR);
        scrollEd.setBorder(null);
        estilizarScroll(scrollEd);

       

        JPanel editorWrapper = panelTitulado("  EDITOR DE CÓDIGO", scrollEd, ACCENT_BLUE);

        areaInfo = new JTextArea();
        areaInfo.setEditable(false);
        areaInfo.setBackground(BG_PANEL);
        areaInfo.setForeground(ACCENT_GREEN);
        areaInfo.setFont(FONT_MONO_SM);
        areaInfo.setBorder(new EmptyBorder(10, 14, 10, 14));
        areaInfo.setLineWrap(true);
        areaInfo.setWrapStyleWord(true);

        JScrollPane scrollInfo = new JScrollPane(areaInfo);
        scrollInfo.setBackground(BG_PANEL);
        scrollInfo.getViewport().setBackground(BG_PANEL);
        scrollInfo.setBorder(null);
        estilizarScroll(scrollInfo);

        JPanel infoWrapper = panelTitulado("  CONSOLA / RESULTADOS", scrollInfo, ACCENT_GREEN);

        areaCodigo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { dispararAnalisis(); }
            public void removeUpdate(DocumentEvent e) { dispararAnalisis(); }
            public void changedUpdate(DocumentEvent e) {}
        });

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorWrapper, infoWrapper);
        split.setResizeWeight(0.65);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        split.setDividerSize(5);
        return split;
    }

    // ── Panel inferior (tabs de resultados) ───────────────────────────────────
    private JPanel crearPanelInferior() {
        pestañasResultados = new JTabbedPane();
        pestañasResultados.setBackground(BG_DARK);
        pestañasResultados.setForeground(TEXT_SECONDARY);
        pestañasResultados.setFont(FONT_UI);

        arbolSintactico = new JTree(new DefaultMutableTreeNode("AST Vacío — escribe código para comenzar"));
        arbolSintactico.setBackground(BG_PANEL);
        arbolSintactico.setForeground(TEXT_PRIMARY);
        arbolSintactico.setFont(FONT_UI);
        arbolSintactico.setRowHeight(24);
        arbolSintactico.setBorder(new EmptyBorder(6, 6, 6, 6));
        arbolSintactico.setCellRenderer(crearASTRenderer());

        JScrollPane scrollArbol = new JScrollPane(arbolSintactico);
        scrollArbol.setBackground(BG_PANEL);
        scrollArbol.getViewport().setBackground(BG_PANEL);
        scrollArbol.setBorder(null);
        estilizarScroll(scrollArbol);
        pestañasResultados.addTab(" Árbol AST", scrollArbol);

        modeloTodos         = crearModelo();
        modeloReservadas    = crearModelo();
        modeloIds           = crearModelo();
        modeloOperadores    = crearModelo();
        modeloLiterales     = crearModelo();
        modeloDelimitadores = crearModelo();
        modeloErrores       = crearModelo();

        agregarPestana("Todos",             modeloTodos);
        agregarPestana("Reservadas",        modeloReservadas);
        agregarPestana("Identificadores",  modeloIds);
        agregarPestana("Operadores",        modeloOperadores);
        agregarPestana("Literales",         modeloLiterales);
        agregarPestana("[ ] Delimitadores",    modeloDelimitadores);
        agregarPestana("⚠  Errores Léxicos",  modeloErrores);

        modeloErroresSemanticos = crearModeloSem();
        agregarPestanaSem("⚠  Errores Semánticos", modeloErroresSemanticos);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG_DARK);
        wrapper.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_COLOR));
        wrapper.add(pestañasResultados);
        return wrapper;
    }

    // ── Status bar ────────────────────────────────────────────────────────────
    private JPanel crearStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BG_TOOLBAR);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(BORDER_COLOR);
                g.drawLine(0, 0, getWidth(), 0);
            }
        };
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(0, 26));

        lblStatus     = mkLbl("● Listo", ACCENT_GREEN);
        lblTokenCount = mkLbl("Tokens: 0", TEXT_SECONDARY);
        lblErrorCount = mkLbl("Errores: 0", TEXT_SECONDARY);
        lblLinCol     = mkLbl("Ln 1, Col 1", TEXT_SECONDARY);

        bar.add(lblStatus);
        bar.add(sepV());
        bar.add(lblTokenCount);
        bar.add(sepV());
        bar.add(lblErrorCount);
        bar.add(sepV());
        bar.add(lblLinCol);

        areaCodigo.addCaretListener(e -> {
            try {
                int pos = areaCodigo.getCaretPosition();
                Element root = areaCodigo.getDocument().getDefaultRootElement();
                int ln  = root.getElementIndex(pos) + 1;
                int col = pos - root.getElement(ln - 1).getStartOffset() + 1;
                lblLinCol.setText("Ln " + ln + ", Col " + col);
            } catch (Exception ignored) {}
        });
        return bar;
    }

    private JLabel mkLbl(String t, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(FONT_SMALL);
        l.setForeground(c);
        return l;
    }

    private JComponent sepV() {
        return new JComponent() {
            { setPreferredSize(new Dimension(1, 14)); }
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BORDER_COLOR);
                g.drawLine(0, 0, 0, getHeight());
            }
        };
    }

    // ── Tablas ────────────────────────────────────────────────────────────────
    private void agregarPestana(String titulo, DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setDefaultRenderer(Object.class, new RenderizadorColores());
        tabla.setRowHeight(26);
        tabla.setFont(FONT_MONO_SM);
        tabla.setBackground(BG_TABLE_ROW);
        tabla.setForeground(TEXT_PRIMARY);
        tabla.setGridColor(BORDER_COLOR);
        tabla.setSelectionBackground(new Color(0x36, 0x36, 0x58));
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setFillsViewportHeight(true);

        JTableHeader hdr = tabla.getTableHeader();
        hdr.setBackground(BG_HEADER);
        hdr.setForeground(ACCENT_BLUE);
        hdr.setFont(FONT_UI_BOLD);
        hdr.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_COLOR));
        hdr.setPreferredSize(new Dimension(0, 30));
        hdr.setReorderingAllowed(false);
        hdr.setResizingAllowed(true);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(220);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(60);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(60);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBackground(BG_TABLE_ROW);
        scroll.getViewport().setBackground(BG_TABLE_ROW);
        scroll.setBorder(null);
        estilizarScroll(scroll);

        pestañasResultados.addTab(titulo, scroll);
    }

    private DefaultTableModel crearModelo() {
        return new DefaultTableModel(new String[]{"Lexema", "Tipo", "Línea", "Col"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** Modelo de 2 columnas para errores semánticos: Código | Descripción */
    private DefaultTableModel crearModeloSem() {
        return new DefaultTableModel(new String[]{"Código", "Descripción"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** Pestaña de errores semánticos con renderer especial */
    private void agregarPestanaSem(String titulo, DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setDefaultRenderer(Object.class, new RenderizadorSem());
        tabla.setRowHeight(26);
        tabla.setFont(FONT_MONO_SM);
        tabla.setBackground(BG_TABLE_ROW);
        tabla.setForeground(TEXT_PRIMARY);
        tabla.setGridColor(BORDER_COLOR);
        tabla.setSelectionBackground(new Color(0x36, 0x36, 0x58));
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setFillsViewportHeight(true);

        JTableHeader hdr = tabla.getTableHeader();
        hdr.setBackground(BG_HEADER);
        hdr.setForeground(ACCENT_RED);
        hdr.setFont(FONT_UI_BOLD);
        hdr.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_COLOR));
        hdr.setPreferredSize(new Dimension(0, 30));
        hdr.setReorderingAllowed(false);
        hdr.setResizingAllowed(true);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(500);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBackground(BG_TABLE_ROW);
        scroll.getViewport().setBackground(BG_TABLE_ROW);
        scroll.setBorder(null);
        estilizarScroll(scroll);

        pestañasResultados.addTab(titulo, scroll);
    }

    // ── Acciones ──────────────────────────────────────────────────────────────
    private void abrirArchivo() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Abrir archivo de código");
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Archivos Java / Texto (*.java, *.txt)", "java", "txt"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String contenido = Files.readString(fc.getSelectedFile().toPath());
                contenido = contenido.replace("\r\n", "\n").replace("\r", "\n");
                areaCodigo.setText(contenido);
                areaCodigo.setCaretPosition(0);
                archivoActual = fc.getSelectedFile();
                setTitle("ALJava — " + archivoActual.getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Error al abrir el archivo:\n" + ex.getMessage(),
                        "Error de lectura", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void guardarArchivo() {
        if (archivoActual == null) {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Guardar archivo");
            fc.setSelectedFile(new File("codigo.java"));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            archivoActual = fc.getSelectedFile();
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(archivoActual))) {
            out.print(areaCodigo.getText());
            lblStatus.setText("● Guardado");
            lblStatus.setForeground(ACCENT_CYAN);
            setTitle("ALJava — " + archivoActual.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error al guardar:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportarTokens() {
        if (tokensActuales == null || tokensActuales.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No hay tokens para exportar.\nEscriba código primero.",
                    "Sin tokens", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Exportar tokens");
        fc.setSelectedFile(new File("tokens_output.txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter out = new PrintWriter(new FileWriter(fc.getSelectedFile()))) {
                out.println("=== TOKENS EXPORTADOS — ALJava ===");
                out.printf("%-25s %-20s %5s %5s%n", "LEXEMA", "TIPO", "LINEA", "COL");
                out.println("-".repeat(60));
                for (Token t : tokensActuales) {
                    if (t.getTipo() != Token.Tipo.COMENTARIO) {
                        out.printf("%-25s %-20s %5d %5d%n",
                                t.getLexema(), t.getTipo(), t.getLinea(), t.getColumna());
                    }
                }
                JOptionPane.showMessageDialog(this,
                        "Tokens exportados en:\n" + fc.getSelectedFile().getAbsolutePath(),
                        "Exportado", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Error al guardar:\n" + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void limpiarTodo() {
        areaCodigo.setText("");
        areaInfo.setText("");
        archivoActual = null;
        setTitle("ALJava  —  Analizador Léxico · Sintáctico · Semántico");
        lblStatus.setText("● Listo");
        lblStatus.setForeground(ACCENT_GREEN);
    }

    private void cargarEjemplo() {
        String ejemplo =
            "// Ejemplo de código ALJava\n" +
            "int x = 10;\n" +
            "int y = 20;\n" +
            "int suma = x + y;\n" +
            "\n" +
            "if (suma > 15) {\n" +
            "    int resultado = suma * 2;\n" +
            "}\n" +
            "\n" +
            "while (x > 0) {\n" +
            "    x = x - 1;\n" +
            "}\n" +
            "\n" +
            "String mensaje = \"Hola Mundo\";\n";
        areaCodigo.setText(ejemplo);
        areaCodigo.setCaretPosition(0);
    }

    // ── Análisis ──────────────────────────────────────────────────────────────
    private void dispararAnalisis() {
        analizadorTimer.restart();
    }

    private void analizarCodigo() {
        String codigo = areaCodigo.getText().replace("\r", "");
        
        if (codigo.length() > 0) limpiarEstilos(codigo.length());

        // 1. FASE LÉXICA
        tokensActuales = lexer.analizar(codigo);

        limpiarTablas();

        int cErr = 0;
        for (Token t : tokensActuales) {
            pintarToken(t);
            if (t.getTipo() == Token.Tipo.COMENTARIO) continue;

            Object[] fila = {t.getLexema(), t.getTipo(), t.getLinea(), t.getColumna()};
            modeloTodos.addRow(fila);

            switch (t.getTipo()) {
                case PALABRA_RESERVADA:  modeloReservadas.addRow(fila);    break;
                case IDENTIFICADOR:      modeloIds.addRow(fila);           break;
                case OPERADOR:           modeloOperadores.addRow(fila);    break;
                case LITERAL_NUM:
                case LITERAL_STRING:     modeloLiterales.addRow(fila);     break;
                case DELIMITADOR:        modeloDelimitadores.addRow(fila); break;
                case ERROR:              modeloErrores.addRow(fila); cErr++; break;
                default: break;
            }
        }

        long totalVisible = tokensActuales.stream()
                .filter(t -> t.getTipo() != Token.Tipo.COMENTARIO).count();
        lblTokenCount.setText("Tokens: " + totalVisible);
        lblErrorCount.setText("Errores léxicos: " + cErr);
        lblErrorCount.setForeground(cErr > 0 ? ACCENT_RED : TEXT_SECONDARY);

        StringBuilder sb = new StringBuilder();
        sb.append("╔════════════════════════════════════╗\n");
        sb.append("║   ANÁLISIS EN TIEMPO REAL ACTIVO   ║\n");
        sb.append("╚════════════════════════════════════╝\n\n");
        sb.append(String.format("  Tokens procesados : %d%n", totalVisible));
        sb.append(String.format("  Errores léxicos   : %d%n", cErr));

        if (cErr > 0) {
            sb.append("\n  ╔══ ERRORES LÉXICOS ══╗\n");
            for (Token t : tokensActuales) {
                if (t.getTipo() == Token.Tipo.ERROR) {
                    sb.append(String.format("  ║ [!] '%s' — Ln %d, Col %d%n",
                            t.getLexema(), t.getLinea(), t.getColumna()));
                }
            }
            sb.append("  ╚═════════════════════╝\n");
        }

        areaInfo.setText(sb.toString());

        if (cErr > 0) {
            areaInfo.setForeground(ACCENT_RED);
            lblStatus.setText("● " + cErr + " error(es) léxico(s)");
            lblStatus.setForeground(ACCENT_RED);
            arbolSintactico.setModel(new DefaultTreeModel(
                    new DefaultMutableTreeNode("⚠ Corrija errores léxicos primero")));
            // Ir a la pestaña de errores léxicos automáticamente
            for (int ti = 0; ti < pestañasResultados.getTabCount(); ti++) {
                if (pestañasResultados.getTitleAt(ti).contains("Léxicos")) {
                    pestañasResultados.setSelectedIndex(ti);
                    break;
                }
            }
            return;
        }

        // 2. FASE SINTÁCTICA Y 3. FASE SEMÁNTICA
        try {
            if (!tokensActuales.isEmpty()) {
                Parser parser = new Parser(tokensActuales);
                ASTNode raizAST = parser.parsear();
                arbolSintactico.setModel(new DefaultTreeModel(raizAST.toTreeNode()));
                expandirArbol();

                AnalizadorSemantico semantico = new AnalizadorSemantico();
                semantico.analizar(raizAST);
                List<String> erroresSem = semantico.getErrores();

                // Poblar tabla de errores semánticos
                modeloErroresSemanticos.setRowCount(0);
                for (String err : erroresSem) {
                    String[] partes = err.split(": ", 2);
                    String codErr = partes[0].trim();
                    String desc   = partes.length > 1 ? partes[1].trim() : err;
                    modeloErroresSemanticos.addRow(new Object[]{codErr, desc});
                }

                if (!erroresSem.isEmpty()) {
                    areaInfo.append("\n  ╔══ ERRORES SEMÁNTICOS ══╗\n");
                    for (String err : erroresSem) {
                        areaInfo.append("  ║ [!] " + err + "\n");
                    }
                    areaInfo.append("  ╚════════════════════════╝\n");
                    areaInfo.setForeground(ACCENT_RED);
                    lblStatus.setText("● " + erroresSem.size() + " error(es) semántico(s)");
                    lblStatus.setForeground(ACCENT_RED);
                    // Ir directo a la pestaña de errores semánticos
                    for (int ti = 0; ti < pestañasResultados.getTabCount(); ti++) {
                        if (pestañasResultados.getTitleAt(ti).contains("Semánticos")) {
                            pestañasResultados.setSelectedIndex(ti);
                            break;
                        }
                    }
                } else {
                    areaInfo.append("\n    Análisis semántico: sin errores.\n");

                    List<Simbolo> simbolos = semantico.getTablaSimbolos().getTodosLosSimbolos();
                    if (!simbolos.isEmpty()) {
                        areaInfo.append("\n  ╔══ TABLA DE SÍMBOLOS ══════════════════╗\n");
                        areaInfo.append(String.format("  ║  %-16s %-10s %s%n", "Variable", "Tipo", "Ámbito"));
                        areaInfo.append("  ║  " + "─".repeat(34) + "\n");
                        for (Simbolo s : simbolos) {
                            areaInfo.append(String.format("  ║  %-16s %-10s Nivel %d%n",
                                    s.getNombre(), s.getTipo(), s.getNivelAmbito()));
                        }
                        areaInfo.append("  ╚════════════════════════════════════════╝\n");
                    }

                    areaInfo.setForeground(ACCENT_GREEN);
                    lblStatus.setText("● Sin errores");
                    lblStatus.setForeground(ACCENT_GREEN);
                }
            } else {
                arbolSintactico.setModel(new DefaultTreeModel(
                        new DefaultMutableTreeNode("AST Vacío — escribe código para comenzar")));
                lblStatus.setText("● Listo");
                lblStatus.setForeground(ACCENT_GREEN);
            }
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            areaInfo.append("\n  ╔══ ERROR SINTÁCTICO ══╗\n");
            areaInfo.append("  ║ [!] " + msg + "\n");
            areaInfo.append("  ╚══════════════════════╝\n");
            areaInfo.setForeground(ACCENT_ORANGE);
            arbolSintactico.setModel(new DefaultTreeModel(
                    new DefaultMutableTreeNode("⚠ Error de Sintaxis: " + msg)));
            lblStatus.setText("● Error sintáctico");
            lblStatus.setForeground(ACCENT_ORANGE);
        }

        areaInfo.setCaretPosition(0);
    }

    private void limpiarTablas() {
        modeloTodos.setRowCount(0);         modeloReservadas.setRowCount(0);
        modeloIds.setRowCount(0);           modeloOperadores.setRowCount(0);
        modeloLiterales.setRowCount(0);     modeloDelimitadores.setRowCount(0);
        modeloErrores.setRowCount(0);       modeloErroresSemanticos.setRowCount(0);
    }

    private void expandirArbol() {
        for (int i = 0; i < arbolSintactico.getRowCount(); i++) {
            arbolSintactico.expandRow(i);
        }
    }

    private void limpiarEstilos(int length) {
        StyledDocument doc = areaCodigo.getStyledDocument();
        SimpleAttributeSet clean = new SimpleAttributeSet();
        StyleConstants.setForeground(clean, COLOR_DEFAULT);
        StyleConstants.setBold(clean, false);
        doc.setCharacterAttributes(0, length, clean, true);
    }

    private void pintarToken(Token t) {
        StyledDocument doc = areaCodigo.getStyledDocument();
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, obtenerColor(t.getTipo()));
        if (t.getTipo() == Token.Tipo.PALABRA_RESERVADA) StyleConstants.setBold(style, true);
        
        int inicio = t.getInicio();
        int fin    = inicio + t.getLexema().length();
        if (inicio >= 0 && fin <= doc.getLength()) {
            doc.setCharacterAttributes(inicio, t.getLexema().length(), style, false);
        }
    }

    // ── Panel de números de línea ────────────────────────────────────────────────
    class LineNumberPanel extends JPanel {
        private final JTextPane editor;
        private static final int WIDTH = 45;

        LineNumberPanel(JTextPane editor) {
            this.editor = editor;
            setBackground(BG_LINENOS);

            // Repintar cuando cambia el texto
            editor.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { repaint(); }
                public void removeUpdate(DocumentEvent e) { repaint(); }
                public void changedUpdate(DocumentEvent e) { repaint(); }
            });
            
            // Repintar cuando se mueve el cursor (para resaltar la línea actual)
            editor.addCaretListener(e -> repaint());
        }

        // [!] FIX: Necesario para que el ScrollPane sepa de qué tamaño pintar el RowHeader
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(WIDTH, editor.getHeight());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(BG_LINENOS);
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setColor(BORDER_COLOR);
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());

            Font f = new Font("Consolas", Font.PLAIN, 13);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();

            Element root = editor.getDocument().getDefaultRootElement();
            int caretLine = root.getElementIndex(editor.getCaretPosition());

            for (int i = 0; i < root.getElementCount(); i++) {
                try {
                    Rectangle r = editor.modelToView2D(root.getElement(i).getStartOffset()).getBounds();
                    int y = r.y + fm.getAscent() + editor.getInsets().top;
                    String num = String.valueOf(i + 1);
                    int x = getWidth() - fm.stringWidth(num) - 6;

                    // Resaltar fondo de la línea actual
                    if (i == caretLine) {
                        g2.setColor(new Color(0x26, 0x26, 0x46));
                        g2.fillRect(0, r.y + editor.getInsets().top, getWidth() - 1, fm.getHeight());
                        g2.setColor(ACCENT_BLUE);
                    } else {
                        g2.setColor(new Color(0x44, 0x44, 0x66));
                    }
                    g2.drawString(num, x, y);
                } catch (Exception ignored) {}
            }
        }
    }

    // ── Renderizador de celdas ────────────────────────────────────────────────
    static class RenderizadorColores extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val,
                boolean sel, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, val, sel, focus, row, col);
            if (sel) {
                c.setBackground(new Color(0x36, 0x36, 0x58));
                c.setForeground(Color.WHITE);
            } else {
                c.setBackground(row % 2 == 0 ? BG_TABLE_ROW : BG_TABLE_ALT);

                Object tipoObj = t.getValueAt(row, 1);
                String tipo = tipoObj != null ? tipoObj.toString() : "";

                if (col == 0) {
                    c.setForeground(obtenerColorDesdeString(tipo));
                    ((JLabel) c).setFont(tipo.equals("PALABRA_RESERVADA")
                            ? new Font("Consolas", Font.BOLD, 12)
                            : new Font("Consolas", Font.PLAIN, 12));
                } else if (col == 1) {
                    c.setForeground(TEXT_SECONDARY);
                    ((JLabel) c).setFont(new Font("Segoe UI", Font.PLAIN, 11));
                } else {
                    c.setForeground(new Color(0x66, 0x66, 0x88));
                    ((JLabel) c).setFont(new Font("Segoe UI", Font.PLAIN, 11));
                }

                if (tipo.equals("ERROR")) {
                    c.setBackground(new Color(0x2A, 0x10, 0x10));
                    ((JLabel) c).setForeground(ACCENT_RED);
                }
            }
            ((JLabel) c).setBorder(new EmptyBorder(0, 8, 0, 4));
            return c;
        }
    }

    // ── Renderizador de errores semánticos ───────────────────────────────────
    static class RenderizadorSem extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val,
                boolean sel, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, val, sel, focus, row, col);
            if (sel) {
                c.setBackground(new Color(0x3A, 0x18, 0x18));
                c.setForeground(Color.WHITE);
            } else {
                c.setBackground(row % 2 == 0 ? new Color(0x22, 0x10, 0x10) : new Color(0x28, 0x12, 0x12));
                if (col == 0) {
                    // Código (SEM-001, etc.) en naranja bold
                    c.setForeground(ACCENT_ORANGE);
                    ((JLabel) c).setFont(new Font("Consolas", Font.BOLD, 12));
                    ((JLabel) c).setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    // Descripción en rojo claro
                    c.setForeground(new Color(0xFF, 0x99, 0x99));
                    ((JLabel) c).setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    ((JLabel) c).setHorizontalAlignment(SwingConstants.LEFT);
                }
            }
            ((JLabel) c).setBorder(new EmptyBorder(0, 8, 0, 4));
            return c;
        }
    }

    // ── Renderer del árbol AST ────────────────────────────────────────────────
    private TreeCellRenderer crearASTRenderer() {
        return new DefaultTreeCellRenderer() {
            {
                setBackgroundNonSelectionColor(BG_PANEL);
                setBackgroundSelectionColor(new Color(0x36, 0x36, 0x58));
                setTextNonSelectionColor(TEXT_PRIMARY);
                setTextSelectionColor(Color.WHITE);
                setBorderSelectionColor(ACCENT_BLUE);
                setFont(FONT_UI);
            }

            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object val,
                    boolean sel, boolean exp, boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(tree, val, sel, exp, leaf, row, focus);
                setBackground(sel ? new Color(0x36, 0x36, 0x58) : BG_PANEL);
                setOpaque(true);
                String s = val.toString();
                
                if      (s.startsWith("Bloque"))       setForeground(ACCENT_BLUE);
                else if (s.startsWith("Declaraci"))    setForeground(ACCENT_GREEN);
                else if (s.startsWith("Asignaci"))     setForeground(ACCENT_CYAN);
                else if (s.startsWith("Estructura"))   setForeground(ACCENT_ORANGE);
                else if (s.startsWith("Operaci"))      setForeground(ACCENT_PURPLE);
                else if (s.startsWith("Literal"))      setForeground(COLOR_STRING);
                else if (s.startsWith("ID:"))          setForeground(TEXT_PRIMARY);
                else if (s.startsWith("Condici"))      setForeground(ACCENT_YELLOW);
                else if (s.startsWith("Cuerpo"))       setForeground(new Color(0xAA, 0xAA, 0xCC));
                else if (s.startsWith("⚠"))            setForeground(ACCENT_RED);
                else                                   setForeground(TEXT_SECONDARY);
                return this;
            }
        };
    }

    // ── Scroll bar oscura ─────────────────────────────────────────────────────
    private void estilizarScroll(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
    }

    static class DarkScrollBarUI extends BasicScrollBarUI {
        private final Color thumb = new Color(0x3C, 0x3C, 0x62);
        private final Color thumbHover = new Color(0x56, 0x56, 0x86);
        private final Color track = new Color(0x16, 0x16, 0x28);

        @Override protected void configureScrollBarColors() {
            thumbColor          = thumb;
            trackColor          = track;
            thumbDarkShadowColor= track;
            thumbHighlightColor = track;
            thumbLightShadowColor = track;
        }
        @Override protected JButton createDecreaseButton(int o) { return emptyBtn(); }
        @Override protected JButton createIncreaseButton(int o) { return emptyBtn(); }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? thumbHover : thumb);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(track);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        private JButton emptyBtn() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
    }

    // ── Panel con título estilizado ───────────────────────────────────────────
    private JPanel panelTitulado(String titulo, JComponent contenido, Color accentColor) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BG_DARK);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setOpaque(true);

        JPanel header = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(accentColor.getRed(), accentColor.getGreen(),
                                accentColor.getBlue(), 30),
                        getWidth(), 0, BG_DARK);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(BORDER_COLOR);
                g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(0, 30));

        JLabel lbl = new JLabel("  " + titulo);
        lbl.setFont(FONT_TITLE);
        lbl.setForeground(accentColor);
        header.add(lbl, BorderLayout.WEST);

        p.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        p.add(header, BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    // ── Colores por tipo de token ─────────────────────────────────────────────
    private static Color obtenerColor(Token.Tipo tipo) {
        switch (tipo) {
            case PALABRA_RESERVADA: return COLOR_KEYWORD;
            case LITERAL_STRING:    return COLOR_STRING;
            case LITERAL_NUM:       return COLOR_NUMBER;
            case COMENTARIO:        return COLOR_COMMENT;
            case OPERADOR:          return COLOR_OPERATOR;
            case DELIMITADOR:       return COLOR_DELIMITER;
            case ERROR:             return COLOR_ERROR;
            default:                return COLOR_DEFAULT;
        }
    }

    private static Color obtenerColorDesdeString(String tipo) {
        if (tipo == null || tipo.isEmpty()) return TEXT_PRIMARY;
        try { return obtenerColor(Token.Tipo.valueOf(tipo)); }
        catch (Exception e) { return TEXT_PRIMARY; }
    }

    private Image crearIcono() {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, ACCENT_BLUE, 32, 32, ACCENT_PURPLE));
        g2.fillOval(2, 2, 28, 28);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.drawString("AL", 5, 21);
        g2.dispose();
        return img;
    }

    // ── Entry point ───────────────────────────────────────────────────────────
    //sirve para lanzar la aplicación
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}