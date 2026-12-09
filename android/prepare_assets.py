from pathlib import Path
import os
import re
import shutil

source = Path(os.environ.get('MIBOLSILLO_WEB_ROOT', '.'))
android = Path(__file__).resolve().parent
target = android / 'build/assets'
(target / 'assets').mkdir(parents=True, exist_ok=True)
shutil.copyfile(android / 'web/android.js', target / 'android.js')
for name in ('style.css', 'sidebar-icon.css', 'account-form-fix.js', 'manifest.webmanifest',
             'assets/wallet-icon.png', 'assets/wallet-welcome.png'):
    shutil.copyfile(source / name, target / name)

html = (source / 'index.html').read_text()
html = html.replace('</body>', '<script src="android.js"></script></body>')
(target / 'index.html').write_text(html)

app = (source / 'app.js').read_text()
app = app[:app.index('\nconst firebaseConfig=')]
app = re.sub(r'^var cloudStatus=.*\n', '', app, count=1, flags=re.M)
app = app.replace('queueCloudSave()', '')
app = app.replace("status.setAttribute('aria-label','Estado de sincronización; abrir ajustes')",
                  "status.setAttribute('aria-label','Almacenamiento local; abrir ajustes')")
app = app.replace('updateCloudIndicator()', 'updateStorageIndicator()')
start = app.index("${section('Sincronización',")
end = app.index('</div><div class="card">', app.index('Conserva una copia de seguridad.', start))
app = app[:start] + """${section('Versión web','Inicia sesión con Google desde el navegador')}
<p class="muted">Los datos de esta app se guardan en el teléfono. Para moverlos entre la app y la web, usa una copia de seguridad.</p>
<div class="actions" style="margin-top:16px"><a class="secondary" style="padding:10px 14px;border-radius:10px;text-decoration:none" href="https://odanielgomez.github.io/MiBolsillo/">Abrir versión web</a></div>""" + app[end:]
app = app.replace('Tus datos se guardan en este navegador', 'Tus datos se guardan en este teléfono')
app = app.replace('todos los datos actuales de ese navegador', 'todos los datos actuales de la app')
app = app.replace("""onclick="document.getElementById('import').click()" """.rstrip(),
                  'onclick="AndroidFiles.openBackup()"')
app = app.replace('<input hidden id="import" type="file" accept="application/json" onchange="importData(event)">', '')
app = "\n".join(line for line in app.splitlines() if not line.startswith("function exportData()"))

app += """
function updateStorageIndicator() {
  const status = document.getElementById('cloud-indicator');
  if (!status) return;
  status.textContent = 'Guardado en el teléfono';
  status.title = 'Almacenamiento local';
}
"""
(target / 'app.js').write_text(app)
