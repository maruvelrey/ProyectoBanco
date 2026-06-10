package Proyecto;

import java.io.Serializable;

//envoltorio de red que actua como protocolo de transferencia
public class Mensaje implements Serializable {
    private static final long serialVersionUID = 1L;
    
    public enum Tipo {
        REGISTRAR_USUARIO,
        LLAMAR_SIGUIENTE_NORMAL,
        LLAMAR_SIGUIENTE_PRIORITARIO,
        FINALIZAR_ATENCION,
        RESPUESTA_OK,
        RESPUESTA_ERROR
    }
    
    private Tipo tipo;
    private String detalle;
    private Usuario usuario;
    
    
    public Mensaje( Tipo tipo, String detalle ) {
        this.tipo = tipo;
        this.detalle = detalle;
    }
    
    public Tipo getTipo() { return tipo; }
    public String getDetalle() { return detalle; }
    public void setDetalle( String detalle ) { this.detalle = detalle; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario( Usuario u ) { this.usuario = u; }
}