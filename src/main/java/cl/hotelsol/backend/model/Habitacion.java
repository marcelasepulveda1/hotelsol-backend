package cl.hotelsol.backend.model;

import jakarta.persistence.*;

/** Tabla PRODUCTO del modelo: en HotelSol el producto que se vende es la habitación. */
@Entity
@Table(name = "habitacion")
public class Habitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String codigo;

    @Column(length = 255)
    private String descripcion;

    @Column(nullable = false)
    private Integer capacidad;

    /** Precio por noche en pesos chilenos. */
    @Column(nullable = false)
    private Integer precio;

    /** Disponible o Mantención. */
    @Column(nullable = false, length = 20)
    private String estado = "Disponible";

    @Column(nullable = false)
    private boolean oferta = false;

    /** Relación PRODUCTO ← CATEGORIA: cada habitación pertenece a una categoría. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    public Habitacion() {
    }

    public Habitacion(String codigo, String descripcion, Integer capacidad, Integer precio,
                      boolean oferta, Categoria categoria) {
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.capacidad = capacidad;
        this.precio = precio;
        this.oferta = oferta;
        this.categoria = categoria;
    }

    /** Porcentaje de descuento de las habitaciones en oferta. */
    public static final int DESCUENTO_OFERTA = 20;

    /** Precio por noche que se cobra: con 20% de descuento si está en oferta. Se envía al frontend como "precioFinal". */
    public Integer getPrecioFinal() {
        if (precio == null) {
            return null;
        }
        return oferta ? precio * (100 - DESCUENTO_OFERTA) / 100 : precio;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public boolean isOferta() { return oferta; }
    public void setOferta(boolean oferta) { this.oferta = oferta; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
}
