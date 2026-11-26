package com.example.data.remote

object GasBridgeCodeProvider {
    val BRIDGE_SNIPPET: String = """
// Tambahkan / ganti fungsi doGet(e) dan tambahkan doPost(e) di Code.gs
// agar Web App tetap berjalan DAN APK Android bisa CRUD langsung ke Google Sheet:

function doGet(e) {
  var action = e && e.parameter ? e.parameter.action : '';
  if (action === 'getMonthList') {
    return jsonOutput_(getMonthList());
  }
  if (action === 'getDashboardData') {
    return jsonOutput_(getDashboardData({ bulan: e.parameter.bulan || '' }));
  }
  if (action === 'getDailyList') {
    return jsonOutput_(getDailyList(e.parameter));
  }
  // Mode Web App HTML tetap berjalan normal:
  return HtmlService.createTemplateFromFile('Index')
    .evaluate()
    .setTitle('Monitoring Sales Harian')
    .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
}

function doPost(e) {
  try {
    var body = JSON.parse(e.postData.contents || '{}');
    var action = body.action || '';
    var p = body.payload || {};
    var res;
    if (action === 'saveDailyInput') res = saveDailyInput(p);
    else if (action === 'deleteDailyInput') res = deleteDailyInput(p.tgl);
    else if (action === 'saveMonthlyTarget') res = saveMonthlyTarget(p);
    else if (action === 'deleteMonthlyTarget') res = deleteMonthlyTargetCompat_(p.bulan);
    else res = { success: false, message: 'Action tidak dikenal: ' + action };
    return jsonOutput_(res);
  } catch (err) {
    return jsonOutput_({ success: false, message: err.toString() });
  }
}

function deleteMonthlyTargetCompat_(bulan) {
  if (typeof deleteMonthlyTarget === 'function') {
    return deleteMonthlyTarget(bulan);
  }
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sh = ss.getSheetByName('Target');
  if (!sh) return { success: false, message: 'Sheet Target tidak ditemukan.' };
  var vals = sh.getDataRange().getValues();
  for (var i = vals.length - 1; i >= 1; i--) {
    if (String(vals[i][0]).trim() === String(bulan).trim()) {
      sh.deleteRow(i + 1);
      return { success: true, message: 'Target bulan ' + bulan + ' dihapus.' };
    }
  }
  return { success: false, message: 'Target bulan tidak ditemukan.' };
}

function jsonOutput_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
""".trimIndent()
}
