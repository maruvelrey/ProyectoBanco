package Proyecto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Clase SistemaBancoUnificado
 */
public class SistemaBancoUnificado extends JFrame {

    // Puerto estático centralizado para la comunicación por red
    private static final int PUERTO = 6000;

    // --- Componentes Módulo 1: Kiosco ---
    private final ConexionServidor conexionC1 = new ConexionServidor(); // Enlace de red exclusivo para el Kiosco
    private JTextField txtC1Dpi;
    private JComboBox<String> cmbC1Tipo, cmbC1Servicio;
    private JLabel lblC1EstadoExito;
    private DefaultListModel<String> modeloC1Tickets; // Almacenamiento en memoria visual de turnos generados localmente

    // --- Componentes Módulo 2: Escritorio del Operador ---
    private final ConexionServidor conexionC2 = new ConexionServidor(); // Enlace de red exclusivo para la Ventanilla
    private Usuario usuarioActualC2 = null;    // Modelo de datos del cliente actualmente en atención
    private boolean enAtencionC2 = false;      // Bandera de control para el estado del cronómetro
    private Thread hiloCronometroC2;           // Hilo dedicado a la actualización en tiempo real del segundero

    private JLabel lblC2Ticket, lblC2Dpi, lblC2Ingreso, lblC2Atencion, lblC2Cronometro;
    private JTextField txtC2Nombre, txtC2Apellido, txtC2Motivo;
    private JComboBox<String> cmbC2ColaLlamar;

    // --- Panel Común de Logs ---
    private JTextArea areaConsolaLogs; // Consola gráfica interna que intercepta las salidas estándar del sistema

    /**
     * Constructor principal de la ventana unificada.
     * Configura el Grid Layout general, las dimensiones del Frame y dispara los procesos de red.
     */
    public SistemaBancoUnificado() {
        setTitle("Sistema de Gestión de Colas - Vista Unificada Integrada");
        setSize(1180, 740); 
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Contenedor principal con fondo gris claro estilizado y márgenes de amortiguación
        JPanel panelPrincipal = new JPanel(new BorderLayout(12, 12));
        panelPrincipal.setBorder(new EmptyBorder(12, 12, 12, 12));
        panelPrincipal.setBackground(new Color(240, 242, 245)); 

        // Distribución en dos columnas iguales 
        JPanel panelCuerpoHorizontal = new JPanel(new GridLayout(1, 2, 12, 0));
        panelCuerpoHorizontal.add(crearPanelKiosco());
        panelCuerpoHorizontal.add(crearPanelAtencion());
        panelPrincipal.add(panelCuerpoHorizontal, BorderLayout.CENTER);

        // Sección inferior dedicada a la consola integrada de logs del sistema
        panelPrincipal.add(crearPanelChatSoporte(), BorderLayout.SOUTH);
        add(panelPrincipal);
        
        // Inicialización de servicios de bajo nivel y redirección de streams
        redireccionarSalidaConsola();
        conectarClientesInternos();
    }

    /**
     * Construye y estiliza el contenedor del Kiosco Emisor de Turnos (Módulo de Autoservicio).
     */
    private JPanel crearPanelKiosco() {
        Color AZUL = new Color(26, 43, 74);
        Color DORADO = new Color(212, 160, 23);

        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(AZUL, 2), "Módulo 1: Kiosco Emisor de Turnos",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 12), AZUL));

        // Encabezado corporativo del Kiosco
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(AZUL);
        JLabel t1 = new JLabel("KIOSKO DE AUTOSERVICIO", SwingConstants.CENTER);
        t1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        t1.setForeground(Color.WHITE);
        JLabel t2 = new JLabel("Terminal de Autoservicio Digital", SwingConstants.CENTER);
        t2.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        t2.setForeground(new Color(200, 210, 240));
        header.add(t1);
        header.add(t2);
        p.add(header, BorderLayout.NORTH);

        // Formulario de recolección de datos
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 12));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(10, 15, 5, 15));
        form.add(new JLabel("Número de DPI:"));
        txtC1Dpi = new JTextField();
        form.add(txtC1Dpi);
        form.add(new JLabel("Tipo de atención:"));
        cmbC1Tipo = new JComboBox<>(new String[]{"NORMAL", "PRIORITARIA"});
        form.add(cmbC1Tipo);
        form.add(new JLabel("Servicio solicitado:"));
        cmbC1Servicio = new JComboBox<>(new String[]{"Caja - Retiros y Depósitos", "Servicio al cliente", "Tarjetas y créditos", "Inversiones y ahorro"});
        form.add(cmbC1Servicio);

        // Lista visual enlazada al modelo dinámico de tickets emitidos
        modeloC1Tickets = new DefaultListModel<>();
        JList<String> lista = new JList<>(modeloC1Tickets);
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createTitledBorder("Turnos expedidos en esta terminal"));

        lblC1EstadoExito = new JLabel(" ", SwingConstants.CENTER);
        lblC1EstadoExito.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblC1EstadoExito.setForeground(new Color(21, 128, 61));

        JPanel centro = new JPanel(new BorderLayout(5, 5));
        centro.setBackground(Color.WHITE);
        centro.add(form, BorderLayout.NORTH);
        centro.add(scroll, BorderLayout.CENTER);
        centro.add(lblC1EstadoExito, BorderLayout.SOUTH);
        p.add(centro, BorderLayout.CENTER);

        // Botón de acción para el disparo del evento de emisión
        JButton btn = new JButton("Generar ticket y enviar al servidor");
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(DORADO);
        btn.setForeground(Color.BLACK); 
        btn.setPreferredSize(new Dimension(0, 38));
        btn.addActionListener(e -> registrarTicketKiosco());
        p.add(btn, BorderLayout.SOUTH);

        return p;
    }

    /**
     * Construye y parametriza el contenedor de la Ventanilla del Operador.
     * @return JPanel estructurado con la ficha técnica de visualización y campos de cierre.
     */
    private JPanel crearPanelAtencion() {
        Color VERDE_OSCURO = new Color(20, 83, 45);
        Color VERDE_BTN = new Color(21, 128, 61);

        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(VERDE_OSCURO, 2), "Módulo 2: Escritorio del Operador",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Segoe UI", Font.BOLD, 12), VERDE_OSCURO));

        // Encabezado de la Ventanilla con selector de cola objetivo
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(VERDE_OSCURO);
        JLabel l1 = new JLabel("Ventanilla 1 - Gestión de Clientes", SwingConstants.CENTER);
        l1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l1.setForeground(Color.WHITE);
        cmbC2ColaLlamar = new JComboBox<>(new String[]{"Siguiente - NORMAL", "Siguiente - PRIORITARIA"});
        header.add(l1);
        header.add(cmbC2ColaLlamar);
        p.add(header, BorderLayout.NORTH);

        // Panel Informativo de la sesión activa en pantalla
        JPanel info = new JPanel(new GridLayout(5, 2, 4, 6));
        info.setBackground(new Color(240, 245, 240));
        info.setBorder(BorderFactory.createTitledBorder("Ficha de atención en progreso"));
        info.add(new JLabel("   Ticket en pantalla:"));
        lblC2Ticket = new JLabel("Ninguno", SwingConstants.LEFT);
        lblC2Ticket.setFont(new Font("Segoe UI", Font.BOLD, 13));
        info.add(lblC2Ticket);
        info.add(new JLabel("   DPI Identificado:"));
        lblC2Dpi = new JLabel("—");
        info.add(lblC2Dpi);
        info.add(new JLabel("   Hora de Ingreso:"));
        lblC2Ingreso = new JLabel("—");
        info.add(lblC2Ingreso);
        info.add(new JLabel("   Hora de Llamado:"));
        lblC2Atencion = new JLabel("—");
        info.add(lblC2Atencion);
        info.add(new JLabel("   Duración de sesión:"));
        lblC2Cronometro = new JLabel("00:00", SwingConstants.LEFT);
        lblC2Cronometro.setFont(new Font("Consolas", Font.BOLD, 13));
        info.add(lblC2Cronometro);

        // Campos editables para que el agente complete la transacción comercial
        JPanel campos = new JPanel(new GridLayout(3, 2, 4, 6));
        campos.setBackground(Color.WHITE);
        campos.setBorder(new EmptyBorder(8, 10, 5, 10));
        campos.add(new JLabel("Nombre del cliente:"));
        txtC2Nombre = new JTextField();
        campos.add(txtC2Nombre);
        campos.add(new JLabel("Apellido del cliente:"));
        txtC2Apellido = new JTextField();
        campos.add(txtC2Apellido);
        campos.add(new JLabel("Detalle / Motivo:"));
        txtC2Motivo = new JTextField();
        campos.add(txtC2Motivo);

        JPanel centro = new JPanel(new BorderLayout(5, 5));
        centro.setBackground(Color.WHITE);
        centro.add(info, BorderLayout.NORTH);
        centro.add(campos, BorderLayout.CENTER);
        p.add(centro, BorderLayout.CENTER);

        // Bloque inferior de botones para control de flujo
        JPanel btns = new JPanel(new GridLayout(1, 2, 8, 0));
        
        JButton bLlamar = new JButton("Llamar Turno");
        bLlamar.setBackground(new Color(29, 78, 216));
        bLlamar.setForeground(Color.BLACK); 
        bLlamar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bLlamar.addActionListener(e -> llamarSiguienteVentanilla());
        
        JButton bFin = new JButton("Finalizar atención y notificar");
        bFin.setBackground(VERDE_BTN);
        bFin.setForeground(Color.BLACK); 
        bFin.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bFin.addActionListener(e -> finalizarAtencionVentanilla());
        
        btns.add(bLlamar); 
        btns.add(bFin);
        btns.setPreferredSize(new Dimension(0, 38));
        p.add(btns, BorderLayout.SOUTH);

        return p;
    }

    /**
     * Construye el panel inferior que actúa como terminal de diagnóstico y consola asíncrona.
     */
    private JPanel crearPanelChatSoporte() {
        Color ROJO_CLARO = new Color(229, 36, 42); 
        
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setPreferredSize(new Dimension(1180, 160));
        p.setBorder(BorderFactory.createLineBorder(new Color(218, 222, 229), 1));

        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(ROJO_CLARO);
        chatHeader.setBorder(new EmptyBorder(6, 12, 6, 12));
        
        JLabel lblTituloChat = new JLabel("Asistente  — Canal Automatizado de Mensajería", SwingConstants.LEFT);
        lblTituloChat.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTituloChat.setForeground(Color.WHITE);
        
        JLabel lblEstadoChat = new JLabel("Red de Sockets TCP/IP Activa", SwingConstants.RIGHT);
        lblEstadoChat.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblEstadoChat.setForeground(new Color(240, 253, 244)); 
        
        chatHeader.add(lblTituloChat, BorderLayout.WEST);
        chatHeader.add(lblEstadoChat, BorderLayout.EAST);
        p.add(chatHeader, BorderLayout.NORTH);

        areaConsolaLogs = new JTextArea();
        areaConsolaLogs.setEditable(false);
        areaConsolaLogs.setBackground(new Color(248, 250, 252)); 
        areaConsolaLogs.setForeground(new Color(51, 65, 85)); 
        areaConsolaLogs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        areaConsolaLogs.setMargin(new Insets(8, 12, 8, 12));
        areaConsolaLogs.setText(" ENLACE ESTABLECIDO.\n");

        JScrollPane scroll = new JScrollPane(areaConsolaLogs);
        scroll.setBorder(null);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    /**
     * Redirecciona las salidas estándar de Java (System.out y System.err) hacia el componente JTextArea.
     * Implementa un OutputStream anónimo sobreescribiendo el método write() encapsulado bajo SwingUtilities
     * para asegurar la estabilidad asíncrona de la interfaz gráfica.
     */
    private void redireccionarSalidaConsola() {
        PrintStream printStream = new PrintStream(new java.io.OutputStream() {
            @Override
            public void write(int b) {
                // SwingUtilities.invokeLater garantiza la sincronización segura sobre la UI desde otros hilos
                SwingUtilities.invokeLater(() -> {
                    areaConsolaLogs.append(String.valueOf((char) b));
                    areaConsolaLogs.setCaretPosition(areaConsolaLogs.getDocument().getLength()); // Auto-scroll
                });
            }
        });
        System.setOut(printStream);
        System.setErr(printStream);
    }

    /**
     * Levanta un hilo de trabajo en background encargado de instanciar los sockets de red independientes
     * para interactuar con la central de datos en la arquitectura Cliente-Servidor.
     */
    private void conectarClientesInternos() {
        new Thread(() -> {
            try { Thread.sleep(400); } catch (Exception e) {} // Retraso de seguridad para estabilizar la ventana
            conexionC1.conectar("localhost", PUERTO); // Enlace exclusivo Kiosco
            conexionC2.conectar("localhost", PUERTO); // Enlace exclusivo Ventanilla
        }).start();
    }

    /**
     * Extrae, valida y empaqueta los datos ingresados en el módulo de Kiosco.
     * Envía un objeto Mensaje serializado vía Sockets TCP/IP para registrar al nuevo usuario en la cola.
     */
    private void registrarTicketKiosco() {
        String dpi = txtC1Dpi.getText().trim();
        if (dpi.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Complete el campo DPI.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String tipo = (String) cmbC1Tipo.getSelectedItem();
        String serv = (String) cmbC1Servicio.getSelectedItem();

        // Construcción del objeto Entidad e inyección en el objeto de comunicación de red
        Usuario target = new Usuario(dpi, tipo, serv, "");
        Mensaje req = new Mensaje(Mensaje.Tipo.REGISTRAR_USUARIO, "Emitir");
        req.setUsuario(target);

        // Envío síncrono por socket esperando la respuesta procesada por el servidor
        Mensaje res = conexionC1.enviarMensaje(req);
        if (res.getTipo() == Mensaje.Tipo.RESPUESTA_OK && res.getUsuario() != null) {
            Usuario procesado = res.getUsuario();
            // Inserción reactiva en el modelo de la JList
            modeloC1Tickets.addElement("Ticket: " + procesado.getNumeroTicket() + " | DPI: " + procesado.getDpi());
            txtC1Dpi.setText("");
            lblC1EstadoExito.setText(" Ticket generado: " + procesado.getNumeroTicket());
        } else {
            JOptionPane.showMessageDialog(this, res.getDetalle(), "Estado", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Solicita la extracción de una estructura en memoria (FIFO o Heap) del servidor central.
     */
    private void llamarSiguienteVentanilla() {
        if (enAtencionC2) {
            JOptionPane.showMessageDialog(this, "Termine la sesión activa primero.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int index = cmbC2ColaLlamar.getSelectedIndex();
        // Mapeo dinámico del tipo de mensaje de red según el combo estructurado
        Mensaje.Tipo tipo = (index == 1) ? Mensaje.Tipo.LLAMAR_SIGUIENTE_PRIORITARIO : Mensaje.Tipo.LLAMAR_SIGUIENTE_NORMAL;

        Mensaje res = conexionC2.enviarMensaje(new Mensaje(tipo, "Siguiente"));
        if (res.getTipo() == Mensaje.Tipo.RESPUESTA_OK && res.getUsuario() != null) {
            usuarioActualC2 = res.getUsuario();
            usuarioActualC2.setHoraAtencionInicio(LocalDateTime.now()); // Estampa temporal de inicio de atención

            DateTimeFormatter f = DateTimeFormatter.ofPattern("hh:mm:ss a");
            lblC2Ticket.setText(usuarioActualC2.getNumeroTicket());
            lblC2Dpi.setText(usuarioActualC2.getDpi());
            lblC2Ingreso.setText(usuarioActualC2.getHoraIngreso() != null ? usuarioActualC2.getHoraIngreso().format(f) : "—");
            lblC2Atencion.setText(usuarioActualC2.getHoraAtencionInicio().format(f));
            
            txtC2Nombre.setText("");
            txtC2Apellido.setText("");
            txtC2Motivo.setText("");

            // Inicialización y arranque del hilo secundario del Cronómetro de Atención
            enAtencionC2 = true;
            hiloCronometroC2 = new Thread(() -> {
                int segs = 0;
                while (enAtencionC2) {
                    try {
                        Thread.sleep(1000); // Demora controlada de 1 segundo
                        segs++;
                        String clock = String.format("%02d:%02d", segs / 60, segs % 60);
                        // Delegación de renderizado al hilo despachador de eventos de Swing
                        SwingUtilities.invokeLater(() -> lblC2Cronometro.setText(clock));
                    } catch (InterruptedException e) { break; }
                }
            });
            hiloCronometroC2.start();
        } else {
            JOptionPane.showMessageDialog(this, res.getDetalle(), "Información", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * Detiene el hilo del cronómetro activo, recopila la identidad capturada por el operador
     * y despacha un mensaje de tipo FINALIZAR_ATENCION para ordenar al servidor volcar los datos a la persistencia.
     */
    private void finalizarAtencionVentanilla() {
        if (!enAtencionC2 || usuarioActualC2 == null) {
            JOptionPane.showMessageDialog(this, "No hay clientes activos.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        enAtencionC2 = false; // Bandera en false interrumpe inmediatamente el bucle del hilo del cronómetro

        String nombre = txtC2Nombre.getText().trim();
        String apellido = txtC2Apellido.getText().trim();
        String motivo = txtC2Motivo.getText().trim();

        // Normalización básica de entradas vacías
        if (nombre.isEmpty()) nombre = "N/A";
        if (apellido.isEmpty()) apellido = "N/A";
        if (motivo.isEmpty()) motivo = "Sin especificar";

        usuarioActualC2.setNombre(nombre);
        usuarioActualC2.setApellido(apellido);
        usuarioActualC2.setMotivoAtencion(motivo);
        usuarioActualC2.setHoraAtencionFin(LocalDateTime.now()); // Estampa de tiempo para cierre de transacciones
        usuarioActualC2.setAgenteQueAtendio("Ventanilla 1");

        Mensaje fin = new Mensaje(Mensaje.Tipo.FINALIZAR_ATENCION, "Cierre");
        fin.setUsuario(usuarioActualC2);

        String ticketActual = usuarioActualC2.getNumeroTicket();

        Mensaje res = conexionC2.enviarMensaje(fin);
        if (res.getTipo() == Mensaje.Tipo.RESPUESTA_OK) {
            // Este log se intercepta y se inyecta directamente al JTextArea inferior
            System.out.println("Atención Finalizada -> Ticket: " + ticketActual + " | Cliente: " + nombre + " " + apellido + " | Motivo: " + motivo);
            
            JOptionPane.showMessageDialog(this, "Ficha cerrada y guardada en el sistema.");
            // Limpieza del estado y restablecimiento de variables visuales de la ficha de atención
            usuarioActualC2 = null;
            lblC2Ticket.setText("Ninguno");
            lblC2Dpi.setText("—");
            lblC2Ingreso.setText("—");
            lblC2Atencion.setText("—");
            lblC2Cronometro.setText("00:00");
            
            txtC2Nombre.setText("");
            txtC2Apellido.setText("");
            txtC2Motivo.setText("");
        } else {
            JOptionPane.showMessageDialog(this, res.getDetalle(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Punto de entrada del cliente del sistema.
     * Configura el Look & Feel nativo del sistema operativo anfitrión e inicia la ventana.
     */
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) {}
        SwingUtilities.invokeLater(() -> new SistemaBancoUnificado().setVisible(true));
    }
}