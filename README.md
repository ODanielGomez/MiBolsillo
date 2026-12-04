# Mi Bolsillo

Aplicación web estática para administrar ingresos, gastos, gastos fijos y deudas. Los datos se guardan en el navegador del dispositivo mediante almacenamiento local; no hay cuentas ni sincronización entre dispositivos. Guarda copias desde Ajustes.

## Publicar en GitHub Pages

1. Crea un repositorio en GitHub y carga el contenido de esta carpeta en la raíz, incluido `index.html` (no subas solamente el ZIP).
2. Abre Settings > Pages. En Build and deployment selecciona Deploy from a branch, la rama `main` y la carpeta `/ (root)`; guarda.
3. Espera el enlace de GitHub Pages e ingrésalo en Safari desde el iPhone. En Compartir selecciona «Agregar a pantalla de inicio».

La página y el código pueden ser públicos; no subas respaldos JSON ni información financiera al repositorio. Los datos del navegador pueden perderse si se borran los datos del sitio; no se sincronizan automáticamente con otro dispositivo. El cálculo de deudas es una estimación: aplica tasa efectiva mensual fija al saldo, sin seguros, comisiones ni compras nuevas. Los pagos registrados requieren indicar el abono real a capital del extracto.

Para probar localmente, ejecuta `python -m http.server 8000` en esta carpeta y abre http://localhost:8000.


## Cuentas por cobrar

La pestaña **Por cobrar** permite registrar personas que te deben dinero, sus abonos y el saldo pendiente. Los abonos son independientes: no se suman a Ingresos ni se crean como Movimientos. Cada abono o estado de cuenta puede copiarse, compartirse, enviarse por WhatsApp o prepararse para correo.

## Cuentas por pagar

La pestaña **Por pagar** sirve para deudas con personas: registra el total acordado, cada abono realizado y el saldo pendiente. Funciona de forma independiente, sin crear gastos ni movimientos. También genera comprobantes y estados de cuenta para compartir por WhatsApp o correo.
