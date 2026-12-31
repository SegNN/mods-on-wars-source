import { timingSafeEqual } from "node:crypto";
import { readFileSync, existsSync } from "node:fs";
import { join } from "node:path";

const validName = n => typeof n==="string" && /^[A-Za-z0-9_]{3,20}$/.test(n);
const validId = id => typeof id==="string" && /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(id);
const limit=2147483647;
export function wallet(db,data) {
  db.exec(`CREATE TABLE IF NOT EXISTS fp_operations(
    op TEXT PRIMARY KEY, uid INTEGER NOT NULL, delta INTEGER NOT NULL,
    reason TEXT NOT NULL, result INTEGER NOT NULL, created INTEGER NOT NULL);
    CREATE INDEX IF NOT EXISTS fp_history ON fp_operations(uid,created);`);
  const file=join(data,"game-secret.txt");
  const key=existsSync(file)?readFileSync(file,"utf8").trim():"";
  const player=db.prepare("SELECT id,name,coins FROM players WHERE name=? COLLATE NOCASE");
  const previous=db.prepare("SELECT uid,delta,result FROM fp_operations WHERE op=?");
  const apply=db.prepare("UPDATE players SET coins=coins+? WHERE id=? AND coins+? BETWEEN 0 AND 2147483647 RETURNING coins");
  const record=db.prepare("INSERT INTO fp_operations VALUES(?,?,?,?,?,?)");

  function update(opId,nickname,coins,reason,origin) {
    if(!validId(opId)||!validName(nickname)||!Number.isSafeInteger(coins)||Math.abs(coins)>limit)
      return [422,{error:"Некорректная операция FP"}];
    const op=origin+"-"+opId.toLowerCase();
    db.exec("BEGIN IMMEDIATE");
    try {
      const row=player.get(nickname);
      const old=previous.get(op);
      if(!row) return [404,{error:"Игрок не найден"}];
      if(old) {
        if(old.uid!==row.id || old.delta!==coins) return [409,{error:"Конфликт операции"}];
        return [200,{success:true,duplicate:true,coins:row.coins}];
      }
      const result=apply.get(coins,row.id,coins);
      if(!result) return [409,{error:"Недостаточно FP или превышен лимит"}];
      record.run(op,row.id,coins,String(reason||origin).slice(0,120),result.coins,Date.now());
      db.exec("COMMIT");
      return [200,{success:true,coins:result.coins}];
    } finally {
      if(db.isTransaction) db.exec("ROLLBACK");
    }
  }

  async function game(req,res,path,send) {
    const reply=(status,v)=>send(res,status,v);
    const auth=req.headers["x-game-server-secret"];
    if(!/^[a-f0-9]{64}$/.test(key)||typeof auth!=="string"||!/^[a-f0-9]{64}$/.test(auth)||
       !timingSafeEqual(Buffer.from(key),Buffer.from(auth))) return reply(403,{success:false});
    try {
      if(req.method==="GET" && path.startsWith("/api/game/user/")){
        const name=path.slice("/api/game/user/".length);
        const row=validName(name)&&player.get(name);
        if(!row)return reply(404,{success:false});
        return reply(200,{success:true,user:{nickname:row.name,coins:row.coins}});
      }
      if(req.method!=="POST"||!["/api/game/user/sync","/api/game/wallet/op"].includes(path))
        return reply(404,{success:false});
      const chunks=[];
      let size=0;
      for await(const part of req){
        if((size+=part.length)>1048576)return reply(413,{success:false});
        chunks.push(part);
      }
      let b;
      try{b=JSON.parse(Buffer.concat(chunks).toString());}catch{return reply(400,{success:false});}
      if(!validName(b?.nickname))return reply(422,{success:false});
      if(path==="/api/game/wallet/op"){
        if((b.dollars??0)!==0)return reply(422,{error:"Only FP"});
        return reply(...update(b.opId,b.nickname,b.coins,b.reason,"game"));
      }
      // Never replace a wallet with a stale profile snapshot.
      if("coins" in b)return reply(409,{error:"Enable wallet operations"});
      const row=player.get(b.nickname);
      if(!row)return reply(404,{success:false});
      if([b.kills,b.deaths].every(n=>Number.isSafeInteger(n)&&n>=0&&n<=limit))
        db.prepare("UPDATE players SET kills=?,deaths=? WHERE id=?").run(b.kills,b.deaths,row.id);
      return reply(200,{success:true});
    } catch (e) {
      console.error("Wallet request failed",e.code||e.name);
      return reply(503,{success:false});
    }
  }
  return {game,update};
}
