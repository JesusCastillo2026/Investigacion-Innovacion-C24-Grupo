const { chromium } = require('playwright-core');
const path = require('node:path');
const http = require('node:http');
const os = require('node:os');
const url = 'https://wokwi.com/projects/478264195609475073';
let page, context, busy = false, message = 'Listo para iniciar';
const PORT = 18765;
const esIpv4Privada = (ip) => {
  const [a, b] = ip.split('.').map(Number);
  return a === 10 || (a === 172 && b >= 16 && b <= 31) || (a === 192 && b === 168);
};
const direccionesLan = [...new Set(Object.values(os.networkInterfaces()).flat()
  .filter(info => info && info.family === 'IPv4' && !info.internal && esIpv4Privada(info.address))
  .map(info => info.address))];
const hostsPermitidos = new Set(['127.0.0.1:18765', 'localhost:18765', ...direccionesLan.map(ip => `${ip}:18765`)]);
async function running() {
  return !!page && !page.isClosed() && await page.getByRole('button', {name:'Stop the simulation', exact:true}).isVisible();
}
async function start() {
  if (!context) {
    context = await chromium.launchPersistentContext(path.join(process.env.LOCALAPPDATA,'Wokwi','Brave-VigiAire'), {
      executablePath:path.join(process.env.ProgramFiles,'BraveSoftware/Brave-Browser/Application/brave.exe'),
      viewport:null, headless:false, args:['--disable-background-timer-throttling','--disable-renderer-backgrounding','--disable-backgrounding-occluded-windows','--disable-features=CalculateNativeWinOcclusion']
    });
    context.on('close', () => {context = null; page = null;});
  }
  page = context.pages().find(p => p.url() === url) || context.pages()[0] || await context.newPage();
  if (page.url() !== url) await page.goto(url, {waitUntil:'domcontentloaded'});
  if (!await running()) {
    await page.locator('.monaco-editor').first().click();
    await page.keyboard.press('F1');
    await page.keyboard.type('Upload Firmware');
    const command = page.getByText(/Upload Firmware and Start Simulation/i).last();
    const [chooser] = await Promise.all([page.waitForEvent('filechooser'), command.click()]);
    await chooser.setFiles(path.join(__dirname, '../.pio/build/esp32dev/firmware.bin'));
  }
  await page.getByRole('button',{name:'Stop the simulation',exact:true}).waitFor({timeout:600_000});
}
const servers = [];
for (const host of ['127.0.0.1', ...direccionesLan]) {
  const server = http.createServer(async (req,res) => {
    function reply(code, data) {res.writeHead(code,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'});res.end(JSON.stringify(data));}
    if (req.headers.origin || !hostsPermitidos.has(req.headers.host)) return reply(403,{message:'Acceso local no permitido'});
    try {
      if(req.method==='POST' && req.url==='/start') {
        if(!busy && !await running()) {
          busy=true; message='Iniciando Wokwi en la laptop';
          start().then(()=>{message='Simulación visible en la laptop';}).catch(e=>{message=`Error al iniciar Wokwi: ${e.message}`; console.error(e);}).finally(()=>{busy=false;});
        }
      } else if(req.method==='POST' && req.url==='/stop' && !busy) {
        if(await running()) await page.getByRole('button',{name:'Stop the simulation',exact:true}).click();
      } else if(req.method!=='GET' || req.url!=='/status') return reply(404,{message:'Ruta no encontrada'});
      reply(200,{running:await running(),starting:busy,message,addresses:direccionesLan});
    } catch(e) {reply(503,{message:e.message});}
  });
  server.on('error', e => console.error(`No se pudo abrir el puente en ${host}:${PORT}: ${e.message}`));
  server.listen(PORT,host,()=>console.log(`Puente listo: http://${host}:${PORT}`));
  servers.push(server);
}
