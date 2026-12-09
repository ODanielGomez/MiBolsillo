'use strict';

function saveAndroidBackup() {
  const filename = 'mi-bolsillo-copia-' + today() + '.json';
  try {
    AndroidFiles.saveBackup(filename, JSON.stringify(data, null, 2));
  } catch {
    alert('No fue posible preparar la copia de seguridad.');
  }
}

function copyAndroidText(text) {
  try {
    AndroidFiles.copyText(text);
  } catch {
    prompt('Copia el comprobante:', text);
  }
}

window.exportData = saveAndroidBackup;
window.copyPayableReceipt = (accountId, paymentId) =>
  copyAndroidText(payableReceiptData(accountId, paymentId).text);
window.copyReceipt = (accountId, paymentId) =>
  copyAndroidText(receiptData(accountId, paymentId).text);

window.confirmImageShare = function () {
  const image = pendingSharedImage;
  if (!image) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const base64 = reader.result.slice(reader.result.indexOf(',') + 1);
      AndroidFiles.shareReceipt(image.name, base64);
      if (pendingSharedImage === image) closeImagePreview();
    } catch {
      alert('No fue posible compartir la imagen.');
    }
  };
  reader.onerror = () => alert('No fue posible leer la imagen.');
  reader.readAsDataURL(image);
};

window.restoreAndroidBackup = function (json) {
  try {
    const backup = JSON.parse(json);
    const lists = ['moves', 'fixed', 'debts', 'categories'];
    const optionalLists = ['payables', 'receivables', 'incomeSources'];
    if (!backup || !lists.every(key => Array.isArray(backup[key]))
        || !optionalLists.every(key => !(key in backup) || Array.isArray(backup[key]))
        || !backup.categories.length || !backup.categories.every(value => typeof value === 'string')
        || !['COP', 'USD', 'EUR', 'MXN', 'PAB'].includes(backup.currency)) {
      throw new Error('Invalid backup');
    }
    if (!confirm('¿Reemplazar los datos de Mi Bolsillo con esta copia?')) return;
    const restored = {...defaults(), ...backup};
    localStorage.setItem(KEY, JSON.stringify(restored));
    data = restored;
    go('home');
  } catch {
    alert('No fue posible importar la copia de seguridad.');
  }
};

window.closeAndroidDialog = function () {
  const dialog = document.getElementById('modal');
  if (!dialog?.open) return false;
  if (pendingSharedImage) closeImagePreview();
  else dialog.close();
  return true;
};

document.getElementById('modal').addEventListener('close', () => {
  if (!pendingSharedUrl) return;
  URL.revokeObjectURL(pendingSharedUrl);
  pendingSharedImage = null;
  pendingSharedUrl = '';
});
