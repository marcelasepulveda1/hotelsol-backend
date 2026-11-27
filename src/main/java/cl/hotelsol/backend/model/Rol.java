package cl.hotelsol.backend.model;

/** Roles del sistema según las instrucciones de la EP3. */
public enum Rol {
    ADMIN,     // acceso total
    VENDEDOR,  // solo ve habitaciones y reservas (lista y detalle)
    CLIENTE    // solo accede a la tienda (catálogo y sus reservas)
}
