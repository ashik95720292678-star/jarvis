import http from "node:http";
import {generateKeyPairSync,sign,verify,timingSafeEqual} from "node:crypto";
import pg from "pg";
const {Pool}=pg, PORT=Number(process.env.PORT||3000), ADMIN=process.env.ADMIN_LICENSE_KEY||process.env.ADMIN_PORTAL_SECRET||"";
if(!process.env.DATABASE_URL||!ADMIN) throw new Error("DATABASE_URL and ADMIN_LICENSE_KEY are required");
const db=new Pool({connectionString:process.env.DATABASE_URL,ssl:{rejectUnauthorized:false},max:5});
const DAY=500,COST=10,TOKEN_TTL=86400,rate=new Map(); let keys;
const b64=x=>Buffer.from(x).toString("base64url"), today=()=>new Date().toISOString().slice(0,10);
const validId=x=>typeof x==="string"&&/^[A-Za-z0-9._:-]{16,128}$/.test(x);
function equal(a,b){const x=Buffer.from(String(a)),y=Buffer.from(String(b));return x.length===y.length&&timingSafeEqual(x,y)}
async function init(){
 await db.query("CREATE TABLE IF NOT EXISTS jarvis_signing_keys(singleton boolean PRIMARY KEY DEFAULT true CHECK(singleton),private_pem text NOT NULL,public_pem text NOT NULL); CREATE TABLE IF NOT EXISTS jarvis_credits(device_id varchar(128) PRIMARY KEY,credit_day date NOT NULL,credits integer NOT NULL CHECK(credits>=0));");
 let r=await db.query("SELECT private_pem,public_pem FROM jarvis_signing_keys WHERE singleton=true");
 if(!r.rowCount){const p=generateKeyPairSync("ed25519"),pr=p.privateKey.export({type:"pkcs8",format:"pem"}),pu=p.publicKey.export({type:"spki",format:"pem"});await db.query("INSERT INTO jarvis_signing_keys(singleton,private_pem,public_pem) VALUES(true,$1,$2) ON CONFLICT(singleton) DO NOTHING",[pr,pu]);r=await db.query("SELECT private_pem,public_pem FROM jarvis_signing_keys WHERE singleton=true")}
 keys={privateKey:r.rows[0].private_pem,publicKey:r.rows[0].public_pem};
}
function token(sub,plan){const now=Math.floor(Date.now()/1000),h=b64(JSON.stringify({alg:"EdDSA",typ:"JWT"})),p=b64(JSON.stringify({iss:"jarvis-license",sub,plan,iat:now,exp:now+TOKEN_TTL})),input=h+"."+p;return input+"."+b64(sign(null,Buffer.from(input),keys.privateKey))}
function auth(t){try{const a=t.split(".");if(a.length!==3)return null;const h=JSON.parse(Buffer.from(a[0],"base64url")),p=JSON.parse(Buffer.from(a[1],"base64url"));if(h.alg!=="EdDSA"||p.iss!=="jarvis-license"||!validId(p.sub)||!["free","admin"].includes(p.plan)||p.exp<=Date.now()/1000)return null;return verify(null,Buffer.from(a[0]+"."+a[1]),keys.publicKey,Buffer.from(a[2],"base64url"))?p:null}catch{return null}}
function send(res,n,obj){const s=JSON.stringify(obj);res.writeHead(n,{"content-type":"application/json","cache-control":"no-store","x-content-type-options":"nosniff","content-length":Buffer.byteLength(s)});res.end(s)}
async function json(req){let s="";for await(const c of req){s+=c;if(s.length>8192)throw Error("large")}return s?JSON.parse(s):{}}
function limited(req){const ip=(req.headers["x-forwarded-for"]||"unknown").split(",")[0],now=Date.now(),v=rate.get(ip)||{at:now,n:0};if(now-v.at>60000){v.at=now;v.n=0}v.n++;rate.set(ip,v);if(rate.size>10000)rate.clear();return v.n>90}
async function balance(id){const r=await db.query(`INSERT INTO jarvis_credits VALUES($1,$2::date,$3) ON CONFLICT(device_id) DO UPDATE SET credits=CASE WHEN jarvis_credits.credit_day=EXCLUDED.credit_day THEN jarvis_credits.credits ELSE EXCLUDED.credits END,credit_day=EXCLUDED.credit_day RETURNING credits`,[id,today(),DAY]);return r.rows[0].credits}
async function handle(req,res){
 res.setHeader("access-control-allow-origin","*");
 if(req.method==="OPTIONS"){res.writeHead(204,{"access-control-allow-methods":"GET,POST,OPTIONS","access-control-allow-headers":"content-type,authorization"});return res.end()}
 if(limited(req))return send(res,429,{error:"rate_limited"});
 const path=new URL(req.url,"http://localhost").pathname;
 if(req.method==="GET"&&path==="/health")return send(res,200,{ok:true});
 if(req.method==="GET"&&path==="/v1/public-key")return send(res,200,{algorithm:"Ed25519",publicKey:keys.publicKey});
 if(req.method==="POST"&&path==="/v1/session"){const b=await json(req);if(!validId(b.deviceId))return send(res,400,{error:"invalid_device_id"});const credits=await balance(b.deviceId);return send(res,200,{token:token(b.deviceId,"free"),plan:"free",credits,dailyLimit:DAY,chatCost:COST,reset:"00:00 UTC"})}
 if(req.method==="POST"&&path==="/v1/activate"){const b=await json(req);if(!validId(b.deviceId)||typeof b.licenseKey!=="string"||b.licenseKey.length>256)return send(res,400,{error:"invalid_request"});if(!equal(b.licenseKey,ADMIN))return send(res,401,{error:"invalid_license"});return send(res,200,{token:token(b.deviceId,"admin"),plan:"admin",credits:null,unlimited:true})}
 if(req.method==="POST"&&path==="/v1/consume"){const t=(req.headers.authorization||"").replace(/^Bearer /,""),p=auth(t);if(!p)return send(res,401,{error:"invalid_or_expired_token"});if(p.plan==="admin")return send(res,200,{plan:"admin",unlimited:true,credits:null});const r=await db.query(`INSERT INTO jarvis_credits VALUES($1,$2::date,$3) ON CONFLICT(device_id) DO UPDATE SET credits=CASE WHEN jarvis_credits.credit_day=EXCLUDED.credit_day THEN jarvis_credits.credits ELSE EXCLUDED.credits END,credit_day=EXCLUDED.credit_day RETURNING credits`,[p.sub,today(),DAY]);if(r.rows[0].credits<COST)return send(res,402,{error:"daily_credits_exhausted",credits:r.rows[0].credits,reset:"00:00 UTC"});const u=await db.query("UPDATE jarvis_credits SET credits=credits-$2 WHERE device_id=$1 AND credit_day=$3::date AND credits >= $2 RETURNING credits",[p.sub,COST,today()]);return send(res,200,{plan:"free",unlimited:false,credits:u.rows[0].credits,cost:COST,reset:"00:00 UTC"})}
 return send(res,404,{error:"not_found"});
}
await init();
const srv=http.createServer((q,s)=>handle(q,s).catch(()=>{if(!s.headersSent)send(s,500,{error:"internal_error"});else s.destroy()}));
srv.listen(PORT,"0.0.0.0");process.on("SIGTERM",async()=>{srv.close();await db.end()});