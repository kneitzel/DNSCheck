package de.neitzel.dnscheck.fx;

import de.neitzel.fx.i18n.Messages;
import de.neitzel.dnscheck.fx.model.ZoneEditor;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Save, explicitly discard, or cancel before replacing an edited definition. */
public final class UnsavedChanges {
    /** Restricts construction of the unsaved-change prompt utility. */
    private UnsavedChanges() {}

    /**
     * Obtains a decision on pending editor changes before navigation continues.
     *
     * @param editor editable local zone model
     * @param files service used to access zone definitions
     * @param owner parent window for modal UI
     * @return whether navigation may continue
     */
    public static boolean confirm(ZoneEditor editor, ZoneFiles files, Window owner) {
        return confirm(editor, files, owner, DnsCheckFxApp.languages(null).forClass(UnsavedChanges.class));
    }

    /**
     * Offers localized save, discard and cancellation choices for a dirty editor.
     *
     * @param editor editable local zone model
     * @param files service used to access zone definitions
     * @param owner parent window for modal UI
     * @param resources localized text used by the desktop UI
     * @return whether navigation may continue
     */
    public static boolean confirm(ZoneEditor editor, ZoneFiles files, Window owner, Messages resources) {
        if (editor != null && editor.isApplying()) {
            Alert pending = new Alert(Alert.AlertType.INFORMATION, resources.text("dialog.pending"), ButtonType.OK);
            if (owner != null) pending.initOwner(owner);
            pending.showAndWait();
            return false;
        }
        if (editor == null || !editor.isDirty()) return true;
        ButtonType save = new ButtonType(resources.text("dialog.save"), ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType(resources.text("dialog.discard"), ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                resources.text("dialog.askSave", editor.getZone()), save, discard, ButtonType.CANCEL);
        alert.setHeaderText(resources.text("dialog.unsaved"));
        if (owner != null) alert.initOwner(owner);
        ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (choice == discard) return true;
        if (choice != save) return false;
        try {
            files.save(editor);
            return true;
        } catch (Exception failure) {
            Alert error = new Alert(Alert.AlertType.ERROR, "Could not save: " + failure.getMessage(), ButtonType.OK);
            if (owner != null) error.initOwner(owner);
            error.showAndWait();
            return false;
        }
    }
}
