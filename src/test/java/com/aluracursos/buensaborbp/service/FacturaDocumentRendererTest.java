package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.ClienteBaseResponse;
import com.aluracursos.buensaborbp.dto.DetalleFacturaResponse;
import com.aluracursos.buensaborbp.dto.EmpresaResponse;
import com.aluracursos.buensaborbp.dto.FacturaFullResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class FacturaDocumentRendererTest {

    private final FacturaDocumentRenderer renderer = new FacturaDocumentRenderer();

    private FacturaFullResponse factura(String direccionEntrega, BigDecimal envio, BigDecimal descuento) {
        ClienteBaseResponse cliente = Mockito.mock(ClienteBaseResponse.class);
        when(cliente.nombre()).thenReturn("Ana");
        when(cliente.apellido()).thenReturn("Pérez");
        when(cliente.email()).thenReturn("ana@example.com");
        when(cliente.telefono()).thenReturn("2614234234");
        DetalleFacturaResponse detalle = new DetalleFacturaResponse("Hamburguesa <Cheese>", 2, new BigDecimal("7500"), new BigDecimal("15000"));
        return new FacturaFullResponse(1L, "000123", LocalDateTime.of(2026, 11, 24, 0, 0), cliente,
                new EmpresaResponse(1L, "El Buen Sabor", "El Buen Sabor SRL", 20123456789L, List.of()),
                List.of(detalle), new BigDecimal("15000"), envio, descuento,
                new BigDecimal("15000").add(envio == null ? BigDecimal.ZERO : envio).subtract(descuento == null ? BigDecimal.ZERO : descuento),
                "MERCADO_PAGO", direccionEntrega, "Panamericana 1321, Godoy Cruz");
    }

    @Test
    void html_traeClienteEmpresaDetalleMontosYAgradecimiento() {
        String html = renderer.renderizarHtml(factura("Perú 1100, Capital", new BigDecimal("1500"), null));

        assertThat(html).contains("24/11/2026", "FACTURA 000123", "Ana Pérez", "Perú 1100, Capital", "2614234234", "ana@example.com");
        assertThat(html).contains("EL BUEN SABOR", "CUIT 20123456789", "Panamericana 1321, Godoy Cruz, Mendoza", "contacto@elbuensabor.com.ar");
        assertThat(html).contains("Hamburguesa &lt;Cheese&gt;", "$ 7.500,00", "$ 15.000,00", "$ 1.500,00", "$ 16.500,00");
        assertThat(html).contains("Mercado Pago", "Gracias por tu compra");
        assertThat(html).doesNotContain("<Cheese>");
    }

    @Test
    void html_retiroEnLocal_conDescuento() {
        String html = renderer.renderizarHtml(factura("Retiro en el local", null, new BigDecimal("1500")));

        assertThat(html).contains("Retiro en el local", "-$ 1.500,00", "$ 13.500,00");
    }

    @Test
    void pdf_esUnPdfValido() {
        byte[] pdf = renderer.renderizarPdf(factura("Perú 1100, Capital", new BigDecimal("1500"), null));

        assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(1000);
    }
}
