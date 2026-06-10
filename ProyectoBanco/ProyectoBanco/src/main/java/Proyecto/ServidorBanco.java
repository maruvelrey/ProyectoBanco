
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Proyecto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

public class ServidorBanco extends JFrame {

    private static final int PUERTO = 5000;
    private static final String ARCHIVO_LOG = "usuarios_atendidos.csv";

    // ── ESTRUCTURAS DE DATOS (Obligatorias) ───────────────────────────────
    private static final Queue<Usuario> colaNormal = new LinkedList<>();
    private static final PriorityQueue<Usuario> colaPrioritaria = new PriorityQueue<>();
    private static final LinkedList<Usuario> historialMemoria = new LinkedList<>(); // Estructura adicional

    // Contadores de tickets
    private static int contadorNormal = 0;
    private static int contadorPrioritario = 0;

    // ── COMPONENTES GRÁFICOS (Para visualización en tiempo real) ──────────
    private JTextArea txtMonitor;
    private JLabel lblNormales, lblPrioritarios, lblAtendidos;

    public ServidorBanco() {
        // Configuración básica de la ventana del Servidor
        setTitle("Servidor Central de Atención - Sistema de Colas");
        setSize(650, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        // Estilo visual limpio y sencillo
        JPanel panelPrincipal = new JPanel(new BorderLayout(10, 10));
        panelPrincipal.setBorder(new EmptyBorder(15, 15, 15, 15));
        panelPrincipal.setBackground(new Color(240, 242, 245));

        // Panel Superior: Cuadros Estadísticos (Dashboard en tiempo real)
        JPanel panelContadores = new JPanel(new GridLayout(1, 3, 10, 0));
        panelContadores.setBackground(new Color(240, 242, 245));
        
        lblNormales = crearTarjetaEstadistica("En Cola Normal: 0", new Color(26, 43, 74));
        lblPrioritarios = crearTarjetaEstadistica("En Cola Prioritaria: 0", new Color(185, 28, 28));
        lblAtendidos = crearTarjetaEstadistica("Total Atendidos: 0", new Color(21, 128, 61));
        
        panelContadores.add(lblNormales);
        panelContadores.add(lblPrioritarios);
        panelContadores.add(lblAtendidos);
        panelPrincipal.add(panelContadores, BorderLayout.NORTH);

        // Panel Central: Monitor de Actividad (Log en tiempo real)
        txtMonitor = new JTextArea();
        txtMonitor.setEditable(false);
        txtMonitor.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtMonitor.setBackground(Color.WHITE);
        JScrollPane scrollMonitor = new JScrollPane(txtMonitor);
        scrollMonitor.setBorder(BorderFactory.createTitledBorder("Monitor de Eventos de Red"));
        panelPrincipal.add(scrollMonitor, BorderLayout.CENTER);

        add(panelPrincipal);
        
        log("[SERVIDOR] Interfaz gráfica iniciada.");
        
        // Arrancar el hilo del Socket para no congelar la GUI (Principio de las diapositivas)
        iniciarConexionRed();
    }

    // Auxiliar para diseñar las etiquetas de conteo rápido
    private JLabel crearTarjetaEstadistica(String texto, Color colorFondo) {
        JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
        etiqueta.setFont(new Font("Segoe UI", Font.BOLD, 13));
        etiqueta.setForeground(Color.WHITE);
        etiqueta.setOpaque(true);
        etiqueta.setBackground(colorFondo);
        etiqueta.setBorder(new EmptyBorder(15, 10, 15, 10));
        return etiqueta;
    }

    // Escribe en la pantalla del servidor y hace scroll automático
    private void log(String mensaje) {
        txtMonitor.append(mensaje + "\n");
        txtMonitor.setCaretPosition(txtMonitor.getDocument().getLength());
    }

    // Actualiza los paneles numéricos desde cualquier hilo de forma segura
    private void actualizarPantalla() {
        SwingUtilities.invokeLater(() -> {
            synchronized (ServidorBanco.class) {
                lblNormales.setText("En Cola Normal: " + colaNormal.size());
                lblPrioritarios.setText("En Cola Prioritaria: " + colaPrioritaria.size());
                lblAtendidos.setText("Total Atendidos: " + historialMemoria.size());
            }
        });
    }

    // ── CONTROL DE CONCURRENCIA E HILOS (Estilo Diapositivas) ─────────────
    private void iniciarConexionRed() {
        // Hilo secundario para que el ServerSocket.accept() no congele la ventana
        Thread hiloServidor = new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
                log("[RED] Escuchando conexiones en el puerto " + PUERTO + "...");
                
                while (true) {
                    Socket socketCliente = serverSocket.accept();
                    log("[CONEXIÓN] Cliente conectado desde: " + socketCliente.getInetAddress());
                    
                    // Se crea y arranca un hilo independiente para atender a este cliente específico
                    ManejadorCliente manejador = new ManejadorCliente(socketCliente);
                    new Thread(manejador).start();
                }
            } catch (IOException e) {
                log("[ERROR RED] Fallo en el servidor: " + e.getMessage());
            }
        });
        hiloServidor.start();
    }

    // Clase interna Runnable (Hilo) dedicada a gestionar cada terminal conectada
    private class ManejadorCliente implements Runnable {
        private final Socket socket;

        public ManejadorCliente(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (ObjectOutputStream salida = new ObjectOutputStream(socket.getOutputStream());
                 ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream())) {

                while (true) {
                    // Espera a recibir un objeto Mensaje enviado por los clientes
                    Mensaje mensajeRecibido = (Mensaje) entrada.readObject();
                    if (mensajeRecibido == null) break;

                    // Procesar el mensaje y responder
                    Mensaje respuesta = procesarMensaje(mensajeRecibido);
                    salida.writeObject(respuesta);
                    salida.flush();
                    
                    // Refrescar las estadísticas en la pantalla principal
                    actualizarPantalla();
                }
            } catch (EOFException e) {
                // Desconexión normal del cliente
            } catch (Exception e) {
                log("[INFO] Cliente desconectado o error de comunicación.");
            } finally {
                try { socket.close(); } catch (IOException e) { /* ocultar */ }
            }
        }

        // Método sincronizado para manipular las colas de forma segura compartida
        private Mensaje procesarMensaje(Mensaje msg) {
            switch (msg.getTipo()) {
                case REGISTRAR_USUARIO:
                    Usuario nuevo = msg.getUsuario();
                    nuevo.setHoraIngreso(LocalDateTime.now());

                    synchronized (ServidorBanco.class) {
                        if ("PRIORITARIA".equalsIgnoreCase(nuevo.getTipoAtencion())) {
                            contadorPrioritario++;
                            nuevo.setNumeroTicket(String.format("P%04d", contadorPrioritario));
                            colaPrioritaria.add(nuevo);
                            log("[REGISTRO] Ticket " + nuevo.getNumeroTicket() + " añadido a Cola Prioritaria.");
                        } else {
                            contadorNormal++;
                            nuevo.setNumeroTicket(String.format("N%04d", contadorNormal));
                            colaNormal.add(nuevo);
                            log("[REGISTRO] Ticket " + nuevo.getNumeroTicket() + " añadido a Cola General.");
                        }
                    }
                    Mensaje respuestaReg = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "Usuario registrado exitosamente.");
                    respuestaReg.setUsuario(nuevo);
                    return respuestaReg;

                case LLAMAR_SIGUIENTE_NORMAL:
                    synchronized (ServidorBanco.class) {
                        if (colaNormal.isEmpty()) {
                            return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "No hay usuarios en la cola general.");
                        }
                        Usuario atendido = colaNormal.poll();
                        log("[LLAMADA] Ventanilla solicitó siguiente Normal. Asignado: " + atendido.getNumeroTicket());
                        Mensaje resp = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "OK");
                        resp.setUsuario(atendido);
                        return resp;
                    }

                case LLAMAR_SIGUIENTE_PRIORITARIO:
                    synchronized (ServidorBanco.class) {
                        if (colaPrioritaria.isEmpty()) {
                            return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "No hay usuarios prioritarios.");
                        }
                        Usuario prioritario = colaPrioritaria.poll();
                        log("[LLAMADA] Ventanilla solicitó siguiente Prioritario. Asignado: " + prioritario.getNumeroTicket());
                        Mensaje respP = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "OK");
                        respP.setUsuario(prioritario);
                        return respP;
                    }

                case FINALIZAR_ATENCION:
                    Usuario finalizado = msg.getUsuario();
                    if (finalizado == null) {
                        return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "Datos de atención inválidos.");
                    }

                    synchronized (ServidorBanco.class) {
                        historialMemoria.add(finalizado); // Guardar en nuestra estructura de datos adicional
                        guardarEnArchivoCSV(finalizado);  // Persistencia de datos inmediata
                        log("[FINALIZADO] Ticket " + finalizado.getNumeroTicket() + " guardado en historial y CSV.");
                    }
                    return new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "Atención finalizada correctamente.");

                default:
                    return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "Operación no soportada.");
            }
        }

        // ── PERSISTENCIA DE DATOS (Escritura física de bitácora) ──────────────
        private void guardarEnArchivoCSV(Usuario u) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(ARCHIVO_LOG, true))) {
                pw.println(u.toCSV());
            } catch (IOException e) {
                log("[ERROR ARCHIVO] No se pudo escribir en la bitácora: " + e.getMessage());
            }
        }
    }

    // Método principal que ejecuta la aplicación y le da el aspecto visual del sistema operativo
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } 
        catch (Exception e) { /* usar por defecto */ }
        
        SwingUtilities.invokeLater(() -> {
            new ServidorBanco().setVisible(true);
        });
    }
}