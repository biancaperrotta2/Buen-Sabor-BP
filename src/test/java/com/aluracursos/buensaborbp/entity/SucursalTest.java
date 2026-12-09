package com.aluracursos.buensaborbp.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class SucursalTest {

    private Sucursal sucursal(boolean abiertoManual) {
        return Sucursal.builder().nombre("Casa Central")
                .horarioApertura(LocalTime.of(20, 0)).horarioCierre(LocalTime.MIDNIGHT)
                .abiertoManual(abiertoManual).build();
    }

    @Test
    @DisplayName("Respeta el horario cuando no está abierto a mano (cruza la medianoche)")
    void horarioNormal() {
        Sucursal s = sucursal(false);
        assertThat(s.estaAbierta(LocalTime.of(21, 0))).isTrue();
        assertThat(s.estaAbierta(LocalTime.of(10, 0))).isFalse();
    }

    @Test
    @DisplayName("Abierto a mano por el administrador: toma pedidos fuera de horario")
    void abiertoManual() {
        assertThat(sucursal(true).estaAbierta(LocalTime.of(10, 0))).isTrue();
    }
}
