package Proyecto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

//Entidad de datos serializable que representa el perfil
public class Usuario implements Serializable, Comparable<Usuario> {
    private static final long serialVersionUID = 1L;
    
    private String dpi;
    private String nombre;
    private String apellido;
    private String tipoAtencion;
    private String servicio;
    private String motivoAtencion;
    private String numeroTicket;
    private LocalDateTime horaIngreso;
    private LocalDateTime horaAtencionInicio;
    private LocalDateTime horaAtencionFin;
    private String agenteQueAtendio;

    public Usuario(String dpi, String tipoAtencion, String servicio, String numeroTicket) {
        this.dpi = dpi;
        this.tipoAtencion = tipoAtencion;
        this.servicio = servicio;
        this.numeroTicket = numeroTicket;
    }
    
    @Override
    public int compareTo(Usuario otro) {
        if(this.horaIngreso == null || otro.horaIngreso == null) return 0;
        return this.horaIngreso.compareTo(otro.horaIngreso);
    }
    
    public String toCSV() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String fIngreso = horaIngreso != null ? horaIngreso.format(fmt) : "--";
        String fInicio = horaAtencionInicio != null ? horaAtencionInicio.format(fmt) : "--";
        String fFin = horaAtencionFin != null ? horaAtencionFin.format(fmt) : "--";
        
        String clienteNombre = (nombre != null && !nombre.isEmpty() ? nombre : "--");
        String clienteApellido = (apellido != null && !apellido.isEmpty() ? apellido : "--" );
        String motivo = (motivoAtencion != null && !motivoAtencion.isEmpty() ? motivoAtencion.replace(","," " ) : "--" );
        String agente = (agenteQueAtendio != null ? agenteQueAtendio : "--");
        
        return String.join(",", 
                numeroTicket,
                dpi,
                clienteNombre + " " + clienteApellido,
                tipoAtencion,
                servicio,
                motivo,
                fIngreso,
                fInicio,
                fFin,
                agente
        );
    }

    public String getDpi() {return dpi;}
    public void setDpi(String dpi) {this.dpi = dpi;}

    public String getNombre() {return nombre;}
    public void setNombre(String nombre) {this.nombre = nombre;}

    public String getApellido() {return apellido;}
    public void setApellido(String apellido) {this.apellido = apellido;}

    public String getTipoAtencion() {return tipoAtencion;}
    public void setTipoAtencion(String tipoAtencion) {this.tipoAtencion = tipoAtencion;}

    public String getServicio() {return servicio;}
    public void setServicio(String servicio) {this.servicio = servicio;}

    public String getMotivoAtencion() {return motivoAtencion;}
    public void setMotivoAtencion(String motivoAtencion) {this.motivoAtencion = motivoAtencion;}

    public String getNumeroTicket() {return numeroTicket;}
    public void setNumeroTicket(String numeroTicket) {this.numeroTicket = numeroTicket;}

    public LocalDateTime getHoraIngreso() {return horaIngreso;}
    public void setHoraIngreso(LocalDateTime horaIngreso) {this.horaIngreso = horaIngreso;}

    public LocalDateTime getHoraAtencionInicio() {return horaAtencionInicio;}
    public void setHoraAtencionInicio(LocalDateTime horaAtencionInicio) {this.horaAtencionInicio = horaAtencionInicio;}

    public LocalDateTime getHoraAtencionFin() {return horaAtencionFin;}
    public void setHoraAtencionFin(LocalDateTime horaAtencionFin) {this.horaAtencionFin = horaAtencionFin;}

    public String getAgenteQueAtendio() {return agenteQueAtendio;}
    public void setAgenteQueAtendio(String agenteQueAtendio) {this.agenteQueAtendio = agenteQueAtendio;}
    
    @Override
    public String toString() {
        return numeroTicket + " | DPI: " + dpi + " | " + tipoAtencion;
    }
    
}