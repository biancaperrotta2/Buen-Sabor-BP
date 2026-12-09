package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.ClienteBaseResponse;
import com.aluracursos.buensaborbp.dto.DetalleFacturaResponse;
import com.aluracursos.buensaborbp.dto.EmpresaResponse;
import com.aluracursos.buensaborbp.dto.FacturaFullResponse;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Arma la misma factura en dos formatos, a partir de los mismos datos (FacturaFullResponse):
// HTML para la previsualización en pantalla (Diálogo Factura, historia #14, figura 43) y PDF
// (con OpenPDF) para descargar. Mismo contenido en los dos: fecha, número, datos del cliente,
// recuadro de la empresa, detalle, montos y "Gracias por tu compra". Ninguno consulta la base.
@Component
public class FacturaDocumentRenderer {

    // La factura guarda solo el día (Factura.fechaFacturacion es LocalDate).
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final String MENSAJE_FINAL =
            "Gracias por elegir El Buen Sabor. Ante cualquier consulta sobre esta compra, comunicate con nosotros "
                    + "indicando el número de factura.";

    // Datos de contacto del local: no están en la base, son configurables (los valores por
    // defecto son los mismos de ejemplo que muestra la página de inicio).
    @Value("${empresa.telefono:+54 261 555-0123}")
    private String telefonoEmpresa = "+54 261 555-0123";
    @Value("${empresa.email:contacto@elbuensabor.com.ar}")
    private String emailEmpresa = "contacto@elbuensabor.com.ar";
    @Value("${empresa.web:www.elbuensabor.com.ar}")
    private String webEmpresa = "www.elbuensabor.com.ar";

    public String renderizarHtml(FacturaFullResponse factura) {
        StringBuilder filas = new StringBuilder();
        for (DetalleFacturaResponse detalle : factura.detallesFactura()) {
            filas.append("<tr>")
                    .append("<td>").append(escapar(detalle.nombreArticulo())).append("</td>")
                    .append("<td class=\"num\">").append(formatoMoneda(detalle.precioUnitario())).append("</td>")
                    .append("<td class=\"num\">").append(detalle.cantidad()).append("</td>")
                    .append("<td class=\"num\">").append(formatoMoneda(detalle.subtotal())).append("</td>")
                    .append("</tr>");
        }

        StringBuilder datosCliente = new StringBuilder();
        for (String linea : lineasCliente(factura)) {
            datosCliente.append(escapar(linea)).append("<br>");
        }
        StringBuilder datosEmpresa = new StringBuilder();
        List<String> empresa = lineasEmpresa(factura);
        datosEmpresa.append("<strong>").append(escapar(empresa.get(0))).append("</strong><br>");
        for (String linea : empresa.subList(1, empresa.size())) {
            datosEmpresa.append(escapar(linea)).append("<br>");
        }

        return """
            <html>
            <head>
              <meta charset="UTF-8">
              <style>
                body { font-family: Arial, sans-serif; color: #333; font-size: 13px; margin: 16px; }
                .fecha { color: #777; margin-bottom: 12px; }
                .encabezado { width: 100%%; border-collapse: collapse; }
                .encabezado td { vertical-align: top; padding: 0; }
                .titulo { font-size: 15px; margin-bottom: 4px; }
                .empresa { background: #f6efe2; padding: 10px 12px; width: 300px; }
                .empresa table { border-collapse: collapse; }
                .empresa td { vertical-align: middle; font-size: 11px; line-height: 1.4; }
                .logo { width: 52px; height: 52px; margin-right: 10px; display: block; }
                .detalle { width: 100%%; border-collapse: collapse; margin-top: 22px; }
                .detalle th { text-align: left; color: #777; font-weight: normal; font-size: 11px; text-transform: uppercase;
                              border-bottom: 1px solid #ddd; padding: 8px; }
                .detalle td { border-bottom: 1px solid #eee; padding: 8px; }
                .num { text-align: right; }
                .detalle th.num { text-align: right; }
                .montos { width: 100%%; border-collapse: collapse; margin-top: 10px; }
                .montos td { padding: 2px 8px; color: #555; }
                .montos .etiqueta { text-transform: uppercase; font-size: 11px; }
                .montos .total td { font-size: 15px; color: #222; border-top: 1px solid #ddd; padding-top: 8px; }
                .pago { margin-top: 10px; color: #555; }
                .gracias { margin-top: 22px; color: #555; }
                .gracias p { font-size: 11px; color: #777; margin: 4px 0 0; }
              </style>
            </head>
            <body>
              <div class="fecha">%s</div>
              <table class="encabezado"><tr>
                <td>
                  <div class="titulo"><strong>FACTURA %s</strong></div>
                  %s
                </td>
                <td style="text-align:right">
                  <div class="empresa" style="display:inline-block; text-align:left">
                    <table><tr>
                      <td><svg class="logo" viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><circle cx="32" cy="32" r="31" fill="#f2b52c"/><path d="M14 30.5c0-9.4 8-16 18-16s18 6.6 18 16c0 .8-.6 1.5-1.5 1.5h-33c-.9 0-1.5-.7-1.5-1.5Z" fill="#1c1815"/><path d="M13 34h38l-4 3.2-3.6-2.2-4 3-4-3-3.4 3.4-3.6-3.4-4 3-4-3-3.4 2.4Z" fill="#1c1815"/><rect x="13" y="39" width="38" height="5.5" rx="2.75" fill="#1c1815"/><path d="M14.5 47h35c0 3.3-2.7 5.5-6 5.5h-23c-3.3 0-6-2.2-6-5.5Z" fill="#1c1815"/></svg></td>
                      <td>%s</td>
                    </tr></table>
                  </div>
                </td>
              </tr></table>
              <table class="detalle">
                <thead>
                  <tr><th>Producto</th><th class="num">Precio</th><th class="num">Cantidad</th><th class="num">Total</th></tr>
                </thead>
                <tbody>
                  %s
                </tbody>
              </table>
              <table class="montos">
                <tr><td class="etiqueta">Subtotal</td><td class="num">%s</td></tr>
                <tr><td class="etiqueta">Envío</td><td class="num">%s</td></tr>
                <tr><td class="etiqueta">Descuento</td><td class="num">%s</td></tr>
                <tr class="total"><td>TOTAL</td><td class="num"><strong>%s</strong></td></tr>
              </table>
              <div class="pago">Forma de pago: %s</div>
              <div class="gracias">
                <strong>Gracias por tu compra</strong>
                <p>%s</p>
              </div>
            </body>
            </html>
            """.formatted(
                factura.fecha() != null ? factura.fecha().format(FORMATO_FECHA) : "",
                escapar(factura.numeroFactura()),
                datosCliente,
                datosEmpresa,
                filas,
                formatoMoneda(factura.subtotal()),
                formatoMoneda(cero(factura.envio())),
                descuentoTexto(factura.descuento()),
                formatoMoneda(factura.total()),
                escapar(nombreFormaPago(factura.metodoPago())),
                escapar(MENSAJE_FINAL)
            );
    }

    // Sello de la marca (hamburguesa en carbón sobre círculo mostaza), el mismo dibujo que el logo SVG
    // del frontend. Se dibuja con Java2D porque OpenPDF no lee SVG; coordenadas del viewBox 0 0 64 64.
    private static Image selloParaPdf() {
        int escala = 4;
        BufferedImage imagen = new BufferedImage(64 * escala, 64 * escala, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = imagen.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(escala, escala);
            g.setColor(new Color(0xF2, 0xB5, 0x2C));
            g.fill(new Ellipse2D.Double(1, 1, 62, 62));
            g.setColor(new Color(0x1C, 0x18, 0x15));
            g.fill(new Arc2D.Double(14, 14.5, 36, 35, 0, 180, Arc2D.CHORD));
            Path2D queso = new Path2D.Double();
            double[][] puntos = {{13, 34}, {51, 34}, {47, 37.2}, {43.4, 35}, {39.4, 38}, {35.4, 35}, {32, 38.4},
                    {28.4, 35}, {24.4, 38}, {20.4, 35}, {17, 37.4}};
            queso.moveTo(puntos[0][0], puntos[0][1]);
            for (int i = 1; i < puntos.length; i++) {
                queso.lineTo(puntos[i][0], puntos[i][1]);
            }
            queso.closePath();
            g.fill(queso);
            g.fill(new RoundRectangle2D.Double(13, 39, 38, 5.5, 5.5, 5.5));
            Area panAbajo = new Area(new RoundRectangle2D.Double(14.5, 41.5, 35, 11, 12, 11));
            panAbajo.intersect(new Area(new Rectangle2D.Double(0, 47, 64, 10)));
            g.fill(panAbajo);
        } finally {
            g.dispose();
        }
        try {
            return Image.getInstance(imagen, null);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo dibujar el logo de la factura", e);
        }
    }

    public byte[] renderizarPdf(FacturaFullResponse factura) {
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();

        Font gris = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(120, 120, 120));
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
        Font chica = FontFactory.getFont(FontFactory.HELVETICA, 8);
        Font chicaNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
        Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font total = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);

        try {
            PdfWriter.getInstance(document, salida);
            document.open();

            document.add(new Paragraph(factura.fecha() != null ? factura.fecha().format(FORMATO_FECHA) : "", gris));
            document.add(Chunk.NEWLINE);

            // Encabezado: datos del cliente a la izquierda, recuadro de la empresa a la derecha.
            PdfPTable encabezado = new PdfPTable(2);
            encabezado.setWidthPercentage(100);
            encabezado.setWidths(new float[]{1.1f, 1f});

            PdfPCell cliente = sinBorde(new PdfPCell());
            cliente.addElement(new Paragraph("FACTURA " + factura.numeroFactura(), titulo));
            for (String linea : lineasCliente(factura)) {
                cliente.addElement(new Paragraph(linea, normal));
            }
            encabezado.addCell(cliente);

            PdfPTable recuadro = new PdfPTable(2);
            recuadro.setWidths(new float[]{0.6f, 2f});
            PdfPCell celdaLogo = sinBorde(new PdfPCell(selloParaPdf(), true));
            celdaLogo.setHorizontalAlignment(Element.ALIGN_CENTER);
            celdaLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
            celdaLogo.setFixedHeight(40);
            recuadro.addCell(celdaLogo);
            PdfPCell datos = sinBorde(new PdfPCell());
            datos.setPaddingLeft(8);
            List<String> empresa = lineasEmpresa(factura);
            datos.addElement(new Paragraph(empresa.get(0), chicaNegrita));
            for (String linea : empresa.subList(1, empresa.size())) {
                datos.addElement(new Paragraph(linea, chica));
            }
            recuadro.addCell(datos);
            PdfPCell celdaRecuadro = sinBorde(new PdfPCell(recuadro));
            celdaRecuadro.setBackgroundColor(new Color(246, 239, 226));
            celdaRecuadro.setPadding(8);
            encabezado.addCell(celdaRecuadro);
            document.add(encabezado);
            document.add(Chunk.NEWLINE);

            PdfPTable tabla = new PdfPTable(4);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{4, 2, 1.3f, 2});
            agregarEncabezado(tabla, "PRODUCTO", gris, Element.ALIGN_LEFT);
            agregarEncabezado(tabla, "PRECIO", gris, Element.ALIGN_RIGHT);
            agregarEncabezado(tabla, "CANTIDAD", gris, Element.ALIGN_RIGHT);
            agregarEncabezado(tabla, "TOTAL", gris, Element.ALIGN_RIGHT);
            for (DetalleFacturaResponse detalle : factura.detallesFactura()) {
                tabla.addCell(celda(detalle.nombreArticulo(), normal, Element.ALIGN_LEFT));
                tabla.addCell(celda(formatoMoneda(detalle.precioUnitario()), normal, Element.ALIGN_RIGHT));
                tabla.addCell(celda(String.valueOf(detalle.cantidad()), normal, Element.ALIGN_RIGHT));
                tabla.addCell(celda(formatoMoneda(detalle.subtotal()), normal, Element.ALIGN_RIGHT));
            }
            document.add(tabla);

            PdfPTable montos = new PdfPTable(2);
            montos.setWidthPercentage(100);
            montos.setWidths(new float[]{4, 2});
            agregarMonto(montos, "SUBTOTAL", formatoMoneda(factura.subtotal()), gris, normal);
            agregarMonto(montos, "ENVÍO", formatoMoneda(cero(factura.envio())), gris, normal);
            agregarMonto(montos, "DESCUENTO", descuentoTexto(factura.descuento()), gris, normal);
            PdfPCell etiquetaTotal = celda("TOTAL", total, Element.ALIGN_LEFT);
            PdfPCell valorTotal = celda(formatoMoneda(factura.total()), total, Element.ALIGN_RIGHT);
            etiquetaTotal.setBorder(Rectangle.TOP);
            valorTotal.setBorder(Rectangle.TOP);
            etiquetaTotal.setBorderColor(new Color(221, 221, 221));
            valorTotal.setBorderColor(new Color(221, 221, 221));
            montos.addCell(etiquetaTotal);
            montos.addCell(valorTotal);
            document.add(montos);

            document.add(new Paragraph("Forma de pago: " + nombreFormaPago(factura.metodoPago()), normal));
            document.add(Chunk.NEWLINE);
            document.add(new Paragraph("Gracias por tu compra", negrita));
            document.add(new Paragraph(MENSAJE_FINAL, gris));

            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF de la factura", e);
        }

        return salida.toByteArray();
    }

    // Nombre, dirección de entrega, teléfono y email del cliente (los que existan).
    private List<String> lineasCliente(FacturaFullResponse factura) {
        List<String> lineas = new ArrayList<>();
        ClienteBaseResponse cliente = factura.cliente();
        if (cliente != null) {
            lineas.add((cliente.nombre() + " " + (cliente.apellido() == null ? "" : cliente.apellido())).trim());
        }
        if (tieneTexto(factura.direccionEntrega())) {
            lineas.add(factura.direccionEntrega());
        }
        if (cliente != null && tieneTexto(cliente.telefono()) && !"Sin especificar".equals(cliente.telefono())) {
            lineas.add(cliente.telefono());
        }
        if (cliente != null && tieneTexto(cliente.email())) {
            lineas.add(cliente.email());
        }
        return lineas;
    }

    // Nombre (primera línea), CUIT, dirección del local y contacto.
    private List<String> lineasEmpresa(FacturaFullResponse factura) {
        EmpresaResponse empresa = factura.empresa();
        List<String> lineas = new ArrayList<>();
        lineas.add(empresa != null && tieneTexto(empresa.nombre()) ? empresa.nombre().toUpperCase(ES_AR) : "EL BUEN SABOR");
        if (empresa != null && empresa.cuit() != null) {
            lineas.add("CUIT " + empresa.cuit());
        }
        if (tieneTexto(factura.direccionLocal())) {
            lineas.add(factura.direccionLocal() + ", Mendoza");
        }
        lineas.add(telefonoEmpresa);
        lineas.add(emailEmpresa);
        lineas.add(webEmpresa);
        return lineas;
    }

    private String nombreFormaPago(String formaPago) {
        if (formaPago == null) {
            return "";
        }
        return switch (formaPago) {
            case "EFECTIVO" -> "Efectivo";
            case "MERCADO_PAGO" -> "Mercado Pago";
            case "CRIPTO" -> "Criptomonedas";
            default -> formaPago;
        };
    }

    private PdfPCell sinBorde(PdfPCell celda) {
        celda.setBorder(Rectangle.NO_BORDER);
        return celda;
    }

    private PdfPCell celda(String texto, Font fuente, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto == null ? "" : texto, fuente));
        celda.setBorder(Rectangle.BOTTOM);
        celda.setBorderColor(new Color(235, 235, 235));
        celda.setHorizontalAlignment(alineacion);
        celda.setPadding(6);
        return celda;
    }

    private void agregarEncabezado(PdfPTable tabla, String texto, Font fuente, int alineacion) {
        PdfPCell celda = celda(texto, fuente, alineacion);
        celda.setBorderColor(new Color(221, 221, 221));
        tabla.addCell(celda);
    }

    private void agregarMonto(PdfPTable tabla, String etiqueta, String valor, Font fuenteEtiqueta, Font fuenteValor) {
        tabla.addCell(sinBorde(new PdfPCell(new Phrase(etiqueta, fuenteEtiqueta))));
        PdfPCell celdaValor = sinBorde(new PdfPCell(new Phrase(valor, fuenteValor)));
        celdaValor.setHorizontalAlignment(Element.ALIGN_RIGHT);
        tabla.addCell(celdaValor);
    }

    private boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }

    private BigDecimal cero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private String descuentoTexto(BigDecimal descuento) {
        return descuento != null && descuento.compareTo(BigDecimal.ZERO) > 0 ? "-" + formatoMoneda(descuento) : formatoMoneda(BigDecimal.ZERO);
    }

    // Formato argentino: $ 15.000,00
    String formatoMoneda(BigDecimal valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(ES_AR);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(cero(valor).setScale(2, RoundingMode.HALF_UP));
    }

    private String escapar(String texto) {
        return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
