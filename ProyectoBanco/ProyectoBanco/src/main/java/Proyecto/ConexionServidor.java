package Proyecto;

import java.io.*;
import java.net.Socket;

//gestor de canales socket transitorios para inyección y lectura asincrona de objetos
public class ConexionServidor {
    private boolean conectado = false;
    private static final boolean PRUEBA = false;
    
    public boolean conectar( String ip, int puerto ) {
        if (PRUEBA) {
            conectado = true;
            return true;
        }
        
        //Verificación de disponibilidad de puerto receptor
        try (Socket s = new Socket(ip, puerto)) {
            conectado = true;
            System.out.println("[CLIENTE] puerto verificado en " + ip + ": " + puerto );
            return true;
        } catch (IOException e) {
            conectado = false;
            System.err.println("[CLIENTE] error de enlace: " + e.getMessage());
            return false;
        }
    }
    
    public synchronized Mensaje enviarMensaje( Mensaje msg ) {
        if (!conectado && !conectar("localhost", 5000) ) {
            return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "el servidor central no se encuentra disponible");
        }
        try (Socket socket = new Socket("localhost", 5000);
            ObjectOutputStream salida = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream())) {

           salida.writeObject(msg);
           salida.flush();
           return (Mensaje) entrada.readObject();
        } catch (Exception e) {
            return new Mensaje(Mensaje.Tipo.RESPUESTA_ERROR, "caida de transmisión de red: " + e.getMessage());
        }
    }
}