package ug.autoxpress.model;

import java.math.BigDecimal;

/**
 * A drop-down choice that also carries a price, e.g. a stock line
 * ("Pirelli P1 | batch AX-2026-001 | 36 in stock") or a clinic service.
 *  available = units in stock (or -1 when not relevant, e.g. a service)
 */
public record Choice(int id, String label, int available, BigDecimal price) {
    @Override
    public String toString() {
        return label;
    }
}
