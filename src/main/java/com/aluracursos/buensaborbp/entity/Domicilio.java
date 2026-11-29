package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Domicilio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String calle;
    private String numero; 
    private String cp;     
    private String piso;
    private String nroDepto;
    private String aclaraciones;
    private String alias;
    private boolean activo;

    // Barrio o localidad, texto libre (figura 14); no cambia el costo de envío, que es por ciudad.
    private String localidad;

    // Punto que el cliente marcó en el mapa (figura 14, "Coordenadas"). Las direcciones cargadas
    // antes del 2026-11-29 no las tienen; el mapa de Órdenes usa entonces la dirección escrita.
    private Double latitud;
    private Double longitud;

    @ManyToOne
    @JoinColumn(name = "id_ciudad")
    private Ciudad ciudad;
}