# Desktop workspace and settings

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=desktop.task kind=task audience=user -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

**Restore a working session without losing pending edits**

1. Open a [local directory](local.md) with **File → Open…**. The Zones sidebar identifies invalid entries and the Keys sidebar shows key filenames. Open two valid zones in tabs, split the view and keep one editor visible. Opening visible tabs can start a live transfer.

2. Use **File → Reload** to refresh clean tabs. If a modified file conflicts with a pending edit, compare both versions before choosing **Reload from disk**. When leaving a changed tab, save, discard or cancel the transition.

3. On the next start check the restored folder, its tabs, language and theme. Switching themes should preserve your drafts. The most recent folder may be unavailable on another machine.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| DESK-01 | The previous directory no longer exists on startup. | The desktop requests a chooser. |
| DESK-02 | The preferences file contains malformed JSON. | Reading and writing report errors and preserve the original bytes. |
| DESK-03 | A split view and floating tab are saved and read from the same directory. | The layout and return position round-trip. |
| DESK-04 | The theme changes while a record dialog contains edits. | The draft remains and the theme change does not trigger another transfer or save the definition. |

## Implementation
<!-- doc: id=desktop.implementation kind=implementation audience=developer -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

[RecentDirectories](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) records previously opened folders in the native user configuration. [FolderLayout](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/FolderLayout.java) saves per-folder docking state in `.dnscheck-layout.json`. [DnsThemes](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsThemes.java) manages appearance. Neither file is a zone definition. The separate [record grid setup](grid.md) can affect every folder.

## Operations and recovery
<!-- doc: id=desktop.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

When a folder disappears, choose its replacement explicitly. For malformed history preserve the file before repair and inspect [the platform paths](../../dnscheck-fx/README.md#run-during-development). Reconciliation cannot recover unsaved editor work. Keep layout errors separate from domain-file conflicts and failed live loads.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| DESK-01 | [DnsCheckFxApp](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsCheckFxApp.java), [RecentDirectories](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) | **Covered** · [StartupDirectoryTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/StartupDirectoryTest.java#L36) · The startup test removes a previously usable path. |
| DESK-02 | [RecentDirectories](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) | **Covered** · [RecentDirectoriesTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecentDirectoriesTest.java#L105) · The test checks the unchanged malformed file. |
| DESK-03 | [FolderLayout](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/FolderLayout.java) | **Covered** · [FolderLayoutTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/FolderLayoutTest.java#L31) · The restored layout equals the saved data. |
| DESK-04 | [DnsThemes](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsThemes.java) | **Covered** · [ZoneLiveViewTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L426) · The test checks draft state, transfer count and disk content. |

The tests cover model and JavaFX behavior. Recheck desktop launchers, OS-level file dialogs, detached windows and localization on each target platform.
