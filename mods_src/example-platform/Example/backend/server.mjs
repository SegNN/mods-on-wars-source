import { player, account, device, revoke, launcherInfo, fp, skin } from "./accounts.mjs";
import http from "node:http";
import fs from "node:fs";
import { join, extname } from "node:path";
import { createHash, sign, timingSafeEqual } from "node:crypto";
import { fileURLToPath } from "node:url";
import { data, key, code, pub } from "./keys.mjs";
const root = fileURLToPath(new URL("../", import.meta.url));
// Recalculate only when the published package is replaced, even without a restart.
let packageStamp, packageHash;
function launcherVersion(){
  const path=join(root,"Example.exe");
  const st=fs.statSync(path,{bigint:true});
  const stamp=[st.ino,st.size,st.mtimeNs,st.ctimeNs].join("-");
  if(stamp!==packageStamp){
    packageHash=createHash("sha256").update(fs.readFileSync(path)).digest("hex");
    packageStamp=stamp;
  }
  return packageHash;
}
function macVersion(arch) {
  if (!["aarch64","x86_64"].includes(arch)) return null;
  try {
    const hash=fs.readFileSync(join(data,"macos-"+arch+".sha256"),"utf8").trim();
    return /^[0-9a-f]{64}$/.test(hash) ? hash : null;
  } catch { return null; }
}
function linuxVersion(arch) {
  if(arch!=="x86_64")return null;
  try {
    const hash=fs.readFileSync(join(data,"linux-x86_64.sha256"),"utf8").trim();
    return /^[0-9a-f]{64}$/.test(hash) ? hash : null;
  }catch{return null;}
}
const file = join(data, "project.json"),
  publicDir = join(root, "backend", "public");
const read = (f) => JSON.parse(fs.readFileSync(f, "utf8"));
const template = read(join(root, "backend/default.json"));
if (!fs.existsSync(file))
  fs.writeFileSync(file, JSON.stringify(template, null, 2), { flag: "wx" });
const privatePages = [
  "/account",
  "/account/purchases",
  "/account/coupons",
  "/account/settings",
  "/account/support",
];
const pages = [
  ...privatePages,
  "/login",
  "/register",
  "/",
  "/news",
  "/stats",
  "/rules",
  "/media",
  "/faq",
  "/start",
  "/status",
  "/agreement",
  "/privacy",
  "/shop",
  "/head",
];
const mime = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css",
  ".js": "text/javascript",
  ".webp": "image/webp",
  ".png": "image/png",
  ".woff2": "font/woff2",
  ".exe": "application/octet-stream",
  ".zip": "application/zip",
  ".dmg": "application/x-apple-diskimage",
  ".gz": "application/gzip",
};
function validate(s) {
  if (!s || typeof s !== "object") throw Error("Нет данных");
  for (const [k, v] of Object.entries(template)) {
    if (typeof s[k] !== typeof v || Array.isArray(v) !== Array.isArray(s[k]))
      throw Error("Неверное поле " + k);
  }
  if (
    !s.name.trim() ||
    s.name.length > 45 ||
    !/^[a-zA-Z0-9._-]*$/.test(s.server) ||
    !Number.isInteger(s.port) ||
    s.port < 1 ||
    s.port > 65535
  )
    throw Error("Проверьте имя, адрес и порт");
  if (
    ![s.capacity, s.online].every((v) => Number.isSafeInteger(v) && v >= 0) ||
    s.online > s.capacity
  )
    throw Error("Проверьте онлайн и число мест");
  if (!/^#[a-f0-9]{6}$/i.test(s.accent)) throw Error("Цвет должен быть в HEX");
  if (s.program!=="files.json" && (
    !/^[a-z0-9_. -]+(?:\/[a-z0-9_. -]+)*\.(jar|exe|mrpack)$/i.test(s.program) ||
    s.program.includes(".."))
  )
    throw Error("Укажите относительное имя клиента в ZIP");
  if (s.url || s.hash || s.manifest) {
    if (
      !s.url.startsWith("https://") ||
      !/^https:$/.test(new URL(s.url).protocol) ||
      ![s.hash, s.manifest].every((h) => /^[a-f0-9]{64}$/i.test(h))
    )
      throw Error("Укажите HTTPS URL и обе суммы SHA-256");
  }
  if (s.contact && !s.contact.startsWith("https://"))
    throw Error("Контакты должны начинаться с https://");
  for (const n of s.news)
    if (
      !Number.isSafeInteger(n.id) ||
      n.id <= 0 ||
      !n.title ||
      !["title", "date", "category", "content"].every(
        (k) => typeof n[k] === "string",
      )
    )
      throw Error("Проверьте новость");
  if (new Set(s.news.map((n) => n.id)).size !== s.news.length)
    throw Error("ID новостей должны различаться");
  for (const [list, fields] of [
    [s.faq, ["title", "content"]],
    [s.stats, ["name", "score"]],
    [s.media, ["title", "url"]],
  ]) {
    if (!list.every((r) => fields.every((k) => typeof r[k] === "string")))
      throw Error("Проверьте список");
  }
  if (s.media.some((m) => !m.url.startsWith("https://")))
    throw Error("Укажите HTTPS для медиа");
  if (
    !Array.isArray(s.socials) ||
    s.socials.length !== 4 ||
    s.socials.some(
      (url) => typeof url !== "string" || (url && !url.startsWith("https://")),
    )
  )
    throw Error("Нужны четыре HTTPS-ссылки или пустые строки");
  return {
    ...Object.fromEntries(Object.keys(template).map((k) => [k, s[k]])),
    socials: s.socials,
  };
}
function send(res, status, value) {
  res.writeHead(status, { "content-type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(value));
}
function asset(res, path) {
  if (!fs.existsSync(path))
    return send(res, 404, { error: "Файл не опубликован" });
  res.writeHead(200, {
    "content-type": mime[extname(path)] ?? "application/octet-stream",
    "content-length": fs.statSync(path).size,
  });
  fs.createReadStream(path)
    .on("error", () => res.destroy())
    .pipe(res);
}
function gameStatus(project) {
  const address=project.server ? project.server+":"+project.port : "";
  try {
    const s=read(join(data,"forge.json"));
    const age=Date.now()-s.checked;
    if (age>=0 && age<30000 && s.available===true &&
        [s.online,s.capacity].every(v=>Number.isSafeInteger(v)&&v>=0)) {
      return {address,stage:"Сервер работает",available:true,online:s.online,capacity:s.capacity,max:s.capacity,checked:s.checked};
    }
  } catch {}
  return {address,stage:"Сервер недоступен",available:false,online:0,capacity:0,max:0,checked:null};
}
function service(admin) {
  const port = (process.env.EXAMPLE_TEST ? 4970 : Number(process.env.EXAMPLE_PORT || 4870)) + Number(admin),
    host = (!admin && process.env.EXAMPLE_HOST) || "127.0.0.1:" + port;
  http
    .createServer(async (req, res) => {
      res.setHeader("X-Content-Type-Options", "nosniff");
      res.setHeader("Cache-Control", "no-store");
      res.setHeader("Referrer-Policy", "no-referrer");
      res.setHeader(
        "Content-Security-Policy",
        "default-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'; img-src 'self' data: blob: https:",
      );
      const path = req.url.split("?")[0];
      try {
        if (
          req.headers.host !== host &&
          (process.env.EXAMPLE_HOST || req.headers.host !== "localhost:" + port)
        )
          return send(res, 403, { error: "Host" });
        if(!admin && req.method==="GET" && /^\/api\/skins\/[a-zA-Z0-9_]{3,20}$/.test(path))
          return skin(req,res,path.split("/").pop(),send);
        if (!admin && path.startsWith("/api/game/")) return await fp.game(req,res,path,send);
        if (path === "/api/status" && req.method==="GET") return send(res,200,gameStatus(read(file)));
        if (!admin && path === "/api/launcher-version" && req.method==="GET")
          {
            const query=new URL(req.url,"http://localhost").searchParams;
            const hash=query.get("platform")==="linux" ? linuxVersion(query.get("arch")) : query.get("platform")==="macos" ? macVersion(query.get("arch")) : launcherVersion();
            return hash ? send(res,200,{sha256:hash}) : send(res,404,{error:"Сборка для этой платформы ещё не опубликована"});
          }
        if (!admin && (path==="/api/account/launcher-login" || path==="/api/device" ||
            path==="/api/build" || path.startsWith("/api/files/"))) {
          const build=req.headers["x-example-launcher"];
          if(!build || (build!==launcherVersion() && build!==macVersion("aarch64") && build!==macVersion("x86_64") && build!==linuxVersion("x86_64")))
            return send(res,426,{error:"Лаунчер устарел. Скачайте новую версию с сайта Example."});
        }
        if (!admin && path === "/api/device" && req.method==="GET") {
          const user = device(req);
          return user ? send(res,200,launcherInfo(user,req)) : send(res,401,{error:"Войдите заново"});
        }
        if (!admin && path === "/api/device/logout" && req.method==="POST") {
          revoke(req);
          return send(res,200,{ok:true});
        }
        if (!admin && path.startsWith("/api/files/") && req.method==="GET") {
          if (!device(req)) return send(res,401,{error:"Войдите в лаунчере"});
          const hashes=path.slice(11).split(",");
          if (hashes.length>48 || hashes.some(h=>!/^[a-f0-9]{64}$/.test(h)))
            return send(res,400,{error:"Неверный список файлов"});
          const files=hashes.map(h=>join(root,"blobs",h));
          const sizes=files.map(f=>fs.statSync(f).size);
          const total=sizes.reduce((a,b)=>a+b,0), range=req.headers.range;
          const start=range===undefined?0:Number(/^bytes=(\d+)-$/.exec(range)?.[1]);
          if(!Number.isSafeInteger(start) || (range!==undefined && start>=sizes[0])){
            res.writeHead(416,{"Content-Range":"bytes */"+total});
            return res.end();
          }
          res.writeHead(range?206:200,{"Content-Type":"application/octet-stream",
            "Content-Length":total-start,"Accept-Ranges":"bytes",
            ...(range?{"Content-Range":"bytes "+start+"-"+(total-1)+"/"+total}:{})});
          for (const [i,f] of files.entries()) {
            if (res.destroyed) return;
            for await (const chunk of fs.createReadStream(f,{start:i===0?start:0})) {
              if (res.destroyed) return;
              if (!res.write(chunk)) await new Promise(resolve=>{
                const done=()=>{res.off("close",done);res.off("drain",done);resolve();};
                res.once("drain",done);res.once("close",done);
              });
            }
          }
          return res.end();
        }
        if (!admin && path === "/api/build" && req.method==="GET") {
          if (!device(req)) return send(res,401,{error:"Войдите в лаунчере"});
          return asset(res,join(root,"pack.zip"));
        }
        const siteAdmin = !admin && ["/admin","/admin.js","/api/admin"].includes(path);
        if (siteAdmin || (!admin && path.startsWith("/api/staff/"))) {
          const user = player(req);
          if (!user && path === "/admin") {
            res.writeHead(303, { Location: "/login" });
            return res.end();
          }
          if (user?.is_admin !== 1)
            return send(res,403,{error:"Требуются права администратора"});
          if (path.startsWith("/api/staff/"))
            return await account(req,res,path,true,send,true);
          if (req.method==="GET" && path!=="/api/admin")
            return asset(res,join(publicDir,path==="/admin"?"admin.html":"admin.js"));
        }
        if (path.startsWith(admin ? "/api/staff/" : "/api/account/"))
          return await account(req, res, path, admin, send);
        if (privatePages.includes(path) && !player(req)) {
          res.writeHead(303, { Location: "/login" });
          return res.end();
        }
        if ((admin || siteAdmin) && path === "/api/admin") {
          const input = Buffer.from(req.headers["x-admin-code"] || ""),
            expected = Buffer.from(code);
          if (admin && (input.length !== expected.length || !timingSafeEqual(input, expected)))
            return send(res, 401, { error: "Неверный код администратора" });
          if (req.method === "GET")
            return send(res, 200, { socials: ["", "", "", ""], ...read(file) });
          if (
            req.method !== "PUT" ||
            req.headers.origin !== (siteAdmin && process.env.EXAMPLE_HOST ? "https://" : "http://") + req.headers.host ||
            req.headers["content-type"] !== "application/json"
          )
            return send(res, 403, { error: "Origin" });
          let body = "";
          req.setEncoding("utf8");
          for await (const part of req) {
            body += part;
            if (body.length > 500000)
              return send(res, 413, { error: "Слишком много данных" });
          }
          const stored=read(file);
          const clean = validate({...JSON.parse(body), online:stored.online, capacity:stored.capacity, stage:stored.stage});
          fs.writeFileSync(file + ".tmp", JSON.stringify(clean, null, 2));
          fs.renameSync(file + ".tmp", file);
          return send(res, 200, clean);
        }
        if (req.method !== "GET")
          return send(res, 405, { error: "Метод недоступен" });
        if (
          path === "/theme.css" ||
          path === "/style.css" ||
          path === (admin ? "/admin.js" : "/site.js")
        )
          return asset(res, join(publicDir, path.slice(1)));
        if (path.startsWith("/ui/") && /^\/ui\/[a-z0-9.-]+$/.test(path))
          return asset(res, join(publicDir, path.slice(1)));
        if (/^\/fonts\/[\w-]+\.woff2$/.test(path) || path === "/ui/logo.png")
          return asset(res, join(root, "launcher/assets", path.slice(1)));
        if (admin && path === "/")
          return asset(res, join(publicDir, "admin.html"));
        if (!admin) {
          if (pages.includes(path))
            return asset(res, join(publicDir, "index.html"));
          if(path==="/api/linux-builds"){
            return send(res,200,linuxVersion("x86_64") && fs.existsSync(join(root,"ExampleLaucnher-linux-x86_64.tar.gz")) ? ["x86_64"] : []);
          }
          if((path==="/ExampleLaucnher-linux-x86_64.tar.gz" || path==="/ExampleLaucnher-x86_64.AppImage" || path==="/ExampleLaucnher-x86_64.flatpak") && linuxVersion("x86_64")){
            res.setHeader("Content-Disposition",'attachment; filename="'+path.slice(1)+'"');
            res.setHeader("Content-Type",path.endsWith(".flatpak") ? "application/vnd.flatpak" : path.endsWith(".AppImage") ? "application/octet-stream" : "application/gzip");
            return asset(res,join(root,path.slice(1)));
          }
          if (path === "/api/mac-builds") {
            return send(res,200,["aarch64","x86_64"].filter(arch=>macVersion(arch) && fs.existsSync(join(root,"ExampleLaucnher-"+arch+".zip"))));
          }
          const macDownload=/^\/ExampleLaucnher-(aarch64|x86_64)\.(zip|dmg)$/.exec(path);
          if(macDownload && macVersion(macDownload[1])) {
            res.setHeader("Content-Disposition",'attachment; filename="'+path.slice(1)+'"');
            return asset(res,join(root,path.slice(1)));
          }
          if (path === "/Example.zip") {
            res.writeHead(302,{Location:"/ExampleLaucnher.exe"});
            return res.end();
          }
          if (path === "/ExampleLaucnher.exe" || path === "/Example.exe") {
            res.setHeader("Content-Disposition",'attachment; filename="ExampleLaucnher.exe"');
            return asset(res,join(root,"Example.exe"));
          }
          if (/^\/components\/[a-f0-9]{64}\.exe$/.test(path)) {
            const fileName=path.slice("/components/".length);
            const location=join(root,"components",fileName);
            if (!process.env.EXAMPLE_HOST && !fs.existsSync(location))
              return asset(res,join(root,"dist/GameSetup.exe"));
            return asset(res,location);
          }
          const project = read(file);
          if (path === "/api/site") return send(res, 200, {...project,...gameStatus(project), url:"", hash:"",manifest:"", accountsEnabled:true});
          if (path === "/api/news")
            return send(res, 200, { success: true, news: project.news.map(n=>({...n,text:n.content})) });
          if (path === "/api/launcher") {
            const {
              name,
              version,
              loader,
              server,
              port,
              program,
              url,
              hash,
              manifest,
              accent,
            } = project;
            const payload = JSON.stringify({
              name,
              version,
              loader,
              server,
              port,
              program,
              url,
              hash,
              manifest,
              accent,
              expires: Math.floor(Date.now() / 1000) + 86400,
            });
            return send(res, 200, {
              payload,
              signature: sign(null, Buffer.from(payload), key).toString("hex"),
            });
          }
        }
        send(res, 404, { error: "Страница не найдена" });
      } catch (e) {
        if (!res.headersSent)
          send(res, 400, { error: admin ? e.message : "Ошибка сервера" });
        else res.destroy();
      }
    })
    .listen(port, !admin && process.env.EXAMPLE_HOST ? "0.0.0.0" : "127.0.0.1", () => console.log("http://" + host));
}
if (
  pub !== fs.readFileSync(join(root, "launcher/public-key.txt"), "utf8").trim()
)
  throw Error("Пересоберите клиент с открытым ключом этого сервера");
service(false);
service(true);
