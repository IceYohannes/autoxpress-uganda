package ug.autoxpress.ui;

/** Every tab implements this, so the main window can reload it when the user opens the tab. */
public interface Refreshable {
    void refresh();
}
