package Proyecto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

public class Cliente1 extends JFrame {
    
    private static final Color AZUL = new Color(26, 43, 74);
    private static final Color DORADO = new Color(212, 160, 23);
    private static final Color FONDO = new Color(245, 244, 241);

    private final ConexionServidor conexion = new ConexionServidor();
    private JTextField txtDpi;
    private JComboBox<String> cmbTipo, cmbServicio;
    private DefaultListModel<String> modeloLista;

    public Cliente1() {
        setTitle("Kiosco de Autoservicio - Emisión de Tickets");
        setSize(400, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(FONDO);
        setLayout(new BorderLayout(10, 10));

        // Título Superior
        JLabel lblTitulo = new JLabel("BIENVENIDO AL BANCO", SwingConstants.CENTER);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitulo.setForeground(AZUL);
        lblTitulo.setBorder(new EmptyBorder(15, 0, 10, 0));
        add(lblTitulo, BorderLayout.NORTH);

        // Formulario Central
        JPanel panelForm = new JPanel(new GridLayout(3, 2, 10, 15));
        panelForm.setBackground(FONDO);
        panelForm.setBorder(new EmptyBorder(10, 25, 10, 25));

        panelForm.add(new JLabel("Número de DPI:"));
        txtDpi = new JTextField();
        panelForm.add(txtDpi);

        panelForm.add(new JLabel("Tipo de Atención:"));
        cmbTipo = new JComboBox<>(new String[]{"NORMAL", "PRIORITARIA"});
        panelForm.add(cmbTipo);

        panelForm.add(new JLabel("Servicio Requerido:"));
        cmbServicio = new JComboBox<>(new String[]{"Caja", "Servicio al Cliente", "Trámites"});
        panelForm.add(cmbServicio);

        // Historial Inferior de Tickets Emitidos
        modeloLista = new DefaultListModel<>();
        JList<String> listaTickets = new JList<>(modeloLista);
        JScrollPane scroll = new JScrollPane(listaTickets);
        scroll.setBorder(BorderFactory.createTitledBorder("Mis Tickets Generados"));

        JPanel panelCentro = new JPanel(new BorderLayout(10, 10));
        panelCentro.setBackground(FONDO);
        panelCentro.add(panelForm, BorderLayout.NORTH);
        panelCentro.add(scroll, BorderLayout.CENTER);
        add(panelCentro, BorderLayout.CENTER);

        // Botón de Envío
        JButton btnGenerar = new JButton("GENERAR TICKET");
        btnGenerar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnGenerar.setBackground(DORADO);
        btnGenerar.setForeground(Color.WHITE);
        btnGenerar.setFocusPainted(false);
        btnGenerar.setBorder(new EmptyBorder(12, 0, 12, 0));
        btnGenerar.addActionListener((ActionEvent e) -> registrarTicket());
        add(btnGenerar, BorderLayout.SOUTH);

        // Conexión inmediata al Servidor al iniciar la ventana
        conectarAlServidor();
    }

    private void conectarAlServidor() {
        if (conexion.conectar("localhost", 5000)) {
            System.out.println("[KIOSCO] Enlazado al servidor.");
        } else {
            JOptionPane.showMessageDialog(this, "No se pudo conectar al Servidor Central.", "Error de Red", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registrarTicket() {
        String dpi = txtDpi.getText().trim();
        if (dpi.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Por favor ingrese su DPI.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String tipo = (String) cmbTipo.getSelectedItem();
        String servicio = (String) cmbServicio.getSelectedItem();

        Usuario nuevoUsuario = new Usuario(dpi, tipo, servicio, "");
        Mensaje peticion = new Mensaje(Mensaje.Tipo.REGISTRAR_USUARIO, "Registrar");
        peticion.setUsuario(nuevoUsuario);

        Mensaje respuesta = conexion.enviarMensaje(peticion);

        if (respuesta.getTipo() == Mensaje.Tipo.RESPUESTA_OK && respuesta.getUsuario() != null) {
            Usuario uAsignado = respuesta.getUsuario();
            modeloLista.addElement(uAsignado.getNumeroTicket() + " - " + uAsignado.getServicio() + " [" + tipo + "]");
            txtDpi.setText("");
            JOptionPane.showMessageDialog(this, "Su Ticket es: " + uAsignado.getNumeroTicket(), "Éxito", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Error: " + respuesta.getDetalle(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) {}
        SwingUtilities.invokeLater(() -> new Cliente1().setVisible(true));
    }
}