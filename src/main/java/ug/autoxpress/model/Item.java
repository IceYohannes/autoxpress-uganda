package ug.autoxpress.model;

/**
 * One choice in a drop-down list: the database id we need, and the text the user sees.
 * A "record" is a short way to write a class that just holds values.
 */
public record Item(int id, String label) {
    @Override
    public String toString() {
        return label;   // JComboBox shows whatever toString() returns
    }
}
