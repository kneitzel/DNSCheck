# Record grid and live refresh

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=grid.task kind=task audience=user -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

**Distinguish a hidden row from missing DNS data**

1. Expand the Type group and check page count and active filters. Groups are page-local. A saved filter can hide every record in another zone. Use **Clear filters** before concluding a name is missing.

2. The grid refresh runs the local query. **Refresh live DNS** requests AXFR. A failed transfer leaves file entries visible with an unavailable live state. SOA is displayed read-only.

3. Open **Grid setup → Reload saved setup** to use a newer arrangement saved by a different tab. **Reset expansion** only resets disclosure choices. **Reset setup** restores defaults. These are separate from reloading a zone file.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| GRID-01 | A zone opens before the transfer completes. | File entries appear first and a later merged view includes live information and SOA. |
| GRID-02 | The background transfer fails. | Visible file entries remain and their live status is unknown. |
| GRID-03 | Saved grid settings are unreadable on initial load. | The first query and AXFR wait for explicit recovery. |

## Implementation
<!-- doc: id=grid.implementation kind=implementation audience=developer -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

[ZoneRecordGrid](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneRecordGrid.java) supplies stable keys and grouping behavior to the [FXML grid](../../dnscheck-fx/src/main/resources/de/neitzel/dnscheck/fx/view/Zone.fxml). [ZoneEditor](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/model/ZoneEditor.java) keeps file intent distinct from merged rows. [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L112) includes SOA in the desktop transfer. File, live and removal indicators explain row provenance alongside the status text.

## Operations and recovery
<!-- doc: id=grid.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

If restoration of the saved grid fails, use Retry after correcting the [settings location](../../dnscheck-fx/README.md#saved-grid-setups), or reset explicitly. Initial grid loading and AXFR can both be held until resolution. On quit, a failed settings write can be retried. Discarding pending grid settings does not replace the separate decision about unsaved zone edits.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| GRID-01 | [ZoneEditor](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/model/ZoneEditor.java), [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L112) | **Covered** · [ZoneLiveViewTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L78) · The fixture holds the live response before completing it. |
| GRID-02 | [ZoneController](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneController.java) | **Covered** · [ZoneLiveViewTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L108) · The test checks the unavailable label and clean editor state. |
| GRID-03 | [ZoneRecordGrid](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneRecordGrid.java) | **Covered** · [ZoneLiveViewTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L267) · The test compares initial and post-reset loading. |

The fixtures inject live results and errors. The test scope excludes actual server reachability and a multi-monitor window manager.
