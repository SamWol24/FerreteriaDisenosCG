package cg.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CalculadoraMateriales {

    private CalculadoraMateriales() {}

    public static DetalleCotizacion estimar(
            Producto producto,
            BigDecimal area,
            BigDecimal desperdicio,
            boolean unidadEntera) {

        if (producto == null || area == null || desperdicio == null
                || area.signum() <= 0
                || desperdicio.signum() < 0
                || desperdicio.compareTo(BigDecimal.valueOf(100)) > 0) {

            throw new IllegalArgumentException(
                    "Revisa el producto, el área y el desperdicio (0 a 100 %).");
        }

        BigDecimal rendimiento = producto.coberturaM2();

        if (rendimiento == null || rendimiento.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El producto no tiene un rendimiento válido registrado.");
        }

        // Calcula la cantidad según el tipo de rendimiento.
        BigDecimal cantidad = switch (producto.tipoRendimiento()) {

            case "M2_POR_UNIDAD" ->
                area.divide(rendimiento, 12, RoundingMode.CEILING);

            case "UNIDADES_POR_M2", "KG_POR_M2", "M3_POR_M2" ->
                area.multiply(rendimiento);

            default ->
                throw new IllegalArgumentException(
                        "El producto tiene un tipo de rendimiento no válido.");
        };

        // Aplica el porcentaje de desperdicio.
        cantidad = cantidad.multiply(
                BigDecimal.ONE.add(desperdicio.movePointLeft(2)));

        // Redondea hacia arriba según la configuración.
        cantidad = cantidad.setScale(
                unidadEntera ? 0 : 3,
                RoundingMode.CEILING);

        if (cantidad.compareTo(new BigDecimal("999999999.999")) > 0) {
            throw new IllegalArgumentException(
                    "La cantidad calculada supera el límite.");
        }

        return new DetalleCotizacion(
                producto.id(),
                producto.nombre(),
                producto.unidad(),
                cantidad,
                producto.venta());
    }
}