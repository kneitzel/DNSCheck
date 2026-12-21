package de.neitzel.dnscheck.fx;

import de.neitzel.dnscheck.core.model.*;
import de.neitzel.dnscheck.fx.model.*;
import de.neitzel.dnscheck.fx.view.RecordDialog;
import javafx.application.Platform;
import javafx.scene.control.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises record dialog defaults, edit modes and validation on the FX thread. */
class RecordDialogTest {

    /** Creates the RecordDialogTest fixture. */
    RecordDialogTest() {}

    /**
     * Initializes JavaFX before loading record dialogs.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @BeforeAll static void toolkit() throws Exception {
        Platform.setImplicitExit(false);
        CountDownLatch started = new CountDownLatch(1);
        try { Platform.startup(started::countDown); } catch (IllegalStateException running) { started.countDown(); }
        assertTrue(started.await(10, TimeUnit.SECONDS));
    }
    /**
     * New records default to file-only storage in the shared edit dialog.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void newRecordDefaultsToFileOnlyAndUsesTheSameDialog() throws Exception {
        onFx(() -> {
            var dialog = new RecordDialog(null, "example.com", null);
            var types = recordType(dialog);
            assertFalse(types.isEditable());
            assertFalse(types.isDisabled());
            assertEquals("A", types.getValue());
            assertEquals(types.getItems().stream().distinct().sorted().toList(), types.getItems());
            assertTrue(types.getItems().containsAll(List.of("AAAA", "CAA", "HTTPS", "MX", "NSAP-PTR",
                    "RESINFO", "RRSIG", "SVCB", "TLSA", "ZONEMD")));
            assertTrue(types.getItems().stream().noneMatch(List.of("SOA", "OPT", "TSIG", "ANY", "AXFR")::contains));
            assertTrue(box(dialog, "recordStore").isSelected());
            assertFalse(box(dialog, "recordOnline").isSelected());
            ((TextField) dialog.getDialogPane().lookup("#recordName")).setText("www");
            ((TextArea) dialog.getDialogPane().lookup("#recordRdata")).setText("192.0.2.1");
            Platform.runLater(() -> button(dialog, "applyRecordButton").fire());
            RecordChange result = dialog.showAndWait().orElseThrow();
            assertTrue(result.store()); assertFalse(result.online());
            assertEquals("A", result.replacement().type());
            assertEquals("www.example.com.", result.replacement().nameFqdn());
            return null;
        });
    }
    /**
     * Existing rows open read-only and permit a separately selected online edit.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void existingRecordOpensReadOnlyThenAllowsIndependentOnlineOnlyEdit() throws Exception {
        onFx(() -> {
            var live = new DnsRecord("www.example.com.", "A", "192.0.2.1", 300);
            var dialog = new RecordDialog(null, "example.com", new RecordRow(null, live, "Live only"));
            assertTrue(recordType(dialog).isDisabled());
            assertEquals("A", recordType(dialog).getValue());
            assertFalse(((TextField) dialog.getDialogPane().lookup("#recordName")).isEditable());
            assertTrue(button(dialog, "applyRecordButton").isDisabled());
            Platform.runLater(() -> {
                button(dialog, "editRecordButton").fire();
                assertTrue(dialog.isShowing());
                assertTrue(((TextField) dialog.getDialogPane().lookup("#recordName")).isEditable());
                recordType(dialog).getSelectionModel().select("AAAA");
                box(dialog, "recordOnline").setSelected(true);
                ((TextArea) dialog.getDialogPane().lookup("#recordRdata")).setText("2001:db8::2");
                button(dialog, "applyRecordButton").fire();
            });
            RecordChange result = dialog.showAndWait().orElseThrow();
            assertFalse(result.store()); assertTrue(result.online());
            assertFalse(recordType(dialog).isDisabled());
            assertFalse(recordType(dialog).isEditable());
            assertEquals("AAAA", result.replacement().type());
            assertEquals("2001:db8:0:0:0:0:0:2", result.replacement().rdata());
            return null;
        });
    }
    /**
     * Invalid record data leaves the dialog open and cancelling yields no mutation.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void invalidRdataKeepsTheDialogOpenAndCancelHasNoResult() throws Exception {
        onFx(() -> {
            var dialog = new RecordDialog(null, "example.com", null);
            ((TextArea) dialog.getDialogPane().lookup("#recordRdata")).setText("invalid-address");
            Platform.runLater(() -> {
                button(dialog, "applyRecordButton").fire();
                assertTrue(dialog.isShowing());
                assertFalse(((Label) dialog.getDialogPane().lookup("#recordError")).getText().isBlank());
                ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).fire();
            });
            assertTrue(dialog.showAndWait().isEmpty());
            return null;
        });
    }
    /**
     * Removal markers enable the pattern field and disable value and TTL input.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void removalModeUsesPatternAndDisablesValueAndTtl() throws Exception {
        onFx(() -> {
            var dialog = new RecordDialog(null, "example.com", null);
            ((TextField) dialog.getDialogPane().lookup("#recordName")).setText("old");
            recordType(dialog).getSelectionModel().select("TXT");
            box(dialog, "recordRemoval").setSelected(true);
            ((TextField) dialog.getDialogPane().lookup("#recordPattern")).setText("old*");
            assertTrue(dialog.getDialogPane().lookup("#recordRdata").isDisabled());
            assertTrue(dialog.getDialogPane().lookup("#recordTtl").isDisabled());
            Platform.runLater(() -> button(dialog, "applyRecordButton").fire());
            var result = dialog.showAndWait().orElseThrow();
            assertTrue(result.replacement().deletionMarker());
            assertEquals("TXT", result.replacement().type());
            assertEquals("old*", result.replacement().rdataPattern());
            assertNull(result.replacement().rdata());
            return null;
        });
    }
    /**
     * SOA details can be inspected and are protected from editing.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void soaDetailsAreVisibleButCannotBeEdited() throws Exception {
        onFx(() -> {
            var soa = new DnsRecord("example.com.", "SOA", "ns.example.com. hostmaster.example.com. 1 60 60 60 60", 300);
            var dialog = new RecordDialog(null, "example.com", new RecordRow(null, soa, "Live only"));
            assertTrue(recordType(dialog).isDisabled());
            assertEquals("SOA", recordType(dialog).getValue());
            assertTrue(button(dialog, "editRecordButton").isDisabled());
            assertTrue(button(dialog, "applyRecordButton").isDisabled());
            assertTrue(((Label) dialog.getDialogPane().lookup("#recordDetails")).getText().contains("Live TTL: 300"));
            return null;
        });
    }
    /**
     * Numeric codes retain their identity even when dnsjava lacks the IANA mnemonic.
     *
     * @throws Exception if dialog interaction fails
     */
    @Test void storedNumericTypesRoundTripThroughTheSelector() throws Exception {
        onFx(() -> {
            for (String code : List.of("TYPE261", "TYPE65280")) {
                var stored = new RecordSpec("www.example.com.", code, null, "*", true, new TtlPolicy.Ignore());
                var dialog = new RecordDialog(null, "example.com", new RecordRow(stored, null, "Removal"));
                assertEquals(code.equals("TYPE261") ? "RESINFO" : code, recordType(dialog).getValue());
                Platform.runLater(() -> {
                    button(dialog, "editRecordButton").fire();
                    button(dialog, "applyRecordButton").fire();
                });
                assertEquals(code, dialog.showAndWait().orElseThrow().replacement().type());
            }
            return null;
        });
    }

    /**
     * Finds the non-editable type selector.
     *
     * @param dialog dialog being inspected
     * @return record type dropdown
     */
    @SuppressWarnings("unchecked")
    private static ComboBox<String> recordType(RecordDialog dialog) {
        return (ComboBox<String>) dialog.getDialogPane().lookup("#recordType");
    }

    /**
     * Finds a checkbox by its FXML or CSS identifier.
     *
     * @param dialog dialog being inspected or updated
     * @param id identifier of the checkbox to find
     * @return checkbox found in the fixture
     */
    private static CheckBox box(RecordDialog dialog, String id) { return (CheckBox) dialog.getDialogPane().lookup("#" + id); }
    /**
     * Finds a dialog button by its identifier.
     *
     * @param dialog dialog being inspected or updated
     * @param id identifier of the dialog button to find
     * @return button found in the fixture
     */
    private static Button button(RecordDialog dialog, String id) {
        return dialog.getDialogPane().getButtonTypes().stream().map(type -> (Button) dialog.getDialogPane().lookupButton(type))
                .filter(button -> id.equals(button.getId())).findFirst().orElseThrow();
    }
    /**
     * Executes dialog interaction on the FX thread and returns its result.
     *
     * @param <T> value type carried by the operation
     * @param action operation to perform on the JavaFX thread
     * @return result of the FX-thread action
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action); Platform.runLater(task); return task.get(10, TimeUnit.SECONDS);
    }
}
