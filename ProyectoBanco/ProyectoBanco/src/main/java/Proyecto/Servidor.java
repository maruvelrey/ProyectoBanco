package Proyecto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * Clase Servidor
 */
public class Servidor extends JFrame {

    private static final Color GRIS_OSCURO = new Color(31, 41, 55);
    private static final Color FONDO = new Color(243, 244, 246);

    // --- Estructuras de Datos de la API de Colecciones de Java ---
    private final Queue<Usuario> colaNormal = new LinkedList<>();            // Estructura FIFO estándar para flujo ordinario
    private final PriorityQueue<Usuario> colaPrioritaria = new PriorityQueue<>(); // Estructura Heap optimizada para atención preferencial
    private final ArrayList<Usuario> historialAtendidos = new ArrayList<>();   // Historial dinámico en memoria (Tercera Estructura Obligatoria)

    private int contadorTickets = 0;              // Correlativo general autoincremental para la emisión de carnets de turnos
    private final int puerto = 5000;              // Puerto de escucha en la máquina local
    private ServerSocket servidorSocket;          // Objeto central de enganche de red TCP/IP
    
    private DefaultTableModel modeloEspera;       // Modelo de datos para la visualización de la tabla en cola
    private DefaultTableModel modeloAtencion;     // Modelo de datos para la visualización de logs históricos
    private JLabel lblContadores;

    /**
     * Constructor principal de la ventana del servidor: Inicializa componentes del monitor e inicia el hilo de la infraestructura de red.
     */
    public Servidor() {
        super("Servidor Banco — Administrador de Estructuras Concurrentes");
        construirUI();
        iniciarServidorSockets();
    }

    /**
     * Construye y organiza la consola gráfica del servidor central.
     */
    private void construirUI() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(800, 550);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Header descriptivo de estado del servidor de datos
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(GRIS_OSCURO);
        head.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel titulo = new JLabel("Consola Central de Estructuras de Datos (Sockets Escucha)", JLabel.LEFT);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titulo.setForeground(Color.WHITE);
        lblContadores = new JLabel("En Sala: 0 | Total Atendidos: 0", JLabel.RIGHT);
        lblContadores.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblContadores.setForeground(new Color(209, 213, 219));
        head.add(titulo, BorderLayout.WEST);
        head.add(lblContadores, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        // División en dos rejillas horizontales para las tablas del sistema
        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 10));
        centro.setBackground(FONDO);
        centro.setBorder(new EmptyBorder(14, 14, 14, 14));

        modeloEspera = new DefaultTableModel(new String[]{"Ticket", "DPI", "Prioridad", "Servicio Solicitado"}, 0);
        modeloAtencion = new DefaultTableModel(new String[]{"Ticket", "Cliente", "Estacion", "Atencion", "Tiempo Total"}, 0);

        centro.add(crearPanelTabla("Cola de Usuarios en Espera (FIFO / Heap Priority)", new JTable(modeloEspera)));
        centro.add(crearPanelTabla("Historial de Transacciones Finalizadas (ArrayList Log)", new JTable(modeloAtencion)));
        add(centro, BorderLayout.CENTER);
    }

    private JPanel crearPanelTabla(String t, JTable tabla) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(FONDO);
        JLabel l = new JLabel(t);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        p.add(l, BorderLayout.NORTH);
        p.add(new JScrollPane(tabla), BorderLayout.CENTER);
        return p;
    }

    /**
     * Inicializa el demonio de red abriendo el puerto 5000 dentro de un hilo aislado: Esto evita que el bucle continuo 'while(true)' de aceptación de sockets congele la interfaz de usuario.
     */
    private void iniciarServidorSockets() {
        new Thread(() -> {
            try {
                servidorSocket = new ServerSocket(puerto);
                while (true) {
                    // El hilo principal de red se suspende en .accept() hasta el instante en que un cliente toca el puerto
                    Socket cliente = servidorSocket.accept();
                    // Inyección y despacho inmediato de la solicitud sobre un nuevo hilo concurrente trabajador
                    new Thread(new ManejadorCliente(cliente)).start();
                }
            } catch (IOException e) {
                System.out.println("error en serversocket: " + e.getMessage());
            }
        }).start();
    }

    /**
     * PROCESAR MENSAJE (Eje de exclusión mutua de la arquitectura).
     */
    private synchronized Mensaje procesarMensaje(Mensaje peticion) {
        switch (peticion.getTipo()) {
            
            case REGISTRAR_USUARIO:
                Usuario nuevo = peticion.getUsuario();
                contadorTickets++;
                String prefijo = nuevo.getTipoAtencion().equals("PRIORITARIA") ? "P" : "N";
                nuevo.setNumeroTicket(String.format("%s%04d", prefijo, contadorTickets)); // Formato alfanumérico de ticket

                // Evaluación lógica condicional para inserción en la colección correcta
                if (nuevo.getTipoAtencion().equals("PRIORITARIA")) {
                    colaPrioritaria.offer(nuevo); // Encolado asintótico en la cola de prioridad basado en montículos
                } else {
                    colaNormal.offer(nuevo);      // Encolado lineal clásico al final de la cola FIFO ordinaria
                }
                
                actualizarUI(); // Refresco inmediato del monitor de control interno
                Mensaje respuestaOk = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "ticket procesado");
                respuestaOk.setUsuario(nuevo);
                return respuestaOk;

            case LLAMAR_SIGUIENTE_NORMAL:
                if (colaNormal.isEmpty()) return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "no hay clientes en la cola ordinaria.");
                Usuario uNormal = colaNormal.poll(); // Desencolado FIFO (Remueve el elemento al frente de la cola)
                actualizarUI();
                Mensaje rNormal = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "atendiendo");
                rNormal.setUsuario(uNormal);
                return rNormal;

            case LLAMAR_SIGUIENTE_PRIORITARIO:
                if (colaPrioritaria.isEmpty()) return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "no hay clientes en la cola preferencial.");
                Usuario uPrioritario = colaPrioritaria.poll(); // Extracción de la raíz del Montículo de Prioridad (Heap)
                actualizarUI();
                Mensaje rPrioritario = new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "atendiendo");
                rPrioritario.setUsuario(uPrioritario);
                return rPrioritario;

            case FINALIZAR_ATENCION:
                Usuario f = peticion.getUsuario();
                historialAtendidos.add(f);    // Inserción indexada al final de la lista dinámica (ArrayList)
                escribirPersistenciaTexto(f); // Persistencia en disco duro
                actualizarUI();
                return new Mensaje(Mensaje.Tipo.RESPUESTA_OK, "registro completado exitosamente.");
        }
        return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "operacion invalida.");
    }

    /**
     * Recorre linealmente todas las colecciones en memoria e inyecta los objetos
     * dentro de los modelos visuales de la JTable. Utiliza SwingUtilities para delegar de forma segura la tarea.
     */
    private void actualizarUI() {
        SwingUtilities.invokeLater(() -> {
            modeloEspera.setRowCount(0); // Limpieza completa de filas de la tabla de espera
            
            // Renderizado secuencial de la cola de prioridad
            for (Usuario u : colaPrioritaria) {
                modeloEspera.addRow(new Object[]{u.getNumeroTicket(), u.getDpi(), u.getTipoAtencion(), u.getServicio()});
            }
            // Renderizado secuencial de la cola regular
            for (Usuario u : colaNormal) {
                modeloEspera.addRow(new Object[]{u.getNumeroTicket(), u.getDpi(), u.getTipoAtencion(), u.getServicio()});
            }

            modeloAtencion.setRowCount(0); // Limpieza completa de filas de la tabla de historial
            // Recorrido lineal iterativo del ArrayList histórico
            for (Usuario u : historialAtendidos) {
                // Cálculo de deltas temporales matemáticos exactos en segundos
                long dAtencion = Duration.between(u.getHoraAtencionInicio(), u.getHoraAtencionFin()).getSeconds();
                long dTotal = Duration.between(u.getHoraIngreso(), u.getHoraAtencionFin()).getSeconds();
                
                modeloAtencion.addRow(new Object[]{
                    u.getNumeroTicket(), u.getNombre() + " " + u.getApellido(), u.getAgenteQueAtendio(),
                    String.format("%02d:%02d s", dAtencion/60, dAtencion%60), String.format("%02d:%02d s", dTotal/60, dTotal%60)
                });
            }
            // Actualización atómica de los contadores métricos de la cabecera
            lblContadores.setText("En Sala: " + (colaNormal.size() + colaPrioritaria.size()) + " | Total Atendidos: " + historialAtendidos.size());
        });
    }

    private void escribirPersistenciaTexto(Usuario u) {
        File f = new File("reporte_atendidos.txt");
        // FileWriter inicializado con bandera en true habilita el modo "Append" (no sobreescribe el archivo anterior)
        try (FileWriter fw = new FileWriter(f, true);
             PrintWriter pw = new PrintWriter(fw)) {
            
            pw.println("==================================================");
            pw.println("TICKET GENERADO:     " + u.getNumeroTicket());
            pw.println("DPI CIUDADANO:       " + u.getDpi());
            pw.println("IDENTIDAD CAPTURADA: " + u.getNombre() + " " + u.getApellido());
            pw.println("SERVICIO ATENDIDO:   " + u.getServicio());
            pw.println("MOTIVO DETALLADO:    " + u.getMotivoAtencion());
            pw.println("VENTANILLA ASIGNADA: " + u.getAgenteQueAtendio());
            pw.println("CSV STRING:          " + u.toCSV()); // Formato serializable nativo simple
            pw.println("==================================================\n");
            
        } catch (IOException e) {
            System.err.println("error de io en persistencia: " + e.getMessage());
        }
    }

    /**
     * Clase Interna: ManejadorCliente (Runnable)
     * Hilo de ejecución secundario asignado de manera dedicada a cada petición de cliente.
     */
    private class ManejadorCliente implements Runnable {
        private final Socket socket;
        public ManejadorCliente(Socket s) { this.socket = s; }

        @Override
        public void run() {
            // Apertura de Streams binarios para lectura de objetos serializados desde la red
            try (ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
                 ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream())) {
                
                Mensaje p = (Mensaje) ois.readObject(); // Lectura asíncrona del mensaje recibido
                Mensaje r = procesarMensaje(p);         // Despacho controlado hacia el núcleo sincronizado del servidor
                
                oos.writeObject(r); // Escritura de respuesta hacia el cliente
                oos.flush();        // Limpieza de buffer de red obligatorio
                
            } catch (Exception e) { /* control de desconexiones parciales de sockets */ }
        }
    }

    /**
     * Punto de entrada principal para el encendido del servidor.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Servidor().setVisible(true));
    }
}