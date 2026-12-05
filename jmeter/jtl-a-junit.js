// Convierte los resultados de JMeter (.jtl en CSV) a JUnit XML para que Azure DevOps muestre
// cada peticion en la pestana "Tests" del pipeline.
// Uso: node jmeter/jtl-a-junit.js <carpeta-con-los-.jtl> <archivo-salida.xml>
const fs = require('fs');
const path = require('path');

const [carpeta, salida] = process.argv.slice(2);
if (!carpeta || !salida) {
  console.error('Uso: node jtl-a-junit.js <carpeta-con-los-.jtl> <archivo-salida.xml>');
  process.exit(2);
}

// Separa una linea CSV respetando los valores entre comillas.
function separarCsv(linea) {
  const campos = [];
  let actual = '';
  let enComillas = false;
  for (let i = 0; i < linea.length; i++) {
    const c = linea[i];
    if (enComillas) {
      if (c === '"' && linea[i + 1] === '"') { actual += '"'; i++; }
      else if (c === '"') enComillas = false;
      else actual += c;
    } else if (c === '"') enComillas = true;
    else if (c === ',') { campos.push(actual); actual = ''; }
    else actual += c;
  }
  campos.push(actual);
  return campos;
}

const xml = (s) => String(s ?? '')
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;').replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '');

const suites = [];
for (const archivo of fs.readdirSync(carpeta).filter((f) => f.endsWith('.jtl')).sort()) {
  const lineas = fs.readFileSync(path.join(carpeta, archivo), 'utf8').split(/\r?\n/).filter(Boolean);
  if (lineas.length === 0) continue;
  const cabecera = separarCsv(lineas[0]);
  const col = (nombre) => cabecera.indexOf(nombre);
  const casos = lineas.slice(1).map(separarCsv).map((f) => ({
    nombre: f[col('label')],
    segundos: (Number(f[col('elapsed')]) || 0) / 1000,
    exito: f[col('success')] === 'true',
    codigo: f[col('responseCode')],
    mensaje: f[col('failureMessage')] || f[col('responseMessage')],
    url: f[col('URL')],
  }));
  suites.push({ nombre: path.basename(archivo, '.jtl'), casos });
}

let total = 0;
let fallos = 0;
const cuerpo = suites.map((s) => {
  const fallidos = s.casos.filter((c) => !c.exito).length;
  const tiempo = s.casos.reduce((a, c) => a + c.segundos, 0);
  total += s.casos.length;
  fallos += fallidos;
  const casos = s.casos.map((c, i) => {
    const nombre = `${String(i + 1).padStart(2, '0')} ${c.nombre}`;
    const fallo = c.exito ? '' : `\n      <failure message="${xml(c.mensaje)}">Codigo HTTP: ${xml(c.codigo)}\nURL: ${xml(c.url)}\n${xml(c.mensaje)}</failure>\n    `;
    return `    <testcase classname="jmeter.${xml(s.nombre)}" name="${xml(nombre)}" time="${c.segundos.toFixed(3)}">${fallo}</testcase>`;
  }).join('\n');
  return `  <testsuite name="${xml(s.nombre)}" tests="${s.casos.length}" failures="${fallidos}" errors="0" time="${tiempo.toFixed(3)}">\n${casos}\n  </testsuite>`;
}).join('\n');

fs.writeFileSync(salida, `<?xml version="1.0" encoding="UTF-8"?>\n<testsuites name="JMeter" tests="${total}" failures="${fallos}">\n${cuerpo}\n</testsuites>\n`, 'utf8');
console.log(`${suites.length} planes, ${total} peticiones, ${fallos} fallidas -> ${salida}`);
