package Proyecto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Cliente2 extends JFrame {

    private static final Color VERDE_OSCURO = new Color(20, 83, 45);
    private static final Color VERDE_BTN = new Color(21, 128, 61);
    private static final Color FONDO = new Color(245, 244, 241);

    private final ConexionServidor conexion = new ConexionServidor();
    private Usuario usuarioActual = null;
    
    // Control de estado de atención en hilo
    private boolean enAtencion = false;
    private Thread hiloCronometro;

    private JLabel lblTicket, lblDpi, lblCronometro;
    private JTextField txtNombre, txtApellido, txtMotivo;
    private JComboBox<String> cmbColaLlamar;

    public Cliente2() {
        setTitle("Terminal de Operador - Panel de Atención");
        setSize(450, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Encabezado
        JPanel panelTop = new JPanel(new GridLayout(2, 1));
        panelTop.setBackground(VERDE_OSCURO);
        JLabel lblVentanilla = new JLabel("VENTANILLA DE ATENCIÓN", SwingConstants.CENTER);
        lblVentanilla.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblVentanilla.setForeground(Color.WHITE);
        panelTop.add(lblVentanilla);

        cmbColaLlamar = new JComboBox<>(new String[]{"COLA GENERAL (NORMAL)", "COLA PRIORITARIA"});
        panelTop.add(cmbColaLlamar);
        add(panelTop, BorderLayout.NORTH);

        // Panel Central de Trabajo
        JPanel panelCentro = new JPanel(new GridLayout(5, 2, 10, 15));
        panelCentro.setBackground(FONDO);
        panelCentro.setBorder(new EmptyBorder(20, 25, 20, 25));

        panelCentro.add(new JLabel("Ticket Actual:"));
        lblTicket = new JLabel("Ninguno", SwingConstants.LEFT);
        lblTicket.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panelCentro.add(lblTicket);

        panelCentro.add(new JLabel("DPI Cliente:"));
        lblDpi = new JLabel("—");
        panelCentro.add(lblDpi);

        panelCentro.add(new JLabel("Nombre:"));
        txtNombre = new JTextField();
        panelCentro.add(txtNombre);

        panelCentro.add(new JLabel("Apellido:"));
        txtApellido = new JTextField();
        panelCentro.add(txtApellido);

        panelCentro.add(new JLabel("Motivo de Visita:"));
        txtMotivo = new JTextField();
        panelCentro.add(txtMotivo);

        // Panel Inferior: Cronómetro y Botones
        JPanel panelInferior = new JPanel(new BorderLayout(10, 10));
        panelInferior.setBackground(FONDO);

        lblCronometro = new JLabel("Duración de Atención: 00:00", SwingConstants.CENTER);
        lblCronometro.setFont(new Font("Consolas", Font.BOLD, 16));
        panelInferior.add(lblCronometro, BorderLayout.NORTH);

        JPanel panelBotones = new JPanel(new GridLayout(1, 2, 10, 0));
        JButton btnLlamar = new JButton("LLAMAR SIGUIENTE");
        btnLlamar.setBackground(AZUL_BOTON());
        btnLlamar.setForeground(Color.WHITE);
        btnLlamar.addActionListener(e -> llamarSiguiente());

        JButton btnFinalizar = new JButton("FINALIZAR");
        btnFinalizar.setBackground(VERDE_BTN);
        btnFinalizar.setForeground(Color.WHITE);
        btnFinalizar.addActionListener(e -> finalizarAtencion());

        panelBotones.add(btnLlamar);
        panelBotones.add(btnFinalizar);
        panelInferior.add(panelBotones, BorderLayout.CENTER);
        add(panelInferior, BorderLayout.SOUTH);

        JPanel contenedorCentro = new JPanel(new BorderLayout());
        contenedorCentro.add(panelCentro, BorderLayout.CENTER);
        add(contenedorCentro, BorderLayout.CENTER);

        conexion.conectar("localhost", 5000);
    }

    private Color AZUL_BOTON() { return new Color(29, 78, 216); }

    // Método para pedir el siguiente cliente al servidor usando hilos ordenados
    private void llamarSiguiente() {
        if (enAtencion) {
            JOptionPane.showMessageDialog(this, "Debe finalizar la atención en curso antes de llamar a otro cliente.", "Alerta", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int seleccion = cmbColaLlamar.getSelectedIndex();
        Mensaje.Tipo tipoPeticion = (seleccion == 1) ? Mensaje.Tipo.LLAMAR_SIGUIENTE_PRIORITARIO : Mensaje.Tipo.LLAMAR_SIGUIENTE_NORMAL;

        Mensaje respuesta = conexion.enviarMensaje(new Mensaje(tipoPeticion, "Llamar"));

        if (respuesta.getTipo() == Mensaje.Tipo.RESPUESTA_OK && respuesta.getUsuario() != null) {
            usuarioActual = respuesta.getUsuario();
            usuarioActual.setHoraAtencionInicio(LocalDateTime.now());
            
            lblTicket.setText(usuarioActual.getNumeroTicket());
            lblDpi.setText(usuarioActual.getDpi());
            txtNombre.setText("");
            txtApellido.setText("");
            txtMotivo.setText("");

            // Restricción de hilos obligatoria (Cronómetro nativo al estilo de la diapositiva de hilos)
            enAtencion = true;
            iniciarContadorTiempo();
        } else {
            JOptionPane.showMessageDialog(this, respuesta.getDetalle(), "Cola Vacía", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Crea un hilo para actualizar el segundero sin congelar los botones de la interfaz
    private void iniciarContadorTiempo() {
        hiloCronometro = new Thread(() -> {
            int segundos = 0;
            while (enAtencion) {
                try {
                    Thread.sleep(1000); // Uso tradicional de hilos
                    segundos++;
                    int mins = segundos / 60;
                    int secs = segundos % 60;
                    String tiempoFmt = String.format("Duración de Atención: %02d:%02d", mins, secs);
                    
                    SwingUtilities.invokeLater(() -> lblCronometro.setText(tiempoFmt));
                } catch (InterruptedException ex) {
                    break;
                }
            }
        });
        hiloCronometro.start();
    }

    // Termina la transacción y envía el log finalizado al Servidor Central para el CSV
    private void finalizarAtencion() {
        if (!enAtencion || usuarioActual == null) {
            JOptionPane.showMessageDialog(this, "No hay ningún usuario activo en ventanilla.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        enAtencion = false; // Detiene el hilo del cronómetro inmediatamente

        usuarioActual.setNombre(txtNombre.getText().trim());
        usuarioActual.setApellido(txtApellido.getText().trim());
        usuarioActual.setMotivoAtencion(txtMotivo.getText().trim());
        usuarioActual.setHoraAtencionFin(LocalDateTime.now());
        usuarioActual.setAgenteQueAtendio("Ventanilla 1");

        Mensaje peticionFin = new Mensaje(Mensaje.Tipo.FINALIZAR_ATENCION, "Terminado");
        peticionFin.setUsuario(usuarioActual);

        Mensaje respuesta = conexion.enviarMensaje(peticionFin);

        if (respuesta.getTipo() == Mensaje.Tipo.RESPUESTA_OK) {
            JOptionPane.showMessageDialog(this, "Atención registrada y guardada con éxito.");
            usuarioActual = null;
            lblTicket.setText("Ninguno");
            lblDpi.setText("—");
            lblCronometro.setText("Duración de Atención: 00:00");
        } else {
            JOptionPane.showMessageDialog(this, "Error al guardar: " + respuesta.getDetalle());
        }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) {}
        SwingUtilities.invokeLater(() -> new Cliente2().setVisible(true));
    }
}