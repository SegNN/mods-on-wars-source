import { wallet } from "./wallet.mjs";
import { randomUUID } from "node:crypto";
import { DatabaseSync } from "node:sqlite";
import { randomBytes, scrypt, timingSafeEqual, createHash } from "node:crypto";
import { promisify } from "node:util";
import { join } from "node:path";
import fs from "node:fs";
import { sign } from "node:crypto";
import { data, code, key as signingKey } from "./keys.mjs";
const mailPrefix = process.env.EXAMPLE_TEST ? "testing-mail-" : "mail-";
const db = new DatabaseSync(
  join(data, process.env.EXAMPLE_TEST ? "testing.sqlite" : "accounts.sqlite"),
);
db.exec(`
PRAGMA journal_mode=WAL;
CREATE TABLE IF NOT EXISTS skins(uid INTEGER PRIMARY KEY,model TEXT,pixels BLOB,etag TEXT);
CREATE TABLE IF NOT EXISTS devices(session TEXT PRIMARY KEY,pin TEXT UNIQUE,until INTEGER,token TEXT UNIQUE);
CREATE TABLE IF NOT EXISTS players(id INTEGER PRIMARY KEY,name TEXT UNIQUE COLLATE NOCASE,email TEXT UNIQUE COLLATE NOCASE,secret TEXT,coins INTEGER DEFAULT 0,face TEXT,verified INTEGER DEFAULT 0,kills INTEGER DEFAULT 0,deaths INTEGER DEFAULT 0,minutes INTEGER DEFAULT 0);
CREATE TABLE IF NOT EXISTS sessions(hash TEXT PRIMARY KEY,uid INTEGER,expires INTEGER);
CREATE TABLE IF NOT EXISTS orders(id INTEGER PRIMARY KEY,uid INTEGER,title TEXT,cost INTEGER,created INTEGER,UNIQUE(uid,title));
CREATE TABLE IF NOT EXISTS coupons(id INTEGER PRIMARY KEY,uid INTEGER,amount INTEGER,used INTEGER DEFAULT 0);
CREATE TABLE IF NOT EXISTS tickets(id INTEGER PRIMARY KEY,uid INTEGER,category TEXT,title TEXT,status TEXT,created INTEGER);
CREATE TABLE IF NOT EXISTS messages(id INTEGER PRIMARY KEY,ticket INTEGER,staff INTEGER,body TEXT,file TEXT,created INTEGER);
CREATE TABLE IF NOT EXISTS recovery(uid INTEGER PRIMARY KEY,hash TEXT,expires INTEGER);
CREATE TABLE IF NOT EXISTS mail(uid INTEGER PRIMARY KEY,hash TEXT,expires INTEGER);
`);
if (!db.prepare("PRAGMA table_info(players)").all().some(c=>c.name==="is_admin"))
  db.exec("ALTER TABLE players ADD COLUMN is_admin INTEGER NOT NULL DEFAULT 0 CHECK(is_admin IN (0,1))");
export const fp=wallet(db,data);
const run = (q, ...a) => db.prepare(q).run(...a),
  one = (q, ...a) => db.prepare(q).get(...a),
  all = (q, ...a) => db.prepare(q).all(...a);
const random = () => randomBytes(32).toString("hex"),
  hash = (x) => createHash("sha256").update(x).digest("hex");
async function secret(p, s = random()) {
  return s + ":" + (await promisify(scrypt)(p, s, 64)).toString("hex");
}
async function matches(p, v) {
  return timingSafeEqual(
    Buffer.from(await secret(p, v.split(":")[0])),
    Buffer.from(v),
  );
}
const products = { Проходка: 100, GOLD: 220, "Место на сервере": 50 };
if (!process.env.EXAMPLE_HOST && !one("SELECT id FROM players LIMIT 1")) {
  const pw = random().slice(0, 20);
  if (!process.env.EXAMPLE_TEST)
    fs.writeFileSync(join(data, "demo.txt"), "Pilot\n" + pw, { mode: 0o600 });
  const encoded = await secret(pw);
  db.exec("BEGIN");
  run(
    "INSERT INTO players(id,name,email,secret,coins,face,verified,kills,deaths,minutes) VALUES(1,'Pilot','pilot@example.invalid',?,780,NULL,0,42,14,325)",
    encoded,
  );
  run("INSERT INTO orders VALUES(NULL,1,'GOLD',220,?)", Date.now());
  run("INSERT INTO coupons VALUES(NULL,1,80,0),(NULL,1,15,1)");
  for (const [i, t, status] of [
    [1, "Как установить сборку?", "Ждёт ответа"],
    [2, "Где скачать архив?", "Закрыто"],
  ]) {
    run(
      "INSERT INTO tickets VALUES(?,1,'Лаунчер и игра',?,?,?)",
      i,
      t,
      status,
      Date.now(),
    );
    run("INSERT INTO messages VALUES(NULL,?,0,?,NULL,?)", i, t, Date.now());
  }
  run(
    "INSERT INTO messages VALUES(NULL,2,1,'Нажмите «Скачать лаунчер» на главной странице.',NULL,?)",
    Date.now(),
  );
  db.exec("COMMIT");
}
const limits = new Map();
function check(ok, msg = "Проверьте данные", status = 400) {
  if (!ok) throw Object.assign(Error(msg), { status });
}
const str = (v, min = 1, max = 120) => {
  check(typeof v === "string" && v.trim().length >= min && v.length <= max);
  return v.trim();
};
const email = (v) => {
  v = str(v, 5, 254).toLowerCase();
  check(/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v), "Проверьте почту");
  return v;
};
function password(v) {
  check(
    typeof v === "string" && v.trim().length >= 10 && v.length <= 128,
    "Пароль от 10 до 128 символов",
  );
  return v;
}
function digest(req) {
  return hash(
    req.headers.cookie?.match(/(?:^|; *)example_sid=([a-f0-9]{64})/)?.[1] || "",
  );
}
function deviceRow(req) {
  const token = req.headers.authorization?.match(/^Bearer ([0-9a-f]{64})$/)?.[1];
  if (!token) return;
  return one("SELECT name,session,expires FROM devices JOIN sessions ON sessions.hash=devices.session JOIN players ON players.id=sessions.uid WHERE devices.token=? AND devices.until=sessions.expires AND sessions.expires>?", hash(token), Date.now());
}
export function device(req) {
  const row=deviceRow(req);
  if (!row) return;
  return {name:row.name,expires:row.expires};
}
export function launcherInfo(user,req) {
  const file=join(data,"github.json");
  if(!fs.existsSync(file)) return user;
  const backup=JSON.parse(fs.readFileSync(file,"utf8"));
  const payload=JSON.stringify({kind:"example-download",launcher:req.headers["x-example-launcher"],name:user.name,backup,
    expires:Math.min(user.expires,Date.now()+86400000)});
  const signature=sign(null,Buffer.from(payload),signingKey).toString("hex");
  return {...user,backup,ticket:{payload,signature}};
}
export function revoke(req) {
  const row=deviceRow(req);
  if(row){
    run("DELETE FROM sessions WHERE hash=?",row.session);
    run("DELETE FROM devices WHERE session=?",row.session);
  }
}
export function skin(req,res,name,send){
  const row=one("SELECT model,pixels,etag FROM skins JOIN players ON uid=players.id WHERE name=?",name);
  if(!row)return send(res,404,{error:"Нет скина"});
  res.setHeader("ETag",row.etag);
  if(req.headers["if-none-match"]===row.etag){res.writeHead(304);return res.end();}
  res.writeHead(200,{"Content-Type":"application/octet-stream","Content-Length":16384,"X-Skin-Model":row.model});
  res.end(row.pixels);
}
export function player(req) {
  return one(
    "SELECT players.* FROM sessions JOIN players ON uid=players.id WHERE hash=? AND expires>?",
    digest(req),
    Date.now(),
  );
}
function tickets(uid) {
  return all(
    "SELECT * FROM tickets " + (uid ? "WHERE uid=? " : "") + "ORDER BY id DESC",
    ...(uid ? [uid] : []),
  ).map((t) => ({
    ...t,
    messages: all(
      "SELECT id,staff,body,created,file IS NOT NULL AS attached FROM messages WHERE ticket=? ORDER BY id",
      t.id,
    ),
  }));
}
export async function account(req, res, path, admin, send, viaSite=false) {
  const answer = (v) => send(res, 200, v),
    a = path.split("/").pop(),
    post = req.method === "POST";
  try {
    check(post || req.method === "GET", "Метод", 405);
    if (admin && !viaSite)
      check(req.headers["x-admin-code"] === code, "Требуется доступ", 401);
    let b = {};
    if (post) {
      check(
        req.headers.origin === (((!admin || viaSite) && process.env.EXAMPLE_HOST ? "https://" : "http://") + req.headers.host) &&
          /^application\/json(?:;\s*charset=utf-8)?$/i.test(req.headers["content-type"] || ""),
        "Источник",
        403,
      );
      let body = "";
      req.setEncoding("utf8");
      for await (const part of req) {
        body += part;
        check(body.length < 7200000, "До 5 МБ", 413);
      }
      b = JSON.parse(body);
    }
    const u = player(req),
      id = u?.id;
    if (!post && a === "me")
      return answer(u ? { name: u.name, coins: u.coins, face: u.face } : null);
    function login(uid) {
      const sid = random(),
        age = b.remember ? 2592000 : 43200;
      run(
        "DELETE FROM sessions WHERE expires<=? OR hash=?",
        Date.now(),
        digest(req),
      );
      run(
        "INSERT INTO sessions VALUES(?,?,?)",
        hash(sid),
        uid,
        Date.now() + age * 1000,
      );
      res.setHeader(
        "Set-Cookie",
        "example_sid=" +
          sid +
          "; HttpOnly; SameSite=Strict; Path=/" + (process.env.EXAMPLE_HOST ? "; Secure" : "") +
          (b.remember ? "; Max-Age=" + age : ""),
      );
      return answer({ ok: true });
    }
    if (
      post &&
      !admin &&
      [
        "register",
        "login", "launcher-login",
        "password",
        "email",
        "verify",
        "recover",
        "reset",
        "send",
      ].includes(a)
    ) {
      const key = (process.env.EXAMPLE_HOST && req.headers["x-real-ip"]) || req.socket.remoteAddress,
        now = Date.now();
      const hits = (limits.get(key) || []).filter((t) => t > now - 60000);
      check(hits.length < 30, "Повторите через минуту", 429);
      limits.set(key, [...hits, now]);
      if (a === "recover") {
        const mail = email(b.email),
          row = one(
            "SELECT id FROM players WHERE email=? AND verified=1",
            mail,
          );
        if (row) {
          const pin = random().slice(0, 20);
          fs.writeFileSync(
            join(data, mailPrefix + "reset-" + row.id + ".txt"),
            mail + "\n" + pin,
            { mode: 0o600 },
          );
          run(
            "INSERT OR REPLACE INTO recovery VALUES(?,?,?)",
            row.id,
            hash(pin),
            Date.now() + 900000,
          );
        }
        return answer({ ok: true });
      }
      if (a === "reset") {
        const mail = email(b.email),
          pin = hash(str(b.pin)),
          row = one(
            "SELECT id FROM players WHERE email=? AND verified=1",
            mail,
          );
        const pw = await secret(password(b.password));
        check(
          row &&
            run(
              "DELETE FROM recovery WHERE uid=? AND hash=? AND expires>?",
              row.id,
              pin,
              Date.now(),
            ).changes,
          "Код неверен или истёк",
        );
        run("UPDATE players SET secret=? WHERE id=?", pw, row.id);
        run("DELETE FROM sessions WHERE uid=?", row.id);
        return answer({ ok: true });
      }
      if (a === "register") {
        const name = str(b.name, 3, 20);
        check(/^[a-zA-Z0-9_]+$/.test(name), "Используйте латиницу, цифры и _");
        const mail = email(b.email),
          pw = await secret(password(b.password));
        const r = run(
          "INSERT OR IGNORE INTO players(name,email,secret) VALUES(?,?,?)",
          name,
          mail,
          pw,
        );
        check(r.changes, "Ник или почта уже заняты", 409);
        return login(r.lastInsertRowid);
      }
      if (a === "login" || a === "launcher-login") {
        const name = str(b.name, 1, 254),
          row = one(
            "SELECT * FROM players WHERE name=? OR email=?",
            name,
            name,
          );
        check(
          row &&
            (await matches(password(b.password), row.secret)) &&
            one(
              "SELECT id FROM players WHERE id=? AND secret=?",
              row.id,
              row.secret,
            ),
          "Неверные данные входа",
          401,
        );
        if (a === "launcher-login") {
          const token=random(), session=hash(random()), now=Date.now();
          const expires=now+(b.remember===true?14*86400:43200)*1000;
          run("DELETE FROM sessions WHERE expires<=?",now);
          run("DELETE FROM devices WHERE session NOT IN (SELECT hash FROM sessions)");
          run("INSERT INTO sessions VALUES(?,?,?)", session,row.id,expires);
          run("INSERT INTO devices(session,token,until) VALUES(?,?,?)",session,hash(token),expires);
          return answer(launcherInfo({name:row.name,token,expires},req));
        }
        return login(row.id);
      }
    }
    check(id || admin, "Войдите в Example", 401);
    if (!admin && a==="skin") {
      if(!post){
        const row=one("SELECT model,pixels FROM skins WHERE uid=?",id);
        return answer(row?{model:row.model,pixels:Buffer.from(row.pixels).toString("base64")}:null);
      }
      if(b.reset===true)run("DELETE FROM skins WHERE uid=?",id);
      else {
        check(["default","slim"].includes(b.model)&&typeof b.pixels==="string"&&b.pixels.length===21848,"Нужен скин PNG 64×64");
        const pixels=Buffer.from(b.pixels,"base64");
        check(pixels.length===16384&&pixels.toString("base64")===b.pixels,"Повреждён скин");
        for(const [x,y,w,h] of [[0,0,32,16],[0,16,64,16],[16,48,32,16]])
          for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)pixels[(j*64+i)*4+3]=255;
        run("INSERT OR REPLACE INTO skins VALUES(?,?,?,?)",id,b.model,pixels,'"'+hash(b.model+b.pixels)+'"');
      }
      return answer({ok:true});
    }
    if (!post) {
      if (a === "file") {
        const m = one(
          "SELECT file FROM messages JOIN tickets ON tickets.id=ticket WHERE messages.id=? AND (uid=? OR ?)",
          Number(new URL(req.url, "http://localhost").searchParams.get("id")),
          id || 0,
          +admin,
        );
        check(m?.file, "Нет вложения", 404);
        const [type, payload] = m.file.split(",");
        res.writeHead(200, {
          "Content-Type": type.slice(5, -7),
          "Content-Disposition":
            'attachment; filename="example.' +
            type.split("/")[1].split(";")[0] +
            '"',
        });
        return res.end(Buffer.from(payload, "base64"));
      }
      if (admin && a==="balance") {
        const name = new URL(req.url,"http://localhost").searchParams.get("name");
        const row = one("SELECT name,coins FROM players WHERE name=?",str(name,3,20));
        check(row,"Игрок не найден",404);
        return answer(row);
      }
      if (admin) return answer(tickets());
      if (a === "support") return answer(tickets(id));
      if (a === "purchases")
        return answer(
          all("SELECT * FROM orders WHERE uid=? ORDER BY id DESC", id),
        );
      if (a === "coupons")
        return answer(all("SELECT * FROM coupons WHERE uid=?", id));
      if (a === "settings")
        return answer({ email: u.email, verified: u.verified });
      if (a === "profile") {
        const { secret, email, ...safe } = u;
        return answer({
          ...safe,
          products,
          owned: all("SELECT title FROM orders WHERE uid=?", id).map(
            (x) => x.title,
          ),
        });
      }
      check(false, "Не найдено", 404);
    }
    if (admin) check(["reply", "close", "credit"].includes(a), "Метод", 405);
    if (a === "logout") {
      run("DELETE FROM sessions WHERE hash=?", digest(req));
      res.setHeader(
        "Set-Cookie",
        "example_sid=; Max-Age=0; Path=/; HttpOnly; SameSite=Strict",
      );
    } else if (a === "credit" && admin) {
      check(
        Number.isSafeInteger(b.amount) && b.amount > 0 && b.amount <= 100000,
      );
      const [status,result]=fp.update(b.opId??randomUUID(),str(b.name),b.amount,"admin:"+String(id||"local"),"admin");
      return send(res,status,result);
    } else if (a === "password" || a === "email") {
      check(
        await matches(password(b.current), u.secret),
        "Проверьте действующий пароль",
      );
      if (a === "password") {
        const pw = await secret(password(b.password));
        check(
          run(
            "UPDATE players SET secret=? WHERE id=? AND secret=?",
            pw,
            id,
            u.secret,
          ).changes,
        );
        run("DELETE FROM recovery WHERE uid=?", id);
        run("DELETE FROM sessions WHERE uid=?", id);
        return login(id);
      }
      check(
        run(
          "UPDATE OR IGNORE players SET email=?,verified=0 WHERE id=? AND secret=?",
          email(b.email),
          id,
          u.secret,
        ).changes,
        "Почта занята",
      );
      run("DELETE FROM recovery WHERE uid=?", id);
      run("DELETE FROM mail WHERE uid=?", id);
    } else if (a === "send") {
      const pin = random().slice(0, 12);
      fs.writeFileSync(
        join(data, mailPrefix + id + ".txt"),
        u.email + "\n" + pin,
        { mode: 0o600 },
      );
      run(
        "INSERT OR REPLACE INTO mail VALUES(?,?,?)",
        id,
        hash(pin),
        Date.now() + 900000,
      );
      return answer({ file: mailPrefix + id + ".txt" });
    } else if (a === "verify") {
      check(
        run(
          "DELETE FROM mail WHERE uid=? AND hash=? AND expires>?",
          id,
          hash(str(b.pin)),
          Date.now(),
        ).changes,
        "Код неверен или истёк",
      );
      run("UPDATE players SET verified=1 WHERE id=?", id);
    } else if (a === "face") {
      check(/^[0-8]{64}$/.test(str(b.face)));
      run("UPDATE players SET face=? WHERE id=?", b.face, id);
    } else if (a === "buy" || a === "redeem") {
      db.exec("BEGIN IMMEDIATE");
      try {
        if (a === "buy") {
          check(
            Object.hasOwn(products, b.title) && typeof b.title === "string",
          );
          const price = products[b.title];
          check(
            run(
              "UPDATE players SET coins=coins-? WHERE id=? AND coins>=?",
              price,
              id,
              price,
            ).changes,
            "Недостаточно монет",
          );
          check(
            run(
              "INSERT OR IGNORE INTO orders VALUES(NULL,?,?,?,?)",
              id,
              b.title,
              price,
              Date.now(),
            ).changes,
            "Уже приобретено",
          );
          run(
            "INSERT INTO coupons VALUES(NULL,?,?,0)",
            id,
            Math.floor(price / 10),
          );
        } else {
          const c = one(
            "SELECT amount FROM coupons WHERE id=? AND uid=? AND used=0",
            b.id,
            id,
          );
          check(c, "Купон недоступен");
          run("UPDATE coupons SET used=1 WHERE id=?", b.id);
          run("UPDATE players SET coins=coins+? WHERE id=?", c.amount, id);
        }
        db.exec("COMMIT");
      } catch (e) {
        db.exec("ROLLBACK");
        throw e;
      }
    } else if (["support", "reply", "close"].includes(a)) {
      let ticket = b.id;
      if (a !== "support")
        check(
          one(
            "SELECT id FROM tickets WHERE id=? AND (uid=? OR ?) AND status!='Закрыто'",
            ticket,
            id || 0,
            +admin,
          ),
          "Обращение недоступно",
        );
      if (a === "close")
        run("UPDATE tickets SET status='Закрыто' WHERE id=?", ticket);
      else {
        const msg = str(b.body, 3, 4000),
          file = b.file || null;
        if (file)
          check(
            typeof file === "string" &&
              file.length < 6990600 &&
              /^data:(image\/(png|jpeg|webp)|video\/mp4);base64,[A-Za-z0-9+/]+=*$/.test(
                file,
              ),
            "PNG, JPEG, WebP или MP4 до 5 МБ",
          );
        if (a === "support")
          ticket = run(
            "INSERT INTO tickets VALUES(NULL,?,?,?,'Ждёт ответа',?)",
            id,
            str(b.category),
            str(b.title, 3),
            Date.now(),
          ).lastInsertRowid;
        run(
          "INSERT INTO messages VALUES(NULL,?,?,?,?,?)",
          ticket,
          +admin,
          msg,
          file,
          Date.now(),
        );
        run(
          "UPDATE tickets SET status=? WHERE id=?",
          admin ? "Есть ответ" : "Ждёт ответа",
          ticket,
        );
      }
    } else check(false, "Не найдено", 404);
    answer({ ok: true });
  } catch (e) {
    send(res, e.status || 400, {
      error: e.status ? e.message : "Не удалось обработать запрос",
    });
  }
}
