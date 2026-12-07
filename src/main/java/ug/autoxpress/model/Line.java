package ug.autoxpress.model;

import java.math.BigDecimal;

/**
 * One line being prepared on screen before it is saved: a line of a sale (cart),
 * a line of an import batch, or a service on a clinic job.
 *
 *  id        -> batch_item_id (sale), product_id (batch) or service_id (clinic job)
 *  label     -> text shown to the user
 *  quantity  -> how many
 *  price     -> unit price (sale), unit cost (batch) or charge (clinic)
 *  extra     -> resale price for a batch line; not used otherwise
 */
public record Line(int id, String label, int quantity, BigDecimal price, BigDecimal extra) {

    public BigDecimal total() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
