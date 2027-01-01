# Architecture

This note describes how the inventory app is put together, and why the code is split the way it is. The goal is that a reader can open any class and know what it owns, without having to follow the whole program first.

The app is a small desktop stock manager. A shopkeeper adds products, records stock coming in and going out, and can save a reorder report. Data lives in CSV files next to the program. There is no database and no third-party library.

## The four layers

The code is grouped by job, not by screen. Each layer talks only to the layers below it.

```
ui          the Swing window, dialogs, table and drawing
   |
   v
service     the stock list and every rule about changing it
   |
   +------> model      what a product, a movement and a reorder line are
   |
   v
storage     CSV files on disk
```

`Main` sits above all four. It chooses the data folder, loads or seeds the inventory, and opens the window. It does not contain stock rules.

### Model

The model is the vocabulary of the shop.

* `Product` is one item on the shelf. The SKU is its identity. Quantity can only change through `addStock` and `removeStock`, so stock cannot go negative and cannot be overwritten from outside.
* `StockMovement` is one recorded change: a product added, stock in, stock out, or a product removed. The history is a list of these.
* `ReorderLine` is one row of a reorder plan: the product, how many to order, and what that will cost.

The model does not know about files, the window, or the rest of the stock list. A `Product` can validate itself. It cannot look up another product or write a CSV row.

### Service

`Inventory` is the only place that changes the stock list.

It keeps products in a map keyed by SKU, so a lookup is direct and a duplicate SKU is easy to refuse. It keeps history in a list, in the order things happened. Every add, edit, stock in, stock out and remove goes through this class. After a successful change it records a `StockMovement`.

Queries also live here: search, low stock, category names, totals, stock value by category, the combined table filter, and the reorder plan. The window asks for answers. It does not walk the product list itself.

The clock is injectable so tests can freeze timestamps. Loading saved data uses `restore`, which replaces the list and the history without writing new movement rows.

### Storage

Storage turns the inventory into files and back again.

* `InventoryStore` is the contract the rest of the app uses: does a save already exist, load it, save it, and where is the folder.
* `CsvInventoryStore` writes `products.csv` and `history.csv`. A save goes to a temporary file first, then is moved into place, so a crash cannot leave a half-written file.
* `Csv` reads and writes one CSV line, including fields that contain commas or quotes.
* `ReorderReportWriter` writes the one-off reorder CSV the user chooses from a file dialog. That file is a report, not the live inventory, so it is kept separate from the store.

Storage talks to `Inventory` only through its public queries and through `restore`. It does not change quantities or invent history.

### UI

The UI draws the window and collects what the user typed. It never edits a `Product` itself.

* `InventoryApp` is the main window: layout, shortcuts, refresh, and the actions that call `Inventory` and then save.
* `SummaryCards` shows the four totals above the table.
* `RecentMovements` shows the latest few movements beside the table.
* `ProductDialog` is the add and edit form.
* `StockChangeDialog` asks for a quantity and a note when stock comes in or goes out.
* `HistoryDialog` shows the full movement list.
* `ProductTableModel` presents products as table rows.
* `Theme` holds the light and dark colour schemes.
* Drawing helpers and hand-drawn widgets live in their own classes (`Ui`, `Card`, `FlatButton`, `Logo`, `CategoryChart`, table renderers) so the window class is not also a painting class.
* `Money` formats amounts as Ghana cedis, so every screen uses the same pattern.

When the user confirms an action, the window calls the service, asks storage to save, then refreshes. If the service refuses, the window shows the error and leaves the stock list as it was.

## Why this split

A reader should be able to change one concern without opening the others.

* A new validation rule belongs on `Product` or in `Inventory`, not in a button handler.
* A new file format would mean a new `InventoryStore`. The window would not need to change.
* A new column or colour belongs in the UI. The service does not know about tables or themes.
* Tests can exercise `Inventory` and the CSV store without opening a window. That is why the existing tests never start Swing.

The packages already followed this idea. This layout keeps that split and pulls work out of the two classes that had grown too large: the main window, and the grab-bag of drawing widgets.

## Data structures

* Products are stored in a `LinkedHashMap` keyed by SKU. Lookup is by SKU, insertion order is kept for the unsorted table, and a duplicate SKU is a single map check.
* History is an `ArrayList`. Movements are only appended, and the window reads them from newest to oldest.
* Category names use a `TreeSet` with case-insensitive order, so the filter list is stable and "Stationery" and "stationery" do not appear twice.
* Stock value by category is summed in a case-insensitive map, then copied into a `LinkedHashMap` sorted by value, largest first, so the chart can walk it in display order.

Money is `BigDecimal` with two decimal places. Prices and totals must not pick up binary rounding errors.

## What a change looks like

1. The window gathers input (a form, a spinner, a confirmation).
2. It calls one method on `Inventory`.
3. `Inventory` validates, updates the product, and appends a movement if the change succeeded.
4. The window asks `InventoryStore` to save.
5. The window reloads its table, cards and side panel from `Inventory` queries.

If step 3 fails, nothing is saved. If step 4 fails, the change is already in memory and the window says so, matching the previous behaviour.
