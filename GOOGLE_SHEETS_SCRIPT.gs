/**
 * Geetha Restaurant — Google Sheets Sync Web App (Deploy one per branch: Vesu & Bhatar)
 * 1. Open Google Sheet -> Extensions -> Apps Script
 * 2. Paste this code -> Deploy -> New deployment -> Web app
 * 3. Execute as: Me | Who has access: Anyone
 * 4. Copy the https://script.google.com/... URL into Owner Dashboard -> Google Sheets settings.
 */
function doPost(e) {
  try {
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];
    if (sheet.getLastRow() === 0) {
      sheet.appendRow(["Timestamp", "Branch", "Event", "Table", "Bill/Order ID", "Phone", "Subtotal", "CGST", "SGST", "Total", "Items", "IdempotencyKey"]);
    }
    var data = JSON.parse(e.postData.contents || "{}");
    sheet.appendRow([
      data.timestamp || new Date().toISOString(),
      data.branchName || data.branch || "",
      data.eventType || "",
      data.table || "",
      data.billId || data.orderId || "",
      data.phone ? ("+91 " + data.phone) : "",
      data.subtotal || 0,
      data.cgst || 0,
      data.sgst || 0,
      data.total || 0,
      data.items || "",
      data.idempotencyKey || ""
    ]);
    return ContentService.createTextOutput(JSON.stringify({ ok: true })).setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService.createTextOutput(JSON.stringify({ ok: false, error: String(err) })).setMimeType(ContentService.MimeType.JSON);
  }
}
