package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Sucursal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id_sucursal;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private LocalTime horarioApertura;

    @Column(nullable = false)
    private LocalTime horarioCierre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "domicilio_id", referencedColumnName = "id")
    private Domicilio domicilio;

    @Builder.Default
    @Column(nullable = false)
    @org.hibernate.annotations.ColumnDefault("false")
    private Boolean abiertoManual = false;

    public boolean estaAbierta(LocalTime ahora) {
        if (Boolean.TRUE.equals(abiertoManual)) {
            return true;
        }
        if (horarioApertura.equals(horarioCierre)) {
            return true;
        }
        if (horarioApertura.isBefore(horarioCierre)) {
            return !ahora.isBefore(horarioApertura) && ahora.isBefore(horarioCierre);
        }
        return !ahora.isBefore(horarioApertura) || ahora.isBefore(horarioCierre);
    }

    public String direccionTexto() {
        if (domicilio == null) {
            return null;
        }
        String ciudad = domicilio.getCiudad() != null ? ", " + domicilio.getCiudad().getNombre() : "";
        return domicilio.getCalle() + " " + domicilio.getNumero() + ciudad;
    }
}
