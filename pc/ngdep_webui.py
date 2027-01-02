# -*- coding: utf-8 -*-
"""Giao diện web (1 trang, mobile-first) của NekoRecord — phong cách "Cute Pastel Bento & Kawaii Jelly".
Nhúng sẵn trong code để đóng gói exe không cần file rời."""

PAGE = r'''<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#FFFDF9" id="tcol">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="default">
<meta name="apple-mobile-web-app-title" content="NekoRecord">
<link rel="manifest" href="/manifest.webmanifest">
<link rel="icon" type="image/png" sizes="192x192" href="/icon-192.png">
<link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png">
<title>NekoRecord</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Baloo+2:wght@600;700;800&family=JetBrains+Mono:wght@400;600&family=Nunito:wght@500;600;700;800;900&display=swap" rel="stylesheet">
<style>
/* ================= BẢNG MÀU (chủ đề) ================= */
:root,[data-theme=cream]{
 --bg:#FFFDF9;--dot:#F2E9DB;--card:#FFFFFF;--line:#F0EAE1;--jelly:#EFE8DC;--field:#FFFAF1;--off:#EDE6DA;--on:#7ED6AC;
 --tx:#4B3B31;--tx2:#8D7B6D;--tx3:#B9A999;--scrim:rgba(75,59,49,.38);
 --ac:#7A58C9;--ac-ink:#FFFFFF;--acs:#F3EFFE;
 --pk:#FFEFF2;--pk-ink:#D94E67;--pk-line:#FAD0D9;--pk-jelly:#F3B7C3;
 --mt:#E6F7F0;--mt-ink:#1E825C;--mt-line:#C6EAD9;--mt-jelly:#A9DBC3;
 --bt:#FFF6DF;--bt-ink:#C86D1F;--bt-line:#F7E2AF;--bt-jelly:#EBCB85;
 --tr:#F3EFFE;--tr-ink:#6B48B8;--tr-line:#DDD3F7;--tr-jelly:#C4B6EE;
 --er:#FFE6DC;--er-ink:#C2410C;--er-line:#F8C9B5;--er-jelly:#EDAA8E;
 --note:#F7F3EB;--note-line:#E4D6BF;--ruled:#EADFCB;--margin:#F2B8C2;
 --font:"Nunito",ui-rounded,"SF Pro Rounded","Quicksand","Segoe UI",system-ui,sans-serif;
 --fh:"Baloo 2","Nunito",ui-rounded,system-ui,sans-serif;
 --mono:"JetBrains Mono",ui-monospace,SFMono-Regular,Menlo,Consolas,monospace;
 --jelly-ease:cubic-bezier(.34,1.56,.64,1);
 --plush-ease:cubic-bezier(.22,1.38,.36,1);
 --silk-ease:cubic-bezier(.25,.8,.25,1);
}
[data-theme=peach]{--bg:#FFF6F2;--dot:#FBE1D6;--line:#F6E0D8;--jelly:#F2D5CB;--field:#FFFAF7;--off:#F1E1DA;--ac:#DD5873;--acs:#FFE9EE}
[data-theme=matcha]{--bg:#F8FBF2;--dot:#E2EDD1;--line:#E4ECD6;--jelly:#D6E3C2;--field:#FCFEF8;--off:#E5EBDA;--ac:#3F8750;--acs:#E8F5E1}
[data-theme=taro]{--bg:#FAF7FF;--dot:#E9E0FA;--line:#E8E0F7;--jelly:#DCD0F2;--field:#FDFBFF;--off:#E9E3F5;--ac:#7A58C9;--acs:#F0EAFE}
[data-theme=butter]{--bg:#FFFBEE;--dot:#F8EAC0;--line:#F4E7BF;--jelly:#EBD9A2;--field:#FFFDF5;--off:#F1E8CF;--ac:#BE6E12;--acs:#FFF1CF}
[data-theme=soda]{--bg:#F5FBFE;--dot:#D9ECF6;--line:#DDEBF3;--jelly:#CBDFEB;--field:#FAFDFF;--off:#DEE9F0;--ac:#2F82B3;--acs:#E1F2FA}
[data-theme=cocoa]{--bg:#241C1A;--dot:#2F2522;--card:#352A27;--line:#4A3B35;--jelly:#150F0E;--field:#2B2220;--off:#4A3C36;--on:#47B58A;
 --tx:#F8EBDD;--tx2:#CDB9A8;--tx3:#8F7C6E;--scrim:rgba(0,0,0,.55);--ac:#B79CF2;--ac-ink:#2B1B54;--acs:#40335E;
 --pk:#4A2A33;--pk-ink:#FFB4C2;--pk-line:#6A3A47;--pk-jelly:#2F1A20;
 --mt:#1F3A31;--mt-ink:#8FE3BE;--mt-line:#2F5A4A;--mt-jelly:#14261F;
 --bt:#4A3A1D;--bt-ink:#FFCB7A;--bt-line:#6B5528;--bt-jelly:#2E2410;
 --tr:#35294F;--tr-ink:#CDB8FF;--tr-line:#4D3C75;--tr-jelly:#21183A;
 --er:#4B2A1D;--er-ink:#FFB08A;--er-line:#6F3F2C;--er-jelly:#2E180F;
 --note:#2D2420;--note-line:#4A3B35;--ruled:#3A2E29;--margin:#7A4553}

*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html{background:var(--bg);-webkit-text-size-adjust:100%}
html,body{margin:0;color:var(--tx);font:16px/1.4 var(--font);-webkit-font-smoothing:antialiased}
body{padding:calc(env(safe-area-inset-top) + 62px) 16px calc(env(safe-area-inset-bottom) + 114px);min-height:100vh;overflow-x:hidden;background:var(--bg);transition:background .45s var(--silk-ease),color .35s}
html[data-pat=dots] body{background-image:radial-gradient(var(--dot) 1.8px,transparent 2px);background-size:24px 24px}
html[data-pat=grid] body{background-image:linear-gradient(var(--dot) 1px,transparent 1px),linear-gradient(90deg,var(--dot) 1px,transparent 1px);background-size:26px 26px}
#app{max-width:1000px;margin:0 auto}
button{font:inherit;color:inherit;background:none;border:0;padding:0;cursor:pointer}
.ic{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:2.3;stroke-linecap:round;stroke-linejoin:round;flex:none}
.sp{flex:1;min-width:0}.row{display:flex;gap:10px;align-items:center}.mu{color:var(--tx2)}

/* ================= HỆ THỐNG ANIMATION CUTE (VIẾT MỚI HOÀN TOÀN) ================= */
@keyframes kawaiiFloat{
 0%,100%{transform:translateY(0) rotate(-6deg)}
 50%{transform:translateY(-6px) rotate(-2deg)}
}
@keyframes chipFloatA{
 0%,100%{transform:translateY(0) rotate(0deg)}
 50%{transform:translateY(-4px) rotate(-1.2deg)}
}
@keyframes chipFloatB{
 0%,100%{transform:translateY(0) rotate(0deg)}
 50%{transform:translateY(-4px) rotate(1.2deg)}
}
@keyframes nekoBreathe{
 0%,100%{transform:scale(1,1) translateY(0)}
 50%{transform:scale(1.025,.975) translateY(2px)}
}
@keyframes nekoEarL{
 0%,80%,100%{transform:rotate(0deg)}
 85%{transform:rotate(-8deg)}
 90%{transform:rotate(3deg)}
 94%{transform:rotate(-5deg)}
}
@keyframes nekoEarR{
 0%,72%,100%{transform:rotate(0deg)}
 77%{transform:rotate(8deg)}
 82%{transform:rotate(-3deg)}
 86%{transform:rotate(5deg)}
}
@keyframes nekoBlink{
 0%,44%,48%,90%,94%,100%{transform:scaleY(1)}
 46%,92%{transform:scaleY(.08)}
}
@keyframes nekoBlush{
 0%,100%{opacity:.65;transform:scale(1)}
 50%{opacity:.95;transform:scale(1.1)}
}
@keyframes nekoSparkle{
 0%,100%{transform:scale(.65) rotate(0deg);opacity:.45}
 50%{transform:scale(1.15) rotate(28deg);opacity:1}
}
@keyframes nekoJump{
 0%{transform:scale(1,1) translateY(0)}
 20%{transform:scale(1.14,.84) translateY(4px)}
 48%{transform:scale(.92,1.12) translateY(-18px) rotate(-4deg)}
 72%{transform:scale(1.06,.94) translateY(1px) rotate(3deg)}
 88%{transform:scale(.98,1.02) translateY(-3px)}
 100%{transform:scale(1,1) translateY(0)}
}
@keyframes bubblePop{
 0%{transform:scale(.92);opacity:.7}
 55%{transform:scale(1.04);opacity:1}
 100%{transform:scale(1);opacity:1}
}
@keyframes liveGlow{
 0%,100%{box-shadow:0 4px 0 var(--pk-jelly),0 0 0 0 rgba(217,78,103,.18)}
 50%{box-shadow:0 4px 0 var(--pk-jelly),0 0 0 7px rgba(217,78,103,0)}
}
@keyframes liveDot{
 0%,100%{transform:scale(1);box-shadow:0 0 0 0 var(--pk-ink)}
 50%{transform:scale(.75);box-shadow:0 0 0 5px transparent}
}
@keyframes liveBadgeWiggle{
 0%,100%{transform:rotate(0deg) scale(1)}
 15%{transform:rotate(-4deg) scale(1.04)}
 30%{transform:rotate(3deg) scale(1.04)}
 45%{transform:rotate(0deg) scale(1)}
}
@keyframes heartFlutter{
 0%,100%{transform:scale(1) rotate(0deg)}
 18%{transform:scale(1.22) rotate(-6deg)}
 34%{transform:scale(.96) rotate(4deg)}
 52%{transform:scale(1.15) rotate(-3deg)}
}
@keyframes liveWave{
 0%,100%{transform:scale(.92);opacity:.75}
 50%{transform:scale(1.1);opacity:1}
}
@keyframes dockHop{
 0%{transform:scale(1) translateY(0)}
 25%{transform:scale(.78,1.24) translateY(-7px) rotate(-6deg)}
 55%{transform:scale(1.18,.84) translateY(1px) rotate(4deg)}
 78%{transform:scale(.95,1.06) translateY(-2px)}
 100%{transform:scale(1) translateY(0)}
}
@keyframes swHeartPop{
 0%{transform:scale(.4) rotate(-25deg);opacity:0}
 65%{transform:scale(1.25) rotate(8deg);opacity:1}
 100%{transform:scale(1) rotate(0deg);opacity:1}
}
@keyframes numPop{
 0%{transform:scale(1)}
 40%{transform:scale(1.26) rotate(-3deg)}
 100%{transform:scale(1)}
}
@keyframes logSlide{
 0%{opacity:0;transform:translateX(-10px)}
 100%{opacity:1;transform:none}
}
@keyframes cuteShake{
 0%,100%{transform:translateX(0)}
 18%{transform:translateX(-11px) rotate(-1.5deg)}
 36%{transform:translateX(9px) rotate(1.5deg)}
 54%{transform:translateX(-7px) rotate(-1deg)}
 72%{transform:translateX(5px) rotate(.5deg)}
}

/* ================= THẺ KẸO DẺO ================= */
.card,.grp,.box{background:var(--card);border:2px solid var(--line);border-radius:24px;box-shadow:0 4px 0 var(--jelly);transition:transform .28s var(--jelly-ease),box-shadow .28s var(--silk-ease),border-color .25s,background .35s}
.pk{background:var(--pk)!important;border-color:var(--pk-line)!important;box-shadow:0 4px 0 var(--pk-jelly)!important;color:var(--pk-ink)}
.mt{background:var(--mt)!important;border-color:var(--mt-line)!important;box-shadow:0 4px 0 var(--mt-jelly)!important;color:var(--mt-ink)}
.bt{background:var(--bt)!important;border-color:var(--bt-line)!important;box-shadow:0 4px 0 var(--bt-jelly)!important;color:var(--bt-ink)}
.tr{background:var(--tr)!important;border-color:var(--tr-line)!important;box-shadow:0 4px 0 var(--tr-jelly)!important;color:var(--tr-ink)}

/* ================= THANH TRÊN ================= */
#top{position:fixed;top:0;left:0;right:0;z-index:30;height:calc(env(safe-area-inset-top) + 58px);padding:calc(env(safe-area-inset-top) + 8px) 14px 0;
 display:grid;grid-template-columns:1fr auto 1fr;align-items:start;pointer-events:none;transition:background .3s,box-shadow .3s}
body.scrolled #top{background:color-mix(in srgb,var(--bg) 92%,transparent);backdrop-filter:blur(10px);-webkit-backdrop-filter:blur(10px);box-shadow:0 2px 0 var(--line)}
#top>*{pointer-events:auto}#tl{display:flex;gap:8px;justify-self:start}#tr{display:flex;gap:8px;justify-self:end}
#tt{font:800 18px var(--fh);align-self:center;height:42px;display:flex;align-items:center;opacity:0;transform:translateY(8px) scale(.94);transition:opacity .25s,transform .42s var(--jelly-ease);pointer-events:none;max-width:52vw;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
#tt.show{opacity:1;transform:none}
.gbtn{height:42px;min-width:42px;border-radius:99px;display:inline-flex;align-items:center;justify-content:center;gap:5px;padding:0 12px;font-weight:800;font-size:15px;color:var(--tx);
 background:var(--card);border:2px solid var(--line);box-shadow:0 4px 0 var(--jelly);transition:transform .24s var(--jelly-ease),box-shadow .2s}
.gbtn.cap{padding:0 16px}.gbtn.xs{height:34px;min-width:34px;padding:0 8px;box-shadow:0 3px 0 var(--jelly)}.gbtn.xs .ic{width:17px;height:17px}
.gbtn.p{background:var(--ac);border-color:color-mix(in srgb,var(--ac) 80%,#000);box-shadow:0 4px 0 color-mix(in srgb,var(--ac) 62%,#000);color:var(--ac-ink)}
.gbtn.down,.gbtn:active{transform:translateY(3px) scale(.95);box-shadow:0 1px 0 var(--jelly)}
.gbtn.p.down,.gbtn.p:active{box-shadow:0 1px 0 color-mix(in srgb,var(--ac) 62%,#000)}
@media (hover:hover){.gbtn:hover{transform:translateY(-2px) scale(1.04)}}

/* ================= TIÊU ĐỀ + STICKER ================= */
.ph{display:flex;align-items:center;gap:12px;margin:2px 2px 14px}
h1.lt{font:800 34px/1.05 var(--fh);margin:0;letter-spacing:.2px}
.stk{width:48px;height:48px;border-radius:17px;display:inline-flex;align-items:center;justify-content:center;border:2px solid;flex:none;animation:kawaiiFloat 3.6s ease-in-out infinite;position:relative}
.stk::after{content:"";position:absolute;top:4px;left:6px;width:12px;height:5px;border-radius:99px;background:rgba(255,255,255,.65);transform:rotate(-18deg)}
.stk svg{width:28px;height:28px}
.psub{margin:-8px 2px 14px;color:var(--tx2);font-weight:700;font-size:14px}
.msc{display:contents}.msc.hid{display:none}.sec{display:flex;align-items:center;gap:8px;font:800 14px var(--fh);letter-spacing:.4px;text-transform:uppercase;color:var(--tx2);margin:24px 6px 9px;grid-column:1/-1}
.sd{width:12px;height:12px;border-radius:50%;flex:none;border:2px solid #fff;box-shadow:0 0 0 2px currentColor}
.sd.c0{color:var(--pk-jelly);background:var(--pk-ink)}.sd.c1{color:var(--mt-jelly);background:var(--mt-ink)}.sd.c2{color:var(--bt-jelly);background:var(--bt-ink)}.sd.c3{color:var(--tr-jelly);background:var(--tr-ink)}
.foot,.fh{font-size:13px;color:var(--tx2);line-height:1.45}.foot{margin:8px 8px 0}.fh{margin-top:4px}

/* ================= BENTO BẢNG ĐIỀU KHIỂN ================= */
.bento{display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-bottom:6px}
.hero{grid-column:1/-1;display:flex;align-items:center;gap:12px;padding:12px 16px 12px 10px;border-radius:28px}
.mascot{width:108px;flex:none;cursor:pointer;user-select:none;-webkit-user-select:none}
.mascot svg{width:100%;display:block;overflow:visible;transform-origin:50% 85%;animation:nekoBreathe 4.2s ease-in-out infinite}
.mascot.hop svg{animation:nekoJump .72s var(--jelly-ease)}
.mascot .ear-l{transform-box:fill-box;transform-origin:75% 85%;animation:nekoEarL 6.5s ease-in-out infinite}
.mascot .ear-r{transform-box:fill-box;transform-origin:25% 85%;animation:nekoEarR 7.2s ease-in-out infinite}
.mascot .eye{transform-box:fill-box;transform-origin:center;animation:nekoBlink 5.4s ease-in-out infinite}
.mascot .blush{transform-box:fill-box;transform-origin:center;animation:nekoBlush 3.2s ease-in-out infinite}
.mascot .spark{transform-box:fill-box;transform-origin:center;animation:nekoSparkle 2.6s ease-in-out infinite}
.mascot .spark.b{animation-delay:1.25s}
.say{background:var(--card);border:2px solid var(--bt-line);border-radius:20px;padding:10px 14px;color:var(--bt-ink);font-weight:800;line-height:1.35;position:relative;flex:1}
.say.pop{animation:bubblePop .42s var(--jelly-ease)}
.say::before{content:"";position:absolute;left:-9px;top:50%;margin-top:-8px;width:14px;height:14px;background:var(--card);border-left:2px solid var(--bt-line);border-bottom:2px solid var(--bt-line);transform:rotate(45deg)}
.say small{display:block;color:var(--tx2);font-weight:700;font-size:12.5px;margin-top:2px}
.chip{border-radius:26px;padding:14px 16px;position:relative}
.chip.mt.ready{animation:chipFloatA 5.2s ease-in-out infinite}
.chip.pk.ready{animation:chipFloatB 5.8s ease-in-out infinite}
.chip .ci{width:42px;height:42px;border-radius:15px;background:var(--card);display:flex;align-items:center;justify-content:center;border:2px solid;border-color:inherit;margin-bottom:8px;box-shadow:0 3px 0 rgba(0,0,0,.05)}
.chip .ci svg{width:26px;height:26px}
.chip .cl{font-weight:800;font-size:14px;display:block;opacity:.9}
.chip b{font:800 40px/1.05 var(--fh);display:inline-block}
.chip b.pop{animation:numPop .45s var(--jelly-ease)}
.row2{grid-column:1/-1;display:flex;gap:12px}.row2 .btn{flex:1}
@media (min-width:760px){.bento{grid-template-columns:repeat(4,1fr)}.hero{grid-column:span 2}.chip{grid-column:span 1}.row2{grid-column:1/-1}}

/* ================= PWA BANNER ================= */
.pwa-bar{grid-column:1/-1;display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:22px;background:var(--tr);border:2px solid var(--tr-line);box-shadow:0 4px 0 var(--tr-jelly);color:var(--tr-ink);margin-bottom:4px}
.pwa-bar .pi{width:42px;height:42px;border-radius:14px;background:var(--card);border:2px solid var(--tr-line);display:flex;align-items:center;justify-content:center;flex:none;overflow:hidden}
.pwa-bar .pi img{width:100%;height:100%;object-fit:cover}
.pwa-bar .pt{flex:1;min-width:0}
.pwa-bar .pt b{display:block;font:800 15px/1.2 var(--fh)}
.pwa-bar .pt small{display:block;font-size:12.5px;font-weight:700;opacity:.88;margin-top:2px}
.pwa-bar .px{width:30px;height:30px;border-radius:99px;display:inline-flex;align-items:center;justify-content:center;font-weight:900;opacity:.65;flex:none}
.pwa-bar .px:hover{opacity:1;background:rgba(0,0,0,.06)}

#cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(310px,1fr));gap:14px;align-items:start}
.gc{padding:16px 18px 6px;position:relative}
@media (hover:hover){.gc:hover{transform:translateY(-3px)}}
.gc.live{background:var(--pk);border-color:var(--pk-line);animation:liveGlow 2.4s ease-in-out infinite}
.ch{display:flex;align-items:center;gap:11px}.gi{width:42px;height:42px;border-radius:15px;display:flex;align-items:center;justify-content:center;flex:none;border:2px solid var(--line);background:var(--card)}
.gi svg{width:23px;height:23px}.gname{font:800 20px/1.15 var(--fh);overflow:hidden;text-overflow:ellipsis}
.sub{color:var(--tx2);font-size:13.5px;font-weight:700;margin-top:1px}.msg{color:var(--tx2);font-size:14px;margin-top:8px;font-weight:600}
.timer{margin-top:8px;font-weight:800;color:var(--pk-ink)}.timer b{font-variant-numeric:tabular-nums;font-family:var(--fh);font-size:20px}
.acts{display:flex;flex-wrap:wrap;gap:9px;margin:13px 0 12px}
.erow{display:flex;align-items:center;justify-content:space-between;padding:11px 0;border-top:2px dashed var(--line);font-weight:800}
.gc.live .erow{border-color:var(--pk-line)}
.badge{display:inline-flex;align-items:center;gap:6px;border-radius:99px;padding:4px 12px;font-size:12.5px;font-weight:900;white-space:nowrap;border:2px solid;flex:none}
.badge.n{background:var(--off);color:var(--tx2);border-color:var(--line)}
.badge.bt{background:var(--bt);color:var(--bt-ink);border-color:var(--bt-line)}
.badge.mt{background:var(--mt);color:var(--mt-ink);border-color:var(--mt-line)}
.badge.pk{background:var(--card);color:var(--pk-ink);border-color:var(--pk-jelly)}
.badge.er{background:var(--er);color:var(--er-ink);border-color:var(--er-line)}
.badge.pk::before{content:"";width:8px;height:8px;border-radius:50%;background:var(--pk-ink);animation:liveDot 1.3s ease-in-out infinite}
.gc.live .badge{animation:liveBadgeWiggle 2.8s ease-in-out infinite}
.heart{animation:heartFlutter 1.4s ease-in-out infinite;transform-box:fill-box;transform-origin:center}
.live-wave{animation:liveWave 1.4s ease-in-out infinite;transform-box:fill-box;transform-origin:center}

/* ================= NÚT KẸO NGỌT ================= */
.btn{--bgc:var(--card);--b:var(--line);--j:var(--jelly);--ink:var(--tx);display:inline-flex;align-items:center;justify-content:center;gap:7px;height:48px;padding:0 20px;border-radius:99px;
 border:2px solid var(--b);background:var(--bgc);color:var(--ink);font:800 15.5px var(--font);box-shadow:0 4px 0 var(--j);transition:transform .24s var(--jelly-ease),box-shadow .18s;text-decoration:none;white-space:nowrap}
.btn .ic{width:19px;height:19px}.btn.s{height:40px;padding:0 15px;font-size:14px}
@media (hover:hover){.btn:hover{transform:translateY(-2px) scale(1.02)}}
.btn.down,.btn:active{transform:translateY(4px) scale(.97);box-shadow:0 0 0 var(--j)}
.btn.go{--bgc:var(--mt);--b:var(--mt-line);--j:var(--mt-jelly);--ink:var(--mt-ink)}
.btn.d{--bgc:var(--pk);--b:var(--pk-line);--j:var(--pk-jelly);--ink:var(--pk-ink)}
.btn.y{--bgc:var(--bt);--b:var(--bt-line);--j:var(--bt-jelly);--ink:var(--bt-ink)}
.btn.t{--bgc:var(--tr);--b:var(--tr-line);--j:var(--tr-jelly);--ink:var(--tr-ink)}
.btn.p{--bgc:var(--ac);--b:color-mix(in srgb,var(--ac) 80%,#000);--j:color-mix(in srgb,var(--ac) 62%,#000);--ink:var(--ac-ink)}
.btn[disabled]{opacity:.45;pointer-events:none}

/* ================= BIỂU MẪU (Ô NHẬP XUỐNG RIÊNG 1 DÒNG) ================= */
.grp{margin-bottom:8px;overflow:hidden}
.toolbar{height:12px;border-radius:99px;background:var(--off);overflow:hidden;position:relative;margin:8px 0 4px}
.toolbar i{display:block;height:100%;width:0;border-radius:99px;background:var(--ac);transition:width .4s var(--silk-ease)}
.toolbar.ind i{position:absolute;width:38%;animation:toolslide 1.3s ease-in-out infinite}
@keyframes toolslide{0%{left:-40%}100%{left:102%}}
.grp.tgt{background:var(--tr);border-color:var(--tr-line);box-shadow:0 4px 0 var(--tr-jelly)}
.frow{display:flex;align-items:center;flex-wrap:wrap;gap:6px 12px;padding:13px 16px;min-height:52px;position:relative}
.frow+.frow,.frow+.arow,.arow+.arow,.arow+.frow{border-top:2px dashed var(--line)}
.grp.tgt .frow+.frow,.grp.tgt .frow+.arow{border-color:var(--tr-line)}
.frow.stack{flex-direction:column;align-items:stretch;gap:7px}
.fl{font-weight:800;font-size:15.5px;flex:1 1 auto}
.frow.stack .fl{max-width:none;width:100%}
.frow .hint{flex:0 0 100%;font-size:12.5px;color:var(--tx2);line-height:1.45;font-weight:600}
.frow .ctl{display:flex;align-items:center;gap:8px;min-width:0}
.frow.stack .ctl{width:100%;justify-content:stretch}
.frow input[type=text],.frow input[type=password],.frow input[type=number]{width:100%;background:var(--field);border:2px solid var(--line);border-radius:16px;outline:0;color:var(--tx);font:700 15px var(--font);padding:10px 14px;min-width:0;transition:border-color .22s,box-shadow .22s,transform .22s var(--jelly-ease)}
.frow input:focus,.tbox:focus,.selw select:focus{border-color:var(--ac);box-shadow:0 0 0 4px var(--acs);transform:translateY(-1px)}
::placeholder{color:var(--tx3)}
.selw{position:relative;flex:1;min-width:0;width:100%}
.selw::after{content:"";position:absolute;right:15px;top:50%;width:8px;height:8px;border-right:2.5px solid var(--tx2);border-bottom:2.5px solid var(--tx2);transform:translateY(-70%) rotate(45deg);pointer-events:none;border-radius:2px;transition:transform .2s}
.selw select{appearance:none;-webkit-appearance:none;width:100%;background:var(--field);border:2px solid var(--line);border-radius:16px;outline:0;font:700 15px var(--font);color:var(--tx);padding:10px 36px 10px 14px;min-width:0;text-overflow:ellipsis;transition:border-color .22s,box-shadow .22s}
select option{background:var(--card);color:var(--tx)}
.tbox{width:100%;background:var(--field);border:2px solid var(--line);border-radius:16px;padding:11px 14px;color:var(--tx);font:700 14.5px var(--font);outline:0;resize:vertical;min-height:86px;transition:border-color .22s,box-shadow .22s}
.tbox.cmd{font:600 12.5px/1.5 var(--mono)}
.arow{display:flex;align-items:center;gap:10px;width:100%;padding:14px 18px;font:800 15.5px var(--font);color:var(--ac);text-align:left;transition:background .2s,transform .2s var(--jelly-ease)}
.arow.red{color:var(--pk-ink)}.arow .ic{width:20px;height:20px}.arow.down,.arow:active{background:var(--acs);transform:scale(.985)}
.arow+.fh,.frow+.fh{padding:0 16px 12px;margin:0}
.pre{font:600 12px/1.55 var(--mono);word-break:break-all;white-space:pre-wrap;background:var(--note);border:2px solid var(--note-line);border-radius:16px;padding:10px 12px;width:100%;color:var(--tx)}
.err{color:var(--pk-ink);font-size:14px;font-weight:800;white-space:pre-line;padding:10px 8px 0}.cnt.bad{color:var(--pk-ink)}
.sw{position:relative;width:62px;height:34px;flex:none;display:inline-block}
.sw input{position:absolute;inset:-6px;width:calc(100% + 12px);height:calc(100% + 12px);opacity:0;margin:0;z-index:2;cursor:pointer}
.sw i{position:absolute;inset:0;border-radius:99px;background:var(--off);border:2px solid var(--line);box-shadow:0 3px 0 var(--jelly);transition:background .28s,border-color .28s}
.sw i::after{content:"";position:absolute;top:2px;left:2px;width:26px;height:26px;border-radius:50%;background:#fff;border:2px solid var(--line);color:var(--mt-ink);font-size:12px;line-height:22px;text-align:center;
 transition:left .48s var(--jelly-ease),width .28s var(--jelly-ease),border-color .22s}
.sw input:checked+i{background:var(--on);border-color:var(--mt-ink)}
.sw input:checked+i::after{left:30px;border-color:var(--mt-ink);content:"♥";animation:swHeartPop .42s var(--jelly-ease)}
.sw input:active+i::after{width:34px}.sw input:checked:active+i::after{left:22px}

/* ================= DANH SÁCH NHÓM ================= */
#gl{display:grid;grid-template-columns:repeat(auto-fill,minmax(310px,1fr));gap:12px}
.gcard{display:flex;align-items:center;gap:12px;padding:12px 12px 12px 14px;cursor:pointer}
@media (hover:hover){.gcard:hover{transform:translateY(-2px)}}
.gcard.down,.gcard:active{transform:translateY(3px) scale(.98);box-shadow:0 1px 0 var(--jelly)}
.gcard.off{border-style:dashed;opacity:.76}
.gcard .nm{font:800 18px/1.15 var(--fh)}.gcard .ds{font-size:13px;color:var(--tx2);font-weight:700}
.chev{width:9px;height:9px;border-right:3px solid var(--tx3);border-top:3px solid var(--tx3);transform:rotate(45deg);flex:none;margin:0 6px 0 2px;border-radius:2px}
.tgthead{display:flex;align-items:center;justify-content:space-between;padding:12px 16px 4px}.tgthead b{font:800 17px var(--fh);color:var(--tr-ink)}
.tbtn{color:var(--pk-ink);font-weight:800;font-size:14px;padding:6px 8px;border-radius:99px;transition:background .2s,transform .2s var(--jelly-ease)}
.tbtn:active{transform:scale(.92);background:var(--pk)}

/* ================= NHẬT KÝ = SỔ TAY ================= */
.notebook{position:relative;background-color:var(--note);border:2px solid var(--note-line);border-radius:22px;box-shadow:0 4px 0 var(--note-line);padding:12px 14px 12px 50px;overflow:hidden;
 background-image:repeating-linear-gradient(to bottom,transparent 0,transparent 25px,var(--ruled) 25px,var(--ruled) 26px);background-position:0 12px}
.notebook::before{content:"";position:absolute;left:38px;top:0;bottom:0;width:2px;background:var(--margin);opacity:.75}
.notebook::after{content:"";position:absolute;left:0;top:0;bottom:0;width:28px;background:radial-gradient(circle,var(--bg) 5px,var(--note-line) 5.5px,transparent 7px) center 16px/28px 52px repeat-y}
#log{font:600 12.5px/26px var(--mono);word-break:break-word;color:var(--tx);min-height:120px}
#log div{white-space:pre-wrap;min-height:26px;animation:logSlide .28s var(--silk-ease)}
#log .lv-ok{background:var(--mt);color:var(--mt-ink);border-radius:8px;padding:0 8px;margin:0 -8px;font-weight:600}
#log .lv-error{background:var(--pk);color:var(--pk-ink);border-radius:8px;padding:0 8px;margin:0 -8px}
#log .lv-warn{background:var(--bt);color:var(--bt-ink);border-radius:8px;padding:0 8px;margin:0 -8px}

/* ================= LOG STREAM (streamlink / ffmpeg) ================= */
.plwrap{margin-top:14px}
.plh{display:flex;align-items:center;justify-content:space-between;font:800 15px var(--fh);margin:0 6px 6px;color:var(--tx)}
.plh .mu{font:700 12.5px var(--font)}
.plog{background:var(--note);border:2px solid var(--note-line);border-radius:18px;box-shadow:0 4px 0 var(--note-line);padding:8px 12px;height:34vh;min-height:170px;overflow:auto;
 font:600 12px/1.5 var(--mono);white-space:pre-wrap;word-break:break-all;color:var(--tx);overscroll-behavior:contain}
.plog div{padding:1px 0}
.plog .lv-ok,.plog .lv-error,.plog .lv-warn{border-radius:6px;padding:1px 6px;margin:0 -6px}
.plog .lv-ok{background:var(--mt);color:var(--mt-ink)}.plog .lv-error{background:var(--pk);color:var(--pk-ink)}.plog .lv-warn{background:var(--bt);color:var(--bt-ink)}

/* ================= PALETTE CHỦ ĐỀ ================= */
.pal{display:flex;flex-wrap:wrap;gap:14px 12px}
.pw{display:flex;flex-direction:column;align-items:center;gap:7px;width:74px;font-size:12px;font-weight:800;color:var(--tx2);cursor:pointer;text-align:center}
.pb{position:relative;width:54px;height:54px;border-radius:50%;background:var(--sw);border:3px solid #fff;box-shadow:0 0 0 2px var(--line),0 4px 0 rgba(0,0,0,.10);transition:transform .34s var(--jelly-ease),box-shadow .25s}
.pb::before{content:"";position:absolute;left:9px;top:8px;width:13px;height:8px;border-radius:50%;background:rgba(255,255,255,.75);transform:rotate(-30deg)}
.pb svg{position:absolute;inset:0;margin:auto;width:24px;height:24px;stroke:#fff;stroke-width:3.2;opacity:0;transform:scale(.3) rotate(-20deg);transition:.32s var(--jelly-ease);filter:drop-shadow(0 1px 1px rgba(0,0,0,.35))}
.pw.on{color:var(--tx)}.pw.on .pb{box-shadow:0 0 0 3px var(--ac),0 5px 0 rgba(0,0,0,.12);transform:scale(1.08)}.pw.on .pb svg{opacity:1;transform:none}
.pw.down .pb{transform:scale(.88)}
.pats{display:flex;gap:9px;flex-wrap:wrap}
.pat{height:40px;padding:0 16px;border-radius:99px;border:2px solid var(--line);background:var(--card);box-shadow:0 3px 0 var(--jelly);font-weight:800;font-size:14px;color:var(--tx2);transition:transform .24s var(--jelly-ease),box-shadow .2s,background .2s}
.pat.on{background:var(--tr);border-color:var(--tr-line);color:var(--tr-ink);box-shadow:0 3px 0 var(--tr-jelly)}
.pat.down,.pat:active{transform:translateY(3px) scale(.96);box-shadow:0 0 0 var(--jelly)}

/* ================= DOCK ================= */
#dock{position:fixed;left:0;right:0;bottom:calc(env(safe-area-inset-bottom) + 12px);margin:0 auto;width:min(calc(100% - 28px),440px);height:72px;z-index:40;display:flex;gap:4px;padding:6px;
 background:color-mix(in srgb,var(--card) 94%,transparent);backdrop-filter:blur(10px);-webkit-backdrop-filter:blur(10px);border:2px solid var(--line);border-radius:99px;box-shadow:0 5px 0 var(--jelly),0 16px 26px rgba(120,90,60,.10)}
#dock a{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;border-radius:99px;font-size:10.5px;font-weight:900;color:var(--tx2);cursor:pointer;user-select:none;-webkit-user-select:none;transition:background .28s var(--silk-ease),color .25s,transform .25s var(--jelly-ease)}
#dock a.on{background:var(--acs);color:var(--ac);transform:translateY(-1px)}
#dock .di{display:block;line-height:0}#dock .di svg{width:26px;height:26px;transition:transform .25s var(--jelly-ease)}
#dock a.on .di svg{fill:color-mix(in srgb,var(--ac) 22%,transparent);transform:scale(1.06)}
#dock a.hop .di{animation:dockHop .62s var(--jelly-ease)}
@media (hover:hover){#dock a:hover .di{animation:dockHop .62s var(--jelly-ease)}}

/* ================= BẢNG CHỌN / TOAST ================= */
#sheetwrap{position:fixed;inset:0;z-index:100;display:none}#scrim{position:absolute;inset:0;background:var(--scrim);backdrop-filter:blur(3px);-webkit-backdrop-filter:blur(3px)}
#sheet{position:absolute;left:12px;right:12px;bottom:calc(env(safe-area-inset-bottom) + 12px);max-width:500px;margin:0 auto;touch-action:none}
.box{border-radius:30px;padding:10px 14px 14px;margin-bottom:10px}
.box .grab{width:44px;height:6px;border-radius:9px;background:var(--line);margin:2px auto 10px}
.box .st{text-align:center;font:800 20px var(--fh)}.box .sm{text-align:center;color:var(--tx2);font-weight:700;font-size:14px;padding:4px 8px 12px;white-space:pre-line}
.sbtn{display:flex;align-items:center;justify-content:center;width:100%;height:52px;margin-top:9px;border-radius:99px;font:800 16px var(--font);border:2px solid var(--tr-line);background:var(--tr);color:var(--tr-ink);box-shadow:0 4px 0 var(--tr-jelly);transition:transform .24s var(--jelly-ease),box-shadow .2s}
.sbtn.red{background:var(--pk);border-color:var(--pk-line);color:var(--pk-ink);box-shadow:0 4px 0 var(--pk-jelly)}
.sbtn.down,.sbtn:active{transform:translateY(4px) scale(.97);box-shadow:0 0 0 transparent}
.box.cancel{padding:8px 14px 12px;margin-bottom:0}.box.cancel .sbtn{background:var(--card);border-color:var(--line);color:var(--tx);box-shadow:0 4px 0 var(--jelly);margin-top:0}
#toast{position:fixed;top:calc(env(safe-area-inset-top) + 10px);left:50%;transform:translateX(-50%);z-index:120;display:none;border-radius:99px;padding:12px 22px;font-weight:800;font-size:14.5px;max-width:92vw;text-align:center;
 background:var(--bt);color:var(--bt-ink);border:2px solid var(--bt-line);box-shadow:0 4px 0 var(--bt-jelly),0 10px 24px rgba(120,90,60,.12)}

/* ================= HẠT TIM / LẤP LÁNH ================= */
.kspark{position:fixed;pointer-events:none;z-index:140;font-size:16px;line-height:1;user-select:none;will-change:transform,opacity}

/* ================= ĐĂNG NHẬP ================= */
.login{max-width:390px;margin:6vh auto 0;border-radius:34px;padding:24px 24px 28px;text-align:center}
.login.shake{animation:cuteShake .45s ease-out}
.login .mascot{width:150px;margin:0 auto 4px}
.login h2{margin:0 0 2px;font:800 28px var(--fh)}.login .mu{font-weight:700;font-size:14.5px;margin-bottom:18px}
.pw-wrap{position:relative}
.login input{width:100%;height:52px;border-radius:99px;border:2px solid var(--line);outline:0;padding:0 48px;font:800 16px var(--font);text-align:center;color:var(--tx);background:var(--field);transition:border-color .22s,box-shadow .22s}
.login input:focus{border-color:var(--ac);box-shadow:0 0 0 4px var(--acs)}
.pw-eye{position:absolute;right:10px;top:50%;transform:translateY(-50%);width:36px;height:36px;border-radius:99px;display:flex;align-items:center;justify-content:center;color:var(--tx2);font-size:16px}
.pw-eye:hover{background:var(--off)}
.login .btn{width:100%;margin-top:14px;height:52px}.login .err{padding:10px 0 0}

@media (prefers-reduced-motion:reduce){
 *,*::before,*::after{animation-duration:.01ms!important;animation-iteration-count:1!important;transition-duration:.01ms!important}
}
</style>
</head>
<body>
<header id="top"><div id="tl"></div><div id="tt"></div><div id="tr"></div></header>
<main id="app"></main>
<nav id="dock" style="display:none"></nav>
<div id="sheetwrap"><div id="scrim"></div><div id="sheet"></div></div>
<div id="toast"></div>
<script>
"use strict";
const $ = (s, r) => (r || document).querySelector(s), $$ = (s, r) => Array.from((r || document).querySelectorAll(s));
const app = $("#app");
const esc = s => String(s == null ? "" : s).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const STATE = {STOPPED: ["Đã dừng", "n"], STARTING: ["Đang khởi động", "bt"], OFFLINE: ["Đang theo dõi", "mt"], LIVE: ["ĐANG LIVE", "pk"], ERROR: ["Lỗi", "er"]};

/* ---------- icon nét tròn ---------- */
const I = {
  back:'<path d="M15 5l-7 7 7 7"/>', plus:'<path d="M12 5v14M5 12h14"/>', up:'<path d="M12 16V4M7.2 8.8L12 4l4.8 4.8M5 14.5V18a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-3.5"/>',
  down:'<path d="M12 4v12M7.2 11.2L12 16l4.8-4.8M5 14.5V18a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-3.5"/>', trash:'<path d="M4.5 7h15M9.5 7V4.8h5V7M6.5 7l.9 12.2h9.2L17.5 7"/>',
  play:'<path d="M8 5.5v13l11-6.5z" fill="currentColor"/>', stop:'<rect x="6.5" y="6.5" width="11" height="11" rx="3" fill="currentColor" stroke="none"/>',
  term:'<path d="M7 9.5l3 2.5-3 2.5M12.5 15H17"/><rect x="3.5" y="4.5" width="17" height="15" rx="3.5"/>',
  restart:'<path d="M19 12a7 7 0 1 1-2.1-5M19 4.5V8h-3.5"/>', ext:'<path d="M14 5h5v5M19 5l-8 8M18 14v4a1.5 1.5 0 0 1-1.5 1.5h-10A1.5 1.5 0 0 1 5 18V8a1.5 1.5 0 0 1 1.5-1.5H10"/>',
  check:'<path d="M5 12.5l4.5 4.5L19 7.5"/>', palette:'<path d="M12 3.5a8.5 8.5 0 1 0 0 17c1.4 0 2-.9 2-1.8 0-1.3-1.2-1.5-1.2-2.8 0-1 .8-1.7 1.8-1.7H17a3.5 3.5 0 0 0 3.5-3.5C20.5 6.6 16.8 3.5 12 3.5z"/><circle cx="8" cy="11" r="1.1" fill="currentColor"/><circle cx="11" cy="7.5" r="1.1" fill="currentColor"/><circle cx="15.5" cy="8.5" r="1.1" fill="currentColor"/>',
  install:'<path d="M12 3.5v11.5M7.5 10.5L12 15l4.5-4.5M5 18.5h14"/>'
};
const ic = (n, c) => `<svg class="ic ${c || ""}" viewBox="0 0 24 24">${I[n]}</svg>`;
const DOCK = [
  ["dash", "Chính", '<rect x="4" y="4" width="7" height="7" rx="2.5"/><rect x="13" y="4" width="7" height="7" rx="2.5"/><rect x="4" y="13" width="7" height="7" rx="2.5"/><rect x="13" y="13" width="7" height="7" rx="2.5"/>'],
  ["groups", "Nhóm", '<path d="M12 20.5s-7.5-4.4-7.5-10A4.3 4.3 0 0 1 12 7.8a4.3 4.3 0 0 1 7.5 2.7c0 5.6-7.5 10-7.5 10z"/>'],
  ["rec", "Bản quay", '<rect x="3.5" y="5.5" width="13" height="13" rx="3.5"/><path d="M16.5 10.5l4-2.3v7.6l-4-2.3"/>'],
  ["logs", "Nhật ký", '<rect x="5" y="3.5" width="14" height="17" rx="3"/><path d="M9 9h6M9 13h6M9 17h3"/>'],
  ["stream", "Stream", '<rect x="3.5" y="4.5" width="17" height="15" rx="3.5"/><path d="M7.5 10l3 2.5-3 2.5M13 15h3.5"/>'],
  ["settings", "Cài đặt", '<circle cx="12" cy="12" r="3.2"/><path d="M12 3.5v2.2M12 18.3v2.2M3.5 12h2.2M18.3 12h2.2M6 6l1.6 1.6M16.4 16.4L18 18M6 18l1.6-1.6M16.4 7.6L18 6"/>']
];

/* ---------- sticker + linh vật ---------- */
const S = {
  tv:'<svg viewBox="0 0 32 32"><rect x="4" y="8" width="24" height="17" rx="5" fill="#fff" stroke="currentColor" stroke-width="2.4"/><path d="M11 4l5 4 5-4" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/><path d="M12 14.5c0-1.5 2-2 3-.7 1-1.3 3-.8 3 .7 0 2-3 3.8-3 3.8s-3-1.8-3-3.8z" fill="currentColor"/></svg>',
  bolt:'<svg viewBox="0 0 32 32"><path d="M18 3L7 18h8l-2 11 12-17h-8z" fill="#FFD76B" stroke="#C86D1F" stroke-width="2.2" stroke-linejoin="round"/></svg>',
  live:'<svg class="live-wave" viewBox="0 0 32 32"><circle cx="16" cy="16" r="4.4" fill="#D94E67"/><path d="M9.5 9.5a9.2 9.2 0 0 0 0 13M22.5 9.5a9.2 9.2 0 0 1 0 13M5.2 5.2a15 15 0 0 0 0 21.6M26.8 5.2a15 15 0 0 1 0 21.6" fill="none" stroke="#D94E67" stroke-width="2.4" stroke-linecap="round"/></svg>',
  heart:'<svg viewBox="0 0 32 32" class="heart"><path d="M16 27s-10-5.8-10-13.4A5.6 5.6 0 0 1 16 10.4a5.6 5.6 0 0 1 10 3.2C26 21.2 16 27 16 27z" fill="#FF8FA3" stroke="#D94E67" stroke-width="2.3" stroke-linejoin="round"/></svg>',
  star:'<svg viewBox="0 0 32 32"><path d="M16 4l3.4 7.2 7.8 1-5.7 5.4 1.5 7.8L16 21.5l-7 3.9 1.5-7.8-5.7-5.4 7.8-1z" fill="#7ED6AC" stroke="#1E825C" stroke-width="2.2" stroke-linejoin="round"/></svg>',
  dot:'<svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="6" fill="#D6CCBF" stroke="#B9A999" stroke-width="2.2"/></svg>',
  warn:'<svg viewBox="0 0 32 32"><circle cx="16" cy="16" r="11" fill="#FFD9C7" stroke="#C2410C" stroke-width="2.2"/><path d="M16 10v7M16 21v.5" stroke="#C2410C" stroke-width="2.8" stroke-linecap="round"/></svg>',
  book:'<svg viewBox="0 0 32 32"><rect x="6" y="4" width="20" height="24" rx="4" fill="#fff" stroke="currentColor" stroke-width="2.4"/><path d="M11 11h10M11 16h10M11 21h6" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"/><path d="M6 9h-2M6 16h-2M6 23h-2" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"/></svg>',
  pal:'<svg viewBox="0 0 32 32"><path d="M16 4.5a11.5 11.5 0 1 0 0 23c1.9 0 2.7-1.2 2.7-2.4 0-1.8-1.6-2-1.6-3.8 0-1.4 1.1-2.3 2.4-2.3H22a5 5 0 0 0 5-5C27 8.6 22.2 4.5 16 4.5z" fill="#fff" stroke="currentColor" stroke-width="2.4"/><circle cx="10.5" cy="14.5" r="1.8" fill="#D94E67"/><circle cx="15" cy="9.5" r="1.8" fill="#1E825C"/><circle cx="21" cy="11" r="1.8" fill="#C86D1F"/></svg>',
  term:'<svg viewBox="0 0 32 32"><rect x="4" y="6" width="24" height="20" rx="5" fill="#fff" stroke="currentColor" stroke-width="2.4"/><path d="M10 13l4 3.2-4 3.2M17 20h5" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  folder:'<svg viewBox="0 0 32 32"><path d="M16 27s-10-5.8-10-13.4A5.6 5.6 0 0 1 16 10.4a5.6 5.6 0 0 1 10 3.2C26 21.2 16 27 16 27z" fill="#fff" stroke="currentColor" stroke-width="2.4" stroke-linejoin="round"/></svg>'
};
const MASCOT = `<svg viewBox="0 0 120 104"><g stroke-linejoin="round" stroke-linecap="round">
 <g class="ear-l"><path d="M26 44L29 14l20 14z" fill="#FFD9B8" stroke="#D9A576" stroke-width="2.6"/><path d="M32 36l1.6-12 9 6.4z" fill="#FFB3C1"/></g>
 <g class="ear-r"><path d="M94 44L91 14 71 28z" fill="#FFD9B8" stroke="#D9A576" stroke-width="2.6"/><path d="M88 36l-1.6-12-9 6.4z" fill="#FFB3C1"/></g>
 <ellipse cx="60" cy="46" rx="36" ry="29" fill="#FFE8CF" stroke="#D9A576" stroke-width="2.6"/>
 <ellipse class="eye" cx="46" cy="46" rx="3.8" ry="4.8" fill="#4B3B31"/><ellipse class="eye" cx="74" cy="46" rx="3.8" ry="4.8" fill="#4B3B31"/>
 <circle cx="47.4" cy="44.2" r="1.2" fill="#fff"/><circle cx="75.4" cy="44.2" r="1.2" fill="#fff"/>
 <ellipse class="blush" cx="35" cy="55" rx="6.5" ry="3.8" fill="#FFAFC0"/><ellipse class="blush" cx="85" cy="55" rx="6.5" ry="3.8" fill="#FFAFC0"/>
 <path d="M57 52.5h6l-3 3.2z" fill="#E88CA0" stroke="#E88CA0" stroke-width="1.5"/><path d="M60 55.7v1.5M60 57.2q-3.5 3.6-6.6 .6M60 57.2q3.5 3.6 6.6 .6" fill="none" stroke="#4B3B31" stroke-width="2"/>
 <path d="M22 50l-9-2M22 55l-9 2M98 50l9-2M98 55l9 2" stroke="#D9A576" stroke-width="2" fill="none"/>
 <rect x="22" y="66" width="76" height="30" rx="8" fill="#F3EFFE" stroke="#BFB0EA" stroke-width="2.6"/>
 <rect x="28" y="71" width="64" height="20" rx="5" fill="#fff" stroke="#DDD3F7" stroke-width="2"/>
 <path class="heart" d="M60 87s-8-4.4-8-9.6a4.2 4.2 0 0 1 8-1.8 4.2 4.2 0 0 1 8 1.8c0 5.2-8 9.6-8 9.6z" fill="#FF8FA3"/>
 <rect x="14" y="94" width="92" height="8" rx="4" fill="#E9E2F7" stroke="#BFB0EA" stroke-width="2.4"/>
 <ellipse cx="38" cy="68" rx="10" ry="6.4" fill="#FFE8CF" stroke="#D9A576" stroke-width="2.4"/><ellipse cx="82" cy="68" rx="10" ry="6.4" fill="#FFE8CF" stroke="#D9A576" stroke-width="2.4"/>
 </g><path class="spark" d="M104 20l2 5 5 2-5 2-2 5-2-5-5-2 5-2z" fill="#FFD76B"/><path class="spark b" d="M10 30l1.6 4 4 1.6-4 1.6-1.6 4-1.6-4-4-1.6 4-1.6z" fill="#FFB3C1"/></svg>`;
const stateIcon = g => g.state === "LIVE" && g.running ? S.heart : g.state === "ERROR" ? S.warn : g.running ? S.star : S.dot;

/* ================= ENGINE ANIMATION CUTE (MỚI HOÀN TOÀN) ================= */
const REDUCE = matchMedia("(prefers-reduced-motion: reduce)").matches;
const JELLY = "cubic-bezier(.34, 1.56, .64, 1)";
const PLUSH = "cubic-bezier(.22, 1.38, .36, 1)";

function jellyAnim(el, kf, opts) {
  opts = opts || {};
  if (REDUCE || !el || !el.animate) return {finished: Promise.resolve(), cancel() {}};
  try {
    return el.animate(kf, {
      duration: opts.d || 460,
      easing: opts.e || JELLY,
      fill: opts.fill || "both",
      delay: opts.delay || 0
    });
  } catch (e) {
    return {finished: Promise.resolve(), cancel() {}};
  }
}

function staggerIn(nodes, step) {
  const s = step || 48;
  nodes.forEach((n, i) => {
    const a = jellyAnim(n, [
      {opacity: 0, transform: "translateY(22px) scale(.9)"},
      {opacity: 1, transform: "translateY(0) scale(1)"}
    ], {delay: Math.min(i, 10) * s, d: 520, e: JELLY, fill: "backwards"});
    if (n.classList && n.classList.contains("chip")) {
      a.finished.then(() => n.classList.add("ready")).catch(() => n.classList.add("ready"));
    }
  });
}

function viewTransition(kind) {
  if (kind === "push") {
    jellyAnim(app, [{opacity: 0, transform: "translateX(36px) scale(.97)"}, {opacity: 1, transform: "none"}], {d: 440, e: PLUSH, fill: "backwards"});
  } else if (kind === "pop") {
    jellyAnim(app, [{opacity: 0, transform: "translateX(-30px) scale(.97)"}, {opacity: 1, transform: "none"}], {d: 420, e: PLUSH, fill: "backwards"});
  } else {
    jellyAnim(app, [{opacity: 0, transform: "translateY(14px) scale(.96)"}, {opacity: 1, transform: "none"}], {d: 400, e: PLUSH, fill: "backwards"});
  }
}

function sparkleBurst(x, y, glyphs) {
  if (REDUCE) return;
  const list = glyphs || ["✨", "💖", "🌸", "⭐", "🐾"];
  for (let i = 0; i < 6; i++) {
    const sp = document.createElement("span");
    sp.className = "kspark";
    sp.textContent = list[i % list.length];
    sp.style.left = x + "px";
    sp.style.top = y + "px";
    document.body.appendChild(sp);
    const ang = (-Math.PI / 2) + (Math.random() - 0.5) * 2.3;
    const dist = 36 + Math.random() * 44;
    const dx = Math.cos(ang) * dist;
    const dy = Math.sin(ang) * dist - 14;
    const rot = (Math.random() - 0.5) * 90;
    const a = jellyAnim(sp, [
      {transform: "translate(-50%,-50%) scale(.3) rotate(0deg)", opacity: 1},
      {transform: `translate(calc(-50% + ${dx * 0.6}px), calc(-50% + ${dy * 0.6}px)) scale(1.15) rotate(${rot * 0.6}deg)`, opacity: 1, offset: 0.45},
      {transform: `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) scale(.5) rotate(${rot}deg)`, opacity: 0}
    ], {d: 720 + Math.random() * 200, e: "cubic-bezier(.2,.8,.3,1)", fill: "forwards"});
    a.finished.then(() => sp.remove()).catch(() => sp.remove());
  }
}

/* ================= PWA (CÀI VÀO MÀN HÌNH CHÍNH) ================= */
let deferredInstall = null;
const PWA_DISMISS_KEY = "nw_pwa_dismiss_v1";
const isStandalone = () => matchMedia("(display-mode: standalone)").matches || navigator.standalone === true;
const isIOS = () => /iPhone|iPad|iPod/i.test(navigator.userAgent);

window.addEventListener("beforeinstallprompt", e => {
  e.preventDefault();
  deferredInstall = e;
  if (tab === "dash" && !editing && !$("#pwa_ban") && !isStandalone()) refreshDash(false);
});
window.addEventListener("appinstalled", () => {
  deferredInstall = null;
  const b = $("#pwa_ban"); if (b) b.remove();
  toast("Đã cài NekoRecord vào màn hình chính! 🎉", 2800);
});

async function triggerInstall() {
  if (deferredInstall) {
    deferredInstall.prompt();
    const res = await deferredInstall.userChoice.catch(() => ({}));
    if (res && res.outcome === "accepted") deferredInstall = null;
    return;
  }
  if (isIOS()) {
    await choose(
      "Cài vào iPhone / iPad 📱",
      "1. Mở trang này bằng Safari.\n2. Bấm nút Chia sẻ (biểu tượng ô vuông mũi tên lên) ở thanh dưới cùng.\n3. Chọn “Thêm vào Màn hình chính” (Add to Home Screen) rồi bấm Thêm nhé 🐾",
      [{t: "Mình hiểu rồi", v: true}]
    );
    return;
  }
  await choose(
    "Cài ứng dụng (PWA) 📱",
    "Mở menu (⋮) của trình duyệt Chrome / Edge rồi chọn “Cài đặt ứng dụng” hoặc “Thêm vào màn hình chính” để mở app toàn màn hình nhé 🌸",
    [{t: "Đã rõ", v: true}]
  );
}

function pwaBannerHtml() {
  if (isStandalone()) return "";
  try { if (localStorage.getItem(PWA_DISMISS_KEY) === "1") return ""; } catch (e) {}
  if (!deferredInstall && !isIOS()) return "";
  return `<div class="pwa-bar" id="pwa_ban">
    <span class="pi"><img src="/icon-192.png" alt="NW"></span>
    <div class="pt"><b>Cài NekoRecord ra màn hình chính</b><small>${deferredInstall ? "Chạm để cài như app thật, mở siêu nhanh ✨" : "Thêm vào màn hình chính để mở toàn màn hình 📱"}</small></div>
    <button type="button" class="btn s p" id="pwa_go">${ic("install")}Cài ngay</button>
    <button type="button" class="px" id="pwa_x" aria-label="Đóng">✕</button>
  </div>`;
}

/* ================= GIAO DIỆN: chủ đề màu + họa tiết ================= */
const THEMES = [["cream", "Kem Sữa", "#FFE9C7"], ["peach", "Hồng Đào", "#FFC4BD"], ["matcha", "Xanh Matcha", "#BFE0A6"], ["taro", "Tím Khoai", "#D5C7F6"], ["butter", "Vàng Bơ", "#FFE08A"], ["soda", "Kem Soda", "#B7E1F3"], ["cocoa", "Cacao Đêm", "#5A463C"]];
const PATS = [["dots", "Chấm bi"], ["grid", "Ô vuông"], ["none", "Trơn"]];
const UI_KEY = "nw_ui_v2", UI_DEF = {theme: "cream", pat: "dots"};
let ui = Object.assign({}, UI_DEF);
try { Object.assign(ui, JSON.parse(localStorage.getItem(UI_KEY) || "{}")); } catch (e) {}
if (!THEMES.some(t => t[0] === ui.theme)) ui.theme = "cream"; if (!PATS.some(t => t[0] === ui.pat)) ui.pat = "dots";
const saveUI = () => { try { localStorage.setItem(UI_KEY, JSON.stringify(ui)); return true; } catch (e) { return false; } };
function applyUI() {
  const R = document.documentElement; R.dataset.theme = ui.theme; R.dataset.pat = ui.pat; R.style.colorScheme = ui.theme === "cocoa" ? "dark" : "light";
  $("#tcol").content = getComputedStyle(R).getPropertyValue("--bg").trim() || "#FFFDF9";
}

/* ================= THANH TRÊN ================= */
let slGid = "", slView = "both", slAfter = {streamlink: 0, ffmpeg: 0};
const SL_KINDS = ["streamlink", "ffmpeg"], SL_MAX = 100;
let pinTitle = false, tab = "dash", timer = null, st = null, skew = 0, schema = null, logAfter = 0, logTag = "", editing = null, tgData = [], barSave = null;
const themeBtn = () => `<button class="gbtn pr" data-bar="theme" aria-label="Đổi màu chủ đề">${ic("palette")}</button>`;
function setBar(o) {
  $("#tl").innerHTML = o.left || ""; $("#tr").innerHTML = o.right !== undefined ? o.right : themeBtn();
  $("#tt").textContent = o.title || ""; pinTitle = !!o.pin; onScroll();
  jellyAnim($("#top"), [{opacity: 0, transform: "translateY(-12px)"}, {opacity: 1, transform: "none"}], {d: 380, e: PLUSH, fill: "backwards"});
}
function onScroll() { const y = window.scrollY; document.body.classList.toggle("scrolled", y > 4); $("#tt").classList.toggle("show", pinTitle || y > 46); }
addEventListener("scroll", onScroll, {passive: true});
document.addEventListener("click", e => {
  const b = e.target.closest("[data-bar]"); if (!b) return; const k = b.dataset.bar;
  if (k === "theme") {
    const i = THEMES.findIndex(t => t[0] === ui.theme), n = THEMES[(i + 1) % THEMES.length];
    ui.theme = n[0]; saveUI(); applyUI();
    const r = b.getBoundingClientRect(); sparkleBurst(r.left + r.width / 2, r.top + r.height / 2, ["🎨", "✨", "🌸"]);
    toast("Màu chủ đề: " + n[1] + " 🎨", 1500);
    if (tab === "settings" && $("#uic")) bindUI(true);
  }
  else if (k === "back") { editing = null; pageGroups("pop"); }
  else if (k === "save") barSave && barSave(false);
  else if (k === "clear") { $("#log") && ($("#log").innerHTML = ""); }
  else if (k === "dl") { location.href = "/api/logs.txt?tag=" + encodeURIComponent(logTag); }
  else if (k === "slclear") { $$(".plog").forEach(b => b.innerHTML = ""); $$("[id^=plc_]").forEach(c => c.textContent = "0/" + SL_MAX + " dòng"); }
  else if (k === "sldl") { if (slGid) location.href = "/api/proclog.txt?id=" + encodeURIComponent(slGid); }
});
document.addEventListener("pointerdown", e => {
  const t = e.target.closest(".pr,.btn,.gbtn,.sbtn,.arow,.gcard,.pw,.pat"); if (!t) return;
  t.classList.add("down"); if (navigator.vibrate && t.matches(".btn,.gbtn,.sw")) navigator.vibrate(6);
  const up = () => { t.classList.remove("down"); removeEventListener("pointerup", up); removeEventListener("pointercancel", up); };
  addEventListener("pointerup", up); addEventListener("pointercancel", up);
}, {passive: true});

/* ================= DOCK ================= */
function buildDock() {
  const nav = $("#dock");
  nav.innerHTML = DOCK.map(([k, t, p]) => `<a data-t="${k}"><span class="di"><svg class="ic" viewBox="0 0 24 24">${p}</svg></span><span>${t}</span></a>`).join("");
  nav.onclick = e => {
    const a = e.target.closest("a"); if (!a) return;
    a.classList.remove("hop"); void a.offsetWidth; a.classList.add("hop");
    a.onanimationend = () => a.classList.remove("hop");
    if (a.dataset.t !== tab || editing) go(a.dataset.t);
  };
}
const markDock = () => $$("#dock a").forEach(a => a.classList.toggle("on", a.dataset.t === tab));

/* ================= TIỆN ÍCH ================= */
let tt = 0;
function toast(m, ms) {
  const t = $("#toast"); t.textContent = m; t.style.display = "block";
  t.getAnimations && t.getAnimations().forEach(a => a.cancel());
  jellyAnim(t, [
    {transform: "translate(-50%,-36px) scale(.7)", opacity: 0},
    {transform: "translate(-50%,0) scale(1)", opacity: 1}
  ], {d: 440, e: JELLY});
  clearTimeout(tt);
  tt = setTimeout(async () => {
    const a = jellyAnim(t, [
      {transform: "translate(-50%,0) scale(1)", opacity: 1},
      {transform: "translate(-50%,-24px) scale(.8)", opacity: 0}
    ], {d: 260, e: "ease-in"});
    await a.finished.catch(() => {});
    t.style.display = "none";
  }, ms || 2600);
}

function choose(title, msg, btns) {
  return new Promise(res => {
    const w = $("#sheetwrap"), sh = $("#sheet"), sc = $("#scrim");
    sh.innerHTML = `<div class="box"><div class="grab"></div><div class="st">${esc(title)}</div><div class="sm">${esc(msg)}</div>` +
      btns.map((x, i) => `<button class="sbtn ${x.c === "d" ? "red" : ""}" data-i="${i}">${esc(x.t)}</button>`).join("") +
      `</div><div class="box cancel"><button class="sbtn" data-i="-1">Huỷ</button></div>`;
    [sh, sc].forEach(n => n.getAnimations().forEach(a => a.cancel())); sh.style.transform = ""; w.style.display = "block";
    jellyAnim(sc, [{opacity: 0}, {opacity: 1}], {d: 240, e: "ease-out"});
    jellyAnim(sh, [{transform: "translateY(105%) scale(.96)"}, {transform: "none"}], {d: 520, e: PLUSH});
    let done = false;
    const close = async v => {
      if (done) return; done = true;
      const cur = getComputedStyle(sh).transform;
      const a = jellyAnim(sh, [{transform: cur === "none" ? "none" : cur}, {transform: "translateY(112%)"}], {d: 250, e: "cubic-bezier(.5,0,.9,.5)"});
      jellyAnim(sc, [{opacity: 1}, {opacity: 0}], {d: 220, e: "ease-out"});
      await a.finished.catch(() => {});
      w.style.display = "none"; res(v);
    };
    sh.onclick = e => { const b = e.target.closest("[data-i]"); if (b) { const i = +b.dataset.i; close(i < 0 ? null : btns[i].v); } };
    sc.onclick = () => close(null);
    let dy = null, y0 = 0;
    sh.onpointerdown = e => { if (e.target.closest(".sbtn")) return; y0 = e.clientY; dy = 0; sh.getAnimations().forEach(a => a.cancel()); sh.setPointerCapture(e.pointerId); };
    sh.onpointermove = e => { if (dy === null) return; const raw = e.clientY - y0; dy = raw < 0 ? raw * 0.2 : raw; sh.style.transform = `translateY(${dy}px)`; };
    sh.onpointerup = sh.onpointercancel = () => {
      if (dy === null) return; const d = dy; dy = null; sh.style.transform = "";
      if (d > 88) { jellyAnim(sh, [{transform: `translateY(${d}px)`}, {transform: "translateY(112%)"}], {d: 200, e: "ease-in"}); close(null); }
      else jellyAnim(sh, [{transform: `translateY(${d}px)`}, {transform: "none"}], {d: 380, e: JELLY});
    };
  });
}

const errs = j => (j && j.errors) ? j.errors.join("\n") : null;
const debounce = (fn, ms) => { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; };
async function api(path, body) {
  const opt = {credentials: "same-origin"};
  if (body !== undefined) { opt.method = "POST"; opt.headers = {"Content-Type": "application/json", "X-NW": "1"}; opt.body = JSON.stringify(body); }
  let r; try { r = await fetch(path, opt); } catch (e) { toast("Mất kết nối tới máy chủ 😿"); throw e; }
  if (r.status === 401 && path !== "/api/login") { showLogin(); throw new Error("auth"); }
  let j = {}; try { j = await r.json(); } catch (e) {} return j;
}
const secH = (t, i) => `<div class="sec"><i class="sd c${i % 4}"></i>${esc(t)}</div>`;
const pageHead = (t, sticker, cls, sub) => `<div class="ph"><h1 class="lt">${esc(t)}</h1><span class="stk ${cls}">${sticker}</span></div>${sub ? `<div class="psub">${sub}</div>` : ""}`;

/* ---- biểu mẫu (các ô nhập xuống riêng 1 dòng, tách hẳn khỏi chú thích) ---- */
const swHtml = (id, on) => `<span class="sw"><input type="checkbox" id="${id}" ${on ? "checked" : ""}><i></i></span>`;
function fileOpts(kind, val, req, files) {
  const list = (files[kind] || []).slice(); if (val && !list.some(o => o[0] === val)) list.unshift([val, val + " (ngoài thư mục)"]);
  return ((req && val) ? "" : `<option value="">${req ? "Chọn file…" : "Không dùng"}</option>`) + list.map(o => `<option value="${esc(o[0])}" ${o[0] === val ? "selected" : ""}>${esc(o[1])}</option>`).join("");
}
function frow(f, val, pre, files) {
  const id = pre + f.k, lab = `<label class="fl" for="${id}">${esc(f.label)}</label>`, hn = f.hint ? `<div class="hint">${esc(f.hint)}</div>` : "";
  if (f.type === "switch") return `<div class="frow">${lab}<span class="ctl">${swHtml(id, val)}</span>${hn}</div>`;
  if (f.type === "text") return `<div class="frow stack">${lab}${hn}<div class="ctl"><textarea class="tbox ${/cmd/.test(f.k) ? "cmd" : ""}" id="${id}" rows="${f.rows || 4}" autocapitalize="off" spellcheck="false">${esc(val)}</textarea></div></div>`;
  if (f.type === "select") return `<div class="frow stack">${lab}${hn}<div class="ctl"><div class="selw"><select id="${id}">${f.opts.map(o => `<option value="${esc(o[0])}" ${String(val) === o[0] ? "selected" : ""}>${esc(o[1])}</option>`).join("")}</select></div></div></div>`;
  if (f.type === "file") return `<div class="frow stack">${lab}${hn}<div class="ctl"><div class="selw"><select id="${id}" data-fk="${f.files}" data-req="${f.req ? 1 : 0}">${fileOpts(f.files, val || "", f.req, files)}</select></div><button type="button" class="gbtn xs" data-up="${f.files}" data-for="${id}" aria-label="Tải lên">${ic("up")}</button></div></div>`;
  if (f.type === "combo") return `<div class="frow stack">${lab}${hn}<div class="ctl"><input type="text" id="${id}" list="${id}_l" value="${esc(val)}" autocapitalize="off" autocomplete="off" spellcheck="false"><datalist id="${id}_l">${f.opts.map(o => `<option value="${esc(o[0])}">`).join("")}</datalist></div></div>`;
  return `<div class="frow stack">${lab}${hn}<div class="ctl"><input type="${f.type === "int" ? "number" : "text"}" id="${id}" value="${esc(val)}" ${f.type === "int" ? 'inputmode="numeric"' : 'autocapitalize="off" autocomplete="off" spellcheck="false"'}></div></div>`;
}
function readCtl(f, pre, root) { const el = $("#" + pre + f.k, root); if (!el) return undefined; return f.type === "switch" ? el.checked : el.value; }

/* ---- tải file lên ---- */
document.addEventListener("click", e => {
  const b = e.target.closest("[data-up]"); if (!b) return;
  const kind = b.dataset.up, forId = b.dataset.for, inp = document.createElement("input");
  inp.type = "file"; inp.accept = ({token: ".json,application/json", cookies: ".txt,text/plain", thumb: "image/*", wm: ".png,image/png"})[kind] || "";
  inp.onchange = () => { if (inp.files[0]) doUpload(kind, forId, inp.files[0], false); }; inp.click();
});
async function doUpload(kind, forId, file, over) {
  toast("Đang tải lên… ☁️", 8000); let j = {};
  try { const r = await fetch(`/api/upload?kind=${kind}&name=${encodeURIComponent(file.name)}&overwrite=${over ? 1 : 0}`, {method: "POST", credentials: "same-origin", headers: {"X-NW": "1", "Content-Type": "application/octet-stream"}, body: file});
    if (r.status === 401) return showLogin(); j = await r.json(); } catch (e) { return toast("Tải lên thất bại 😿"); }
  if (j.exists) { const v = await choose("File đã có rồi nè", "“" + file.name + "” đã tồn tại trong thư mục. Ghi đè nhé?", [{t: "Ghi đè", v: true, c: "d"}]); return v ? doUpload(kind, forId, file, true) : toast("Đã huỷ"); }
  if (errs(j)) return toast(errs(j), 4500);
  const sc = await api("/api/schema"); schema.files = sc.files;
  $$(`select[data-fk="${kind}"]`).forEach(el => { const v = el.id === forId ? j.value : el.value; el.innerHTML = fileOpts(kind, v, el.dataset.req === "1", schema.files); el.value = v; });
  toast("✓ Đã tải lên " + file.name + " 🎉");
}

/* ================= ĐĂNG NHẬP ================= */
function showLogin() {
  clearInterval(timer); $("#dock").style.display = "none"; setBar({title: "", right: themeBtn()});
  app.innerHTML = `<div class="login card"><div class="mascot" id="lmas">${MASCOT}</div><h2>NekoRecord</h2><div class="mu">Nhập mật khẩu để vào phòng điều khiển nhé 🐾</div>
    <div class="pw-wrap"><input type="password" id="pw" placeholder="Mật khẩu" autocomplete="current-password"><button type="button" class="pw-eye" id="pweye" aria-label="Hiện mật khẩu">👁️</button></div>
    <div class="err" id="le"></div><button class="btn p" id="lb">Đăng nhập</button></div>`;
  $("#pweye").onclick = () => { const i = $("#pw"), show = i.type === "password"; i.type = show ? "text" : "password"; $("#pweye").textContent = show ? "🙈" : "👁️"; };
  const go2 = async () => {
    const j = await api("/api/login", {password: $("#pw").value});
    if (j.ok) { const r = $("#lb").getBoundingClientRect(); sparkleBurst(r.left + r.width / 2, r.top, ["💖", "✨", "🐾"]); start(); }
    else {
      $("#le").textContent = (errs(j) || "Không đăng nhập được") + " 🥺";
      const box = $(".login"); box.classList.remove("shake"); void box.offsetWidth; box.classList.add("shake");
    }
  };
  $("#lb").onclick = go2; $("#pw").onkeydown = e => { if (e.key === "Enter") go2(); };
  jellyAnim($(".login"), [{opacity: 0, transform: "translateY(32px) scale(.9)"}, {opacity: 1, transform: "none"}], {d: 520, e: JELLY, fill: "backwards"});
}
function start() { $("#dock").style.display = "flex"; if (!$("#dock a")) buildDock(); go(tab, true); }
function go(t, first) {
  tab = t; editing = null; clearInterval(timer); clearInterval(window._tick); barSave = null; window.scrollTo(0, 0); markDock();
  ({dash: pageDash, groups: pageGroups, logs: pageLogs, rec: pageRec, stream: pageStream, settings: pageSettings})[t]("tab");
}
const fmtEl = sec => { sec = Math.max(0, sec | 0); const h = sec / 3600 | 0, m = sec % 3600 / 60 | 0, s = sec % 60; return h + ":" + String(m).padStart(2, "0") + ":" + String(s).padStart(2, "0"); };

/* ================= 1. ĐIỀU KHIỂN ================= */
function reconcile(wrap, items, animateNew) {
  const old = new Map(Array.from(wrap.children).map(n => [n.dataset.key, n])), fresh = [];
  items.forEach((it, i) => {
    let n = old.get(it.key);
    if (!n || n._h !== it.html) { const d = document.createElement("div"); d.innerHTML = it.html.trim(); const nn = d.firstElementChild; nn.dataset.key = it.key; nn._h = it.html; if (n) wrap.replaceChild(nn, n); else fresh.push(nn); n = nn; }
    old.delete(it.key); const at = wrap.children[i]; if (at !== n) wrap.insertBefore(n, at || null);
  });
  old.forEach(n => n.remove()); if (animateNew) staggerIn(fresh, 55);
}
function headItems(groups, fn) {
  const on = groups.filter(g => g.enabled), off = groups.filter(g => !g.enabled), out = [];
  if (on.length && off.length) out.push({key: "hon", html: secH("Đang bật · " + on.length, 1)});
  on.forEach(g => out.push({key: g.id, html: fn(g)}));
  if (off.length) out.push({key: "hoff", html: secH("Đang ngủ · " + off.length, 3)});
  off.forEach(g => out.push({key: g.id, html: fn(g)}));
  return out;
}
const CHEERS = ["Meo~ cố lên nha! 🐾", "Bé đang canh live giúp bạn nè 👀", "Nhớ uống nước nhé 💧", "Hôm nay live thật nhiều nha ✨", "Ăn nhẹ chút rồi làm tiếp nè 🍪", "Thả tim cho bạn nè 💖"];
async function pageDash(kind) {
  setBar({title: "Điều khiển"});
  app.innerHTML = `${pageHead("Điều khiển", S.tv, "bt")}
  <div class="bento">
    ${pwaBannerHtml()}
    <div class="hero card bt"><div class="mascot" id="mascot">${MASCOT}</div><div class="say" id="saybox"><span id="say">Đang xem hệ thống…</span><small id="say2">Chạm bé mèo để nhận lời chúc nè</small></div></div>
    <div class="chip card mt"><span class="ci" style="border-color:var(--mt-line)">${S.bolt}</span><span class="cl">Đang chạy</span><b id="nrun">–</b></div>
    <div class="chip card pk"><span class="ci" style="border-color:var(--pk-line)">${S.live}</span><span class="cl">Đang LIVE</span><b id="nlive">–</b></div>
    <div class="row2"><button class="btn go" id="ba">${ic("play")}Chạy tất cả</button><button class="btn d" id="bs">${ic("stop")}Dừng tất cả</button></div>
  </div><div class="card grp" id="toolbox" style="display:none"><div class="frow stack"><b id="toolmsg">Đang tải công cụ…</b><div class="toolbar"><i id="toolfill"></i></div><div class="hint" id="toolsub"></div></div></div><div class="card grp" id="sysbox" style="display:none"><div class="frow"><b>🖥️ Máy &amp; tài nguyên</b></div><div class="frow mu" id="syscfg"></div><div class="frow" id="sysuse" style="gap:14px;justify-content:space-around"></div><div class="frow mu" id="sysdisk"></div></div><div id="cards"></div>`;
  viewTransition(kind);
  staggerIn($$(".ph,.pwa-bar,.hero,.chip,.row2"), 48);
  const pb = $("#pwa_go"), px = $("#pwa_x");
  if (pb) pb.onclick = triggerInstall;
  if (px) px.onclick = () => { try { localStorage.setItem(PWA_DISMISS_KEY, "1"); } catch (e) {} $("#pwa_ban").remove(); };
  $("#mascot").onclick = e => {
    const m = e.currentTarget;
    m.classList.remove("hop"); void m.offsetWidth; m.classList.add("hop");
    const sb = $("#saybox"); sb.classList.remove("pop"); void sb.offsetWidth; sb.classList.add("pop");
    $("#say2").textContent = CHEERS[Math.floor(Math.random() * CHEERS.length)];
    const r = m.getBoundingClientRect();
    sparkleBurst(r.left + r.width / 2, r.top + 22, ["💖", "🐾", "✨", "🌸"]);
  };
  $("#ba").onclick = async e => {
    const r = e.currentTarget.getBoundingClientRect(); sparkleBurst(r.left + r.width / 2, r.top, ["🚀", "✨", "⭐"]);
    await api("/api/action", {op: "start_all"}); toast("Đang chạy tất cả nhóm đang bật… 🚀"); setTimeout(refreshDash, 800);
  };
  $("#bs").onclick = async () => {
    const v = await choose("Dừng tất cả nhé?", "• Dừng giám sát: các stream đang live vẫn chạy ngầm.\n• Tắt luôn stream: ngắt luồng VÀ kết thúc live trên YouTube (đổi riêng tư theo cài đặt “khi hết live”).", [{t: "Dừng giám sát (giữ stream)", v: false}, {t: "Tắt luôn stream & kết thúc live", v: true, c: "d"}]);
    if (v === null) return; await api("/api/action", {op: "stop_all", kill: v}); toast("Đang dừng… 💤"); setTimeout(refreshDash, 1200);
  };
  await refreshDash(true); timer = setInterval(refreshDash, 3000); window._tick = setInterval(tickEl, 1000);
}
function sayFor(j) {
  if (j.groups.some(g => g.state === "ERROR" && g.running)) return "Có bé gặp lỗi rồi, mình xem nhật ký nha 🥺";
  if (j.live > 0) return `Có ${j.live} nhóm đang LIVE rực rỡ nè 🎉`;
  if (j.run > 0) return "Hệ thống đang chạy ngoan ngoãn nè ✨";
  return "Chưa nhóm nào chạy, bấm “Chạy tất cả” nhé 🌼";
}
function showTools(t) {
  const box = $("#toolbox"); if (!box) return;
  if (!t || (!t.active && !t.err)) {
    if (box.style.display !== "none" && !box._out) {
      box._out = true;
      jellyAnim(box, [{opacity: 1, transform: "none"}, {opacity: 0, transform: "translateY(-14px) scale(.94)"}], {d: 260, e: "ease-in"}).finished
        .catch(() => {}).then(() => { box._out = false; box.style.display = "none"; });
    }
    return;
  }
  if (box.style.display === "none") { box.style.display = ""; staggerIn([box], 0); }
  const fill = $("#toolfill"), bar = fill.parentNode, mb = b => (b / 1048576).toFixed(1);
  if (t.active) {
    const known = t.phase === "download" && t.total > 0, pct = known ? Math.min(100, t.done * 100 / t.total) : 0;
    bar.classList.toggle("ind", !known); fill.style.width = known ? pct.toFixed(1) + "%" : "";
    $("#toolmsg").textContent = "⬇️ " + (t.msg || "Đang tải công cụ…") + (known ? " — " + pct.toFixed(0) + "%" : "…");
    $("#toolsub").textContent = t.phase === "download" ? (known ? mb(t.done) + " / " + mb(t.total) + " MB" : mb(t.done) + " MB") : "Gần xong, đợi xíu nha";
  } else {
    bar.classList.remove("ind"); fill.style.width = "0";
    $("#toolmsg").textContent = "⚠️ " + t.err; $("#toolsub").textContent = "Sẽ tự thử lại lần sau, hoặc xem tab Nhật ký.";
  }
}
function setStat(el, val) {
  if (!el) return;
  const s = String(val);
  if (el.textContent !== s) {
    el.textContent = s;
    el.classList.remove("pop"); void el.offsetWidth; el.classList.add("pop");
  }
}
async function refreshDash(first) {
  let j; try { j = await api("/api/state"); } catch (e) { return; }
  if (tab !== "dash" || editing) return; st = j; skew = j.now - Date.now() / 1000;
  const nr = $("#nrun"); if (!nr) return;
  setStat(nr, j.run); setStat($("#nlive"), j.live);
  $("#say").textContent = sayFor(j);
  showTools(j.tools);
  const sb = $("#sysbox"); if (sb && j.sys) { sb.style.display = ""; $("#syscfg").textContent = j.sys.config;
    const u = j.sys, pct = v => (v == null ? "–" : v.toFixed(0) + "%"), mb = b => b >= 1073741824 ? (b / 1073741824).toFixed(1) + " GB" : Math.round(b / 1048576) + " MB";
    $("#sysuse").innerHTML = u.ok ? u.gauges.map(g => { const p = Math.max(0, Math.min(100, g.pct)), c = p >= 85 ? "#E5484D" : (p >= 65 ? "#F0A020" : "#7A58C9"); return `<div style="text-align:center;width:150px"><svg viewBox="0 0 100 100" width="96" height="96"><circle cx="50" cy="50" r="40" fill="none" stroke="#E9E4F2" stroke-width="10"/><circle cx="50" cy="50" r="40" fill="none" stroke="${c}" stroke-width="10" stroke-linecap="round" stroke-dasharray="${(p * 2.5133).toFixed(1)} 251.33" transform="rotate(-90 50 50)" style="transition:stroke-dasharray .6s,stroke .3s"/><text x="50" y="57" text-anchor="middle" font-size="22" font-weight="800" fill="${p >= 85 ? c : "currentColor"}">${Math.round(p)}%</text></svg><div><b>${esc(g.title)}</b></div><div class="mu" style="font-size:12px">${esc(g.sub)}</div></div>`; }).join("") : "Chưa đọc được CPU/RAM (thiếu thư viện psutil).";
    $("#sysdisk").textContent = u.disk || "";
  }
  const wrap = $("#cards");
  if (!j.groups.length) { wrap.innerHTML = `<div class="grp" style="grid-column:1/-1"><div class="frow mu">Chưa có nhóm nào — sang tab “Nhóm” để thêm nhé 🌷</div></div>`; return; }
  reconcile(wrap, headItems(j.groups, cardHtml), first === true); tickEl();
}
function cardHtml(g) {
  const s = STATE[g.state] || [g.state, "n"], live = g.state === "LIVE" && g.running;
  const links = g.bids.map((b, i) => `<a class="btn s t" target="_blank" rel="noopener" href="https://www.youtube.com/watch?v=${esc(b)}">${ic("ext")}Xem${g.bids.length > 1 ? " " + (i + 1) : ""}</a>`).join("");
  return `<div class="card gc ${live ? "live" : ""}" data-id="${esc(g.id)}">
    <div class="ch"><span class="gi" style="${live ? "border-color:var(--pk-line)" : ""}">${stateIcon(g)}</span><div class="sp"><div class="gname">${esc(g.name)}</div><div class="sub">@${esc(g.user)}${g.sessions > 1 ? " · " + g.sessions + " phiên live" : ""}${g.cookies ? " · cookies 🍪" : ""}${g.plugins ? " · plugin riêng 🔌" : ""}${g.rec ? " · 💾 quay file" : ""}${g.sched ? " · ⏰ " + esc(g.sched) : ""}${g.roll ? " · 🔁 " + esc(g.roll) : ""}${g.enabled ? "" : " · đang ngủ"}</div></div><span class="badge ${s[1]}">${s[0]}</span></div>
    ${live ? `<div class="timer">Đã phát <b class="el" data-s="${g.since || 0}">–</b> ✨${g.roll_at ? ` · 🔁 chuyển phiên lúc <b>${new Date(g.roll_at * 1000).toLocaleTimeString("vi-VN", {hour: "2-digit", minute: "2-digit", second: "2-digit"})}</b>` : ""}</div>` : ""}
    <div class="msg">${esc(g.msg)}</div>
    <div class="acts">${g.running ? `<button class="btn s d" data-a="stop">${ic("stop")}Dừng</button><button class="btn s y" data-a="restart">${ic("restart")}Kill &amp; áp dụng</button>` : `<button class="btn s go" data-a="start">${ic("play")}Chạy</button>`}<button class="btn s t" data-a="log">${ic("term")}Log</button>${links}</div>
    <div class="erow"><span>Bật nhóm</span>${swHtml("", g.enabled).replace('<input type="checkbox"', '<input type="checkbox" data-en')}</div></div>`;
}
const tickEl = () => $$(".el").forEach(e => { const s = +e.dataset.s; e.textContent = s ? fmtEl(Date.now() / 1000 + skew - s) : "–"; });
document.addEventListener("change", async e => {
  const c = e.target.closest("[data-en]"); if (!c || tab !== "dash") return;
  if (c.checked) { const r = c.closest(".sw").getBoundingClientRect(); sparkleBurst(r.left + r.width / 2, r.top, ["♥", "🌟", "✨"]); }
  const j = await api("/api/enable", {id: c.closest("[data-id]").dataset.id, on: c.checked});
  toast(errs(j) || (c.checked ? "Đã bật nhóm 🌟" : "Nhóm đi ngủ rồi (bị bỏ qua khi “Chạy tất cả”) 💤")); setTimeout(refreshDash, 300);
});
document.addEventListener("click", async e => {
  const b = e.target.closest("[data-a]"); if (!b || tab !== "dash") return;
  const id = b.closest("[data-id]").dataset.id, g = st && st.groups.find(x => x.id === id), op = b.dataset.a;
  if (op === "log") { slGid = id; slAfter = {streamlink: 0, ffmpeg: 0}; go("stream"); return; }
  if (op === "stop") {
    const live = g && g.state === "LIVE";
    const v = await choose("Dừng “" + (g ? g.name : "") + "” nhé?", live ? "Nhóm đang LIVE.\n• Dừng giám sát: stream vẫn chạy ngầm.\n• Tắt luôn stream: ngắt luồng VÀ kết thúc live trên YouTube." : "Dừng giám sát nhóm này?", live ? [{t: "Dừng giám sát (giữ stream)", v: false}, {t: "Tắt luôn stream & kết thúc live", v: true, c: "d"}] : [{t: "Dừng", v: false, c: "d"}]);
    if (v === null) return; await api("/api/action", {op: "stop", id, kill: v});
  } else if (op === "restart") {
    const v = await choose("Kill & áp dụng", "Stream sẽ ngắt vài giây rồi tự nối lại vào broadcast cũ với cấu hình mới.", [{t: "Kill & chạy lại", v: true}]);
    if (v === null) return; await api("/api/action", {op: "restart", id}); toast("Đang kill stream và chạy lại… 🔄");
  } else {
    const r = b.getBoundingClientRect(); sparkleBurst(r.left + r.width / 2, r.top, ["✨", "🌸", "⭐"]);
    const j = await api("/api/action", {op: "start", id}); if (errs(j)) toast(errs(j));
  }
  setTimeout(refreshDash, 900);
});

/* ================= 2. NHÓM ================= */
async function pageGroups(kind) {
  if (editing) return pageEdit(editing, kind);
  setBar({title: "Nhóm"});
  app.innerHTML = `${pageHead("Nhóm", S.folder, "tr", "Các bé nhóm xinh xắn của bạn 🌷")}<div class="row2" style="margin-bottom:12px"><button class="btn p" id="ng">${ic("plus")}Thêm nhóm</button></div><div id="gl"></div>`;
  viewTransition(kind); $("#ng").onclick = async () => { const j = await api("/api/new_group", {}); if (j.id) { editing = j.id; pageEdit(j.id, "push"); } };
  const j = await api("/api/state"); st = j; if (tab !== "groups" || editing) return;
  const on = j.groups.filter(g => g.enabled), off = j.groups.filter(g => !g.enabled);
  const row = g => `<div class="card gcard ${g.enabled ? "" : "off"}" data-e="${esc(g.id)}"><span class="gi">${stateIcon(g)}</span><div class="sp"><div class="nm">${esc(g.name)}</div><div class="ds">@${esc(g.user)}${g.sessions > 1 ? " · " + g.sessions + " phiên" : ""}${g.enabled ? "" : " · đang ngủ"}</div></div>
    <button class="gbtn xs" data-mv="-1" aria-label="Lên">${ic("back").replace("<svg", '<svg style="transform:rotate(90deg)"')}</button><button class="gbtn xs" data-mv="1" aria-label="Xuống">${ic("back").replace("<svg", '<svg style="transform:rotate(-90deg)"')}</button><span class="chev"></span></div>`;
  $("#gl").innerHTML = j.groups.length ? (on.length && off.length ? secH("Đang bật · " + on.length, 1) : "") + on.map(row).join("") + (off.length ? secH("Đang ngủ · " + off.length, 3) + off.map(row).join("") : "") : `<div class="grp" style="grid-column:1/-1"><div class="frow mu">Chưa có nhóm nào 🌱</div></div>`;
  staggerIn($$("#gl .gcard,#gl .sec,.ph,.row2"), 45);
  $("#gl").onclick = async e => {
    const m = e.target.closest("[data-mv]");
    if (m) { await api("/api/move", {id: m.closest("[data-e]").dataset.e, delta: +m.dataset.mv}); return pageGroups(); }
    const c = e.target.closest("[data-e]"); if (c) { editing = c.dataset.e; pageEdit(editing, "push"); }
  };
}
async function pageEdit(id, kind) {
  app.innerHTML = `<div class="mu" style="padding:30px;text-align:center;font-weight:800">Đang tải… 🐾</div>`;
  const [sc, g] = await Promise.all([api("/api/schema"), api("/api/group?id=" + encodeURIComponent(id))]);
  if (!g.data) { editing = null; toast(errs(g) || "Không tìm thấy nhóm"); return pageGroups(); }
  schema = sc; tgData = g.targets || [];
  const extra = t => t.startsWith("Thông tin chung") ? `<button class="arow" id="cl">${ic("live" in I ? "live" : "play")}Kiểm tra TikTok có đang live không</button><div class="fh" id="clr"></div>`
    : t.startsWith("Kênh YouTube") ? `<button class="arow" id="ct">${ic("check")}Kiểm tra token</button><div class="fh" id="ctr"></div>`
    : t.startsWith("Lệnh stream") ? `<button class="arow" id="fg">Lấy lệnh chung làm mẫu</button><button class="arow" id="cc">Xoá (dùng lệnh chung)</button><div class="frow stack"><label class="fl">Lệnh sẽ chạy</label><div class="pre" id="cmdprev">…</div></div>` : "";
  const scopeOf = t => /^(Kênh YouTube|Tiêu đề|Stream key|Chuyển phiên|Quyền riêng tư|Thumbnail)/.test(t) ? "yt" : t.startsWith("Quay video") ? "rec" : "all";
  const sections = sc.group.map(([title, fs], i) => `<div class="msc" data-sc="${scopeOf(title)}">${secH(title, i)}<div class="grp">${fs.map(f => frow(f, g.data[f.k], "g_", sc.files) + (f.k === "title_template" ? `<div class="fh" id="tprev" style="padding:0 16px 12px"></div>` : "")).join("")}${extra(title)}</div>
    ${title.startsWith("Kênh YouTube") ? `${secH("Phiên live thêm (nhiều kênh / nhiều stream key)", 3)}<div id="tgs"></div><div class="grp"><button class="arow" id="at">${ic("plus")}Thêm phiên live</button></div><div class="foot">Mỗi phiên thêm = 1 broadcast nữa, dùng CHUNG 1 luồng streamlink. Ô trống / “Theo nhóm” = dùng của nhóm.</div>` : ""}</div>`).join("");
  app.innerHTML = `<div class="ph"><h1 class="lt" style="font-size:28px">${esc(g.data.name)}</h1><span class="stk tr">${S.folder}</span></div><div id="ed">${sections}</div>
    ${secH("Thao tác", 2)}<div class="grp">${g.running ? `<button class="arow" id="sk">${ic("restart")}Lưu &amp; Kill áp dụng</button>` : ""}<button class="arow" id="du">Nhân bản nhóm</button><button class="arow red" id="de">${ic("trash")}Xoá nhóm</button></div><div class="err" id="ee"></div>`;
  setBar({title: g.data.name, left: `<button class="gbtn cap" data-bar="back">${ic("back")}Nhóm</button>`, right: `<button class="gbtn cap p" data-bar="save">Lưu</button>`});
  viewTransition(kind || "push"); staggerIn($$(".ph,.sec,.grp", app).slice(0, 8), 45); renderTargets();
  const applyMode = () => { const m = ($("#g_mode") || {}).value || "youtube"; $$(".msc", app).forEach(el => { const sc = el.dataset.sc; el.classList.toggle("hid", (sc === "yt" && m === "record") || (sc === "rec" && m === "youtube")); }); };
  applyMode(); const gm = $("#g_mode"); if (gm) gm.addEventListener("change", applyMode);
  const readGroup = () => { const data = {}; sc.group.forEach(([, fs]) => fs.forEach(f => { const v = readCtl(f, "g_"); if (v !== undefined) data[f.k] = v; })); return data; };
  const updPrev = async () => { let j; try { j = await api("/api/preview", {data: readGroup()}); } catch (e) { return; } const c = $("#cmdprev"), t = $("#tprev");
    if (c) c.textContent = j.cmd || ""; if (t) t.innerHTML = `${esc(j.title || "")}  <span class="cnt ${j.len > 100 ? "bad" : ""}">(${j.len}/100 ký tự)</span>`; };
  const pv = debounce(updPrev, 400); $("#ed").addEventListener("input", pv); $("#ed").addEventListener("change", pv); updPrev();
  $("#fg").onclick = () => { $("#g_streamlink_cmd").value = g.global_cmds.streamlink_cmd; $("#g_ffmpeg_cmd").value = g.global_cmds.ffmpeg_cmd; updPrev(); };
  $("#cc").onclick = () => { $("#g_streamlink_cmd").value = ""; $("#g_ffmpeg_cmd").value = ""; updPrev(); };
  $("#at").onclick = () => { collectTargets(); tgData.push({id: "n" + Math.random().toString(36).slice(2, 10), token_file: "", stream_name: "", title_template: "", description: "", thumbnail: "", playlist_id: "", category_id: "default", privacy_on_create: "default", privacy_on_end: "default", stream_resolution: "default", stream_framerate: "default"}); renderTargets(true); };
  $("#tgs").onclick = e => { const r = e.target.closest("[data-rm]"); if (r) { collectTargets(); tgData.splice(+r.dataset.rm, 1); renderTargets(); } };
  const save = async restart => {
    collectTargets(); const j = await api("/api/save_group", {id, data: readGroup(), targets: tgData});
    if (errs(j)) { $("#ee").textContent = errs(j); window.scrollTo({top: document.body.scrollHeight, behavior: "smooth"}); return; } $("#ee").textContent = "";
    sparkleBurst(window.innerWidth / 2, 100, ["💾", "✨", "🎀"]);
    if (restart) { await api("/api/action", {op: "restart", id}); toast("✓ Đã lưu — đang kill & chạy lại 🔄"); }
    else toast(j.key_changed ? "✓ Đã lưu — bấm “Lưu & Kill áp dụng” để nhóm đang chạy dùng cấu hình mới" : "✓ Đã lưu 💾", 3600);
    pageEdit(id, "tab");
  };
  barSave = save; const sk = $("#sk"); if (sk) sk.onclick = () => save(true);
  $("#du").onclick = async () => { const j = await api("/api/dup_group", {id}); if (j.id) { editing = j.id; toast("Đã nhân bản — chỉnh rồi Lưu nhé 🐣"); pageEdit(j.id, "tab"); } };
  $("#de").onclick = async () => { const v = await choose("Xoá nhóm?", "Xoá “" + g.data.name + "”?\n(Stream key / playlist trên YouTube không bị xoá)", [{t: "Xoá nhóm", v: true, c: "d"}]); if (!v) return;
    const j = await api("/api/del_group", {id}); if (errs(j)) return toast(errs(j)); editing = null; toast("Đã xoá"); pageGroups("pop"); };
  $("#cl").onclick = async () => { $("#clr").textContent = "Đang kiểm tra… 🔍"; const j = await api("/api/check_live", {username: $("#g_tiktok_username").value}); $("#clr").textContent = errs(j) || (j.live ? "💖 TikTok ĐANG LIVE" : "Chưa live, đang đợi nè 💤"); };
  $("#ct").onclick = async () => { $("#ctr").textContent = "Đang kiểm tra… 🔍"; const j = await api("/api/check_token", {path: $("#g_token_file").value}); $("#ctr").textContent = errs(j) || ("✓ Token hợp lệ — kênh: " + j.channel + " 🎉"); };
}
function renderTargets(animLast) {
  $("#tgs").innerHTML = tgData.map((t, i) => `<div class="grp tgt" style="margin-bottom:12px"><div class="tgthead"><b>Phiên ${i + 2}</b><button class="tbtn" data-rm="${i}">Xoá</button></div>${schema.target.map(f => frow(f, t[f.k], "t" + i + "_", schema.files)).join("")}</div>`).join("");
  if (animLast) { const l = $("#tgs").lastElementChild; l && jellyAnim(l, [{opacity: 0, transform: "scale(.88) translateY(20px)"}, {opacity: 1, transform: "none"}], {d: 480, e: JELLY, fill: "backwards"}); }
}
function collectTargets() { tgData = tgData.map((t, i) => { const o = {id: t.id}; schema.target.forEach(f => { const v = readCtl(f, "t" + i + "_"); o[f.k] = v === undefined ? t[f.k] : v; }); return o; }); }

/* ================= 3. NHẬT KÝ ================= */
async function pageLogs(kind) {
  logAfter = 0; const s = await api("/api/state");
  setBar({title: "Nhật ký", right: `<button class="gbtn" data-bar="clear" aria-label="Xoá khung">${ic("trash")}</button><button class="gbtn" data-bar="dl" aria-label="Tải về">${ic("down")}</button>`});
  app.innerHTML = `${pageHead("Nhật ký", S.book, "mt", "Bé ghi lại hết ở đây nè 📒")}<div class="grp"><div class="frow stack"><label class="fl" for="lt">Lọc theo nhóm</label><div class="ctl"><div class="selw"><select id="lt"><option value="">Tất cả nhóm</option>${s.groups.map(g => `<option ${g.name === logTag ? "selected" : ""} value="${esc(g.name)}">${esc(g.name)}</option>`).join("")}<option ${logTag === "WEB" ? "selected" : ""} value="WEB">WEB</option></select></div></div></div></div>
    <div class="notebook" style="margin-top:14px"><div id="log"></div></div>`;
  viewTransition(kind); staggerIn($$(".ph,.grp,.notebook"), 50);
  $("#lt").onchange = () => { logTag = $("#lt").value; logAfter = 0; $("#log").innerHTML = ""; pollLogs(); };
  await pollLogs(); timer = setInterval(pollLogs, 2000);
}
async function pollLogs() {
  let j; try { j = await api("/api/logs?after=" + logAfter + "&tag=" + encodeURIComponent(logTag)); } catch (e) { return; }
  if (tab !== "logs") return; const box = $("#log"); if (!box) return;
  const atBottom = window.innerHeight + window.scrollY >= document.body.scrollHeight - 80;
  if (j.items.length) { box.insertAdjacentHTML("beforeend", j.items.map(i => `<div class="lv-${esc(i[4])}">${esc(i[1])} [${esc(i[2])}] ${esc(i[3])}</div>`).join(""));
    while (box.children.length > 500) box.removeChild(box.firstChild); if (atBottom || logAfter === 0) window.scrollTo(0, document.body.scrollHeight); }
  logAfter = j.last;
}

/* ================= 3b. LOG STREAM (streamlink + ffmpeg) ================= */
function slReset() { slAfter = {streamlink: 0, ffmpeg: 0}; $$(".plog").forEach(b => b.innerHTML = ""); $$("[id^=plc_]").forEach(c => c.textContent = ""); }
function slApplyView() { $$(".plwrap").forEach(w => w.style.display = (slView === "both" || slView === w.dataset.pk) ? "" : "none"); }
async function pageStream(kind) {
  const s = await api("/api/state"); if (tab !== "stream") return; st = s;
  if (!slGid || !s.groups.some(g => g.id === slGid)) { const run = s.groups.find(g => g.running); slGid = (run || s.groups[0] || {}).id || ""; slAfter = {streamlink: 0, ffmpeg: 0}; }
  setBar({title: "Log stream", right: `<button class="gbtn" data-bar="slclear" aria-label="Xoá khung">${ic("trash")}</button><button class="gbtn" data-bar="sldl" aria-label="Tải về">${ic("down")}</button>`});
  const opts = s.groups.map(g => `<option value="${esc(g.id)}" ${g.id === slGid ? "selected" : ""}>${esc(g.name)}${g.running ? " ●" : ""}${g.enabled ? "" : " (ngủ)"}</option>`).join("");
  app.innerHTML = `${pageHead("Log stream", S.term, "bt", "Xem streamlink + ffmpeg của từng nhóm 🔎")}
    <div class="grp"><div class="frow stack"><label class="fl" for="sl_g">Chọn nhóm</label><div class="ctl"><div class="selw"><select id="sl_g">${opts || '<option value="">(chưa có nhóm)</option>'}</select></div></div></div>
    <div class="frow stack"><label class="fl">Hiển thị</label><div class="pats" id="sl_v">${[["both", "Cả hai"], ["streamlink", "streamlink"], ["ffmpeg", "ffmpeg"]].map(([k, n]) => `<button class="pat ${slView === k ? "on" : ""}" data-sv="${k}">${n}</button>`).join("")}</div></div>
    <div class="frow stack"><div class="hint" id="sl_info">Đang tải… 🐾</div></div></div>
    ${SL_KINDS.map(k => `<div class="plwrap" data-pk="${k}"><div class="plh"><b>${k}</b><span class="mu" id="plc_${k}"></span></div><div class="plog" id="pl_${k}"></div></div>`).join("")}`;
  viewTransition(kind); staggerIn($$(".ph,.grp,.plwrap"), 50); slApplyView();
  $("#sl_g").onchange = () => { slGid = $("#sl_g").value; slReset(); pollStream(); };
  $("#sl_v").onclick = e => { const b = e.target.closest("[data-sv]"); if (!b) return; slView = b.dataset.sv; $$("[data-sv]").forEach(x => x.classList.toggle("on", x === b)); slApplyView(); };
  await pollStream(); timer = setInterval(pollStream, 2000);
}
async function pollStream() {
  if (!slGid) { const i = $("#sl_info"); if (i) i.textContent = "Chưa có nhóm nào."; return; }
  let j; try { j = await api(`/api/proclog?id=${encodeURIComponent(slGid)}&a=${slAfter.streamlink}&b=${slAfter.ffmpeg}`); } catch (e) { return; }
  if (tab !== "stream" || !$("#pl_streamlink")) return;
  if (errs(j)) { $("#sl_info").textContent = errs(j); return; }
  SL_KINDS.forEach(k => {
    const box = $("#pl_" + k), d = j[k]; if (!box || !d) return;
    if (d.reset) box.innerHTML = "";
    if (d.items.length) {
      const atBottom = box.scrollTop + box.clientHeight >= box.scrollHeight - 30;
      box.insertAdjacentHTML("beforeend", d.items.map(i => `<div class="lv-${esc(i[3])}">${esc(i[1])} ${esc(i[2])}</div>`).join(""));
      while (box.children.length > SL_MAX) box.removeChild(box.firstChild);          // đầy 100 dòng -> bỏ dòng đầu, nối tiếp dòng mới
      if (atBottom) box.scrollTop = box.scrollHeight;
    }
    slAfter[k] = d.last; $("#plc_" + k).textContent = box.children.length + "/" + SL_MAX + " dòng";
  });
  const stt = STATE[j.state] || [j.state, "n"], run = j.running ? stt[0] : "Đã dừng";
  $("#sl_info").textContent = (j.show_cmd ? "⚠️ Đang bật “Hiện cửa sổ CMD” nên log nằm trong cửa sổ CMD, không lấy được vào đây. Tắt mục đó ở Cài đặt rồi Kill & áp dụng nhé.\n"
    : "Mỗi loại giữ tối đa 100 dòng gần nhất — đầy thì tự bỏ dòng cũ nhất rồi nối tiếp. Lệnh ffmpeg mặc định dùng -loglevel error nên chỉ hiện lỗi; muốn xem nhiều hơn hãy đổi sang -loglevel warning (hoặc info).\n")
    + "Nhóm “" + j.name + "”: " + run;
  $("#sl_info").style.whiteSpace = "pre-line";
}

/* ================= 3c. BẢN QUAY (xem / tải / xoá video đã quay về máy) ================= */
let recPlay = null, recKeys = null;
const fmtSz = b => b >= 1073741824 ? (b / 1073741824).toFixed(2) + " GB" : b >= 1048576 ? (b / 1048576).toFixed(1) + " MB" : Math.max(1, Math.round(b / 1024)) + " KB";
const fmtTs = t => { const d = new Date(t * 1000), z = n => String(n).padStart(2, "0"); return `${z(d.getDate())}/${z(d.getMonth() + 1)} ${z(d.getHours())}:${z(d.getMinutes())}`; };
const recUrl = (g, f, extra) => `/api/rec/file?g=${encodeURIComponent(g)}&f=${encodeURIComponent(f)}${extra || ""}`;
async function pageRec(kind) {
  setBar({title: "Bản quay"});
  app.innerHTML = `${pageHead("Bản quay", S.tv, "mt", "Xem lại các buổi đã quay về máy 🎬")}<div id="rp"></div><div id="ri"></div><div id="rl"></div>`;
  viewTransition(kind); staggerIn($$(".ph"), 50); recKeys = null;
  if (recPlay) recShowPlayer();
  $("#rl").onclick = recClick;
  await recLoad(); timer = setInterval(recLoad, 15000);
}
function recShowPlayer() {
  const r = recPlay; if (!r) { $("#rp").innerHTML = ""; return; }
  $("#rp").innerHTML = `<div class="grp"><div class="frow stack"><div class="nm" style="font:800 16px var(--fh);word-break:break-all">${esc(r.f)}</div>
    <video id="rv" controls autoplay playsinline preload="metadata" style="width:100%;max-height:60vh;border-radius:14px;background:#000;margin-top:8px"></video>
    <div class="hint" id="rh" style="margin-top:6px"></div>
    <div class="row2" style="margin-top:8px"><button class="btn" id="rdl">${ic("down")}Tải về</button><button class="btn" id="rx">Đóng</button></div></div></div>`;
  const v = $("#rv"), h = $("#rh"); let tried = false;
  v.src = recUrl(r.g, r.f);
  v.onerror = () => {
    if (!tried && !/\.mp4$/i.test(r.f)) { tried = true; h.textContent = "Trình duyệt chưa phát được định dạng này, đang chuyển sang mp4 để phát (không tua được)…"; v.src = recUrl(r.g, r.f, "&remux=1"); v.play().catch(() => {}); }
    else h.textContent = "Trình duyệt không phát được file này (có thể video H.265). Bấm “Tải về” rồi xem bằng VLC hoặc trình phát trên máy.";
  };
  $("#rdl").onclick = () => recDownload(r.g, r.f);
  $("#rx").onclick = () => recClose();
  staggerIn($$("#rp .grp"), 0);
  $("#rp").scrollIntoView({behavior: "smooth", block: "start"});
}
async function recClose() {
  recPlay = null; const box = $("#rp .grp");
  if (box) await jellyAnim(box, [{opacity: 1, transform: "none"}, {opacity: 0, transform: "translateY(-16px) scale(.94)"}], {d: 240, e: "ease-in"}).finished.catch(() => {});
  const p = $("#rp"); if (p && !recPlay) p.innerHTML = "";
}
function recDownload(g, f) { const a = document.createElement("a"); a.href = recUrl(g, f, "&dl=1"); a.download = f; document.body.appendChild(a); a.click(); a.remove(); }
async function recLoad() {
  let j; try { j = await api("/api/recs"); } catch (e) { return; }
  if (tab !== "rec" || !$("#rl")) return;
  $("#ri").innerHTML = `<div class="grp"><div class="frow mu" style="font-weight:700">Tổng ${fmtSz(j.total)}${j.free != null ? " · ổ đĩa còn trống " + fmtSz(j.free) : ""}</div></div>`;
  const row = (g, f) => `<div class="card gcard" data-k="${esc(g.id + "/" + f.name)}" data-g="${esc(g.id)}" data-f="${esc(f.name)}"><span class="gi">${ic("play")}</span><div class="sp"><div class="nm" style="font-size:15px;word-break:break-all">${esc(f.name)}</div><div class="ds">${fmtSz(f.size)} · ${fmtTs(f.mtime)}${f.live ? " · đang quay 🔴" : ""}</div></div>
    <button class="gbtn xs" data-a="dl" aria-label="Tải về">${ic("down")}</button><button class="gbtn xs" data-a="del" aria-label="Xoá">${ic("trash")}</button></div>`;
  const parts = j.groups.filter(g => g.files.length).map((g, i) => secH(g.name + " · " + g.files.length + " file", i) + g.files.map(f => row(g, f)).join(""));
  const html = parts.length ? parts.join("") : `<div class="grp"><div class="frow mu">Chưa có video nào 🌱<br><span style="font-size:13px">Bật “quay file về máy” ở nhóm, khi nhóm live xong video sẽ hiện ở đây.</span></div></div>`;
  const keys = new Set(j.groups.flatMap(g => g.files.map(f => g.id + "/" + f.name))), first = recKeys === null;
  if ($("#rl")._h !== html) {                       // chỉ vẽ lại khi có thay đổi, để không giật / không chạy lại hoạt hình
    $("#rl")._h = html; $("#rl").innerHTML = html;
    const fresh = $$("#rl .gcard,#rl .sec,#rl .grp").filter(n => first || (n.dataset.k && !recKeys.has(n.dataset.k)));
    staggerIn(fresh, first ? 45 : 60);
  }
  if (first) staggerIn($$("#ri .grp"), 0);
  recKeys = keys;
}
async function recClick(e) {
  const c = e.target.closest("[data-f]"); if (!c) return;
  const g = c.dataset.g, f = c.dataset.f, a = e.target.closest("[data-a]");
  if (a && a.dataset.a === "dl") return recDownload(g, f);
  if (a && a.dataset.a === "del") {
    const v = await choose("Xoá video?", f + "\nXoá luôn khỏi ổ đĩa, không khôi phục được.", [{t: "Xoá", v: true, c: "d"}]); if (!v) return;
    const j = await api("/api/rec/delete", {id: g, name: f}); if (errs(j)) return toast(errs(j));
    if (recPlay && recPlay.f === f && recPlay.g === g) recClose();
    await jellyAnim(c, [{opacity: 1, transform: "none"}, {opacity: 0, transform: "translateX(70px) scale(.9)"}], {d: 300, e: "ease-in"}).finished.catch(() => {});
    toast("Đã xoá"); return recLoad();
  }
  recPlay = {g, f}; recShowPlayer();
}

/* ================= 4. CÀI ĐẶT ================= */
function uiRows() {
  const pal = THEMES.map(([k, n, c]) => `<div class="pw ${ui.theme === k ? "on" : ""}" data-th="${k}"><span class="pb" style="--sw:${c}"><svg viewBox="0 0 24 24" fill="none" stroke-linecap="round" stroke-linejoin="round">${I.check}</svg></span>${n}</div>`).join("");
  return `<div class="frow stack"><label class="fl">Màu chủ đề</label><div class="pal">${pal}</div></div>
    <div class="frow stack"><label class="fl">Họa tiết nền</label><div class="pats">${PATS.map(([k, n]) => `<button class="pat ${ui.pat === k ? "on" : ""}" data-pat="${k}">${n}</button>`).join("")}</div></div>
    <button class="arow" id="u_reset">Đặt lại giao diện</button>`;
}
function bindUI(rerender) {
  const c = $("#uic"); if (!c) return; if (rerender) c.innerHTML = uiRows();
  c.onclick = e => {
    const t = e.target.closest("[data-th]"), p = e.target.closest("[data-pat]");
    if (t) {
      ui.theme = t.dataset.th; saveUI(); applyUI();
      $$("[data-th]", c).forEach(x => x.classList.toggle("on", x === t));
      jellyAnim($(".pb", t), [{transform: "scale(.75)"}, {transform: "scale(1.2)", offset: .5}, {transform: "scale(1.08)"}], {d: 480, e: JELLY, fill: "none"});
    }
    else if (p) { ui.pat = p.dataset.pat; saveUI(); applyUI(); $$("[data-pat]", c).forEach(x => x.classList.toggle("on", x === p)); }
  };
  $("#u_reset").onclick = () => { ui = Object.assign({}, UI_DEF); saveUI(); applyUI(); bindUI(true); toast("Đã đặt lại giao diện 🌈"); };
}
async function pageSettings(kind, over) {
  const [sc, d0] = await Promise.all([api("/api/schema"), api("/api/settings")]); if (tab !== "settings") return;
  const d = over || d0; schema = sc; setBar({title: "Cài đặt"});
  const html = sc.settings.map(([title, fs], i) => `${secH(title, i + 1)}<div class="grp">${fs.map(f => frow(f, d[f.k], "s_", sc.files)).join("")}
    ${title.startsWith("Streaming nâng cao") ? `<button class="arow" id="rc">Khôi phục lệnh mặc định</button><div class="frow stack"><label class="fl">Lệnh mẫu sẽ chạy</label><div class="pre" id="cmdprev">…</div></div>` : ""}</div>`).join("");
  const pwaCard = isStandalone()
    ? `<div class="frow mu" style="font-weight:700">✓ Đang mở dưới dạng ứng dụng màn hình chính 🌸</div>`
    : `<button class="arow" id="pwa_set">${ic("install")}Cài vào màn hình chính (PWA)</button><div class="fh">Mở toàn màn hình như app thật trên điện thoại.</div>`;
  app.innerHTML = `${pageHead("Cài đặt", S.pal, "pk", "Chỉnh cho vừa ý bạn nhé ⚙️")}
    ${secH("Ứng dụng (PWA)", 0)}<div class="grp">${pwaCard}</div>
    ${secH("Giao diện web (lưu trên trình duyệt này)", 1)}<div class="grp" id="uic">${uiRows()}</div>
    <div id="ed">${html}</div>
    ${secH("Sao lưu và khôi phục", 1)}<div class="grp" id="bk"><div class="frow mu">Đang tải…</div></div>
    ${secH("Cập nhật phiên bản", 2)}<div class="grp" id="up"><div class="frow stack"><b>NekoRecord ${esc(sc.about.version)}</b></div><button class="arow" id="up_chk">Kiểm tra cập nhật</button><div class="frow mu" id="up_msg" style="display:none"></div><button class="arow" id="up_go" style="display:none">Cập nhật và khởi động lại</button></div>
    ${secH("Thao tác", 2)}<div class="grp"><button class="arow" id="ss">Lưu cài đặt 💾</button><button class="arow" id="rs">Khôi phục mặc định</button><button class="arow red" id="lo">Đăng xuất</button></div><div class="err" id="se"></div>
    ${secH("Nhà phát triển", 3)}<div class="grp"><div class="frow stack"><b>${esc(sc.about.name)}</b><div class="fh">NekoRecord ${esc(sc.about.version)}</div></div>${sc.about.links.map(([n, u]) => `<a class="arow" href="${esc(u)}" target="_blank" rel="noopener noreferrer" style="text-decoration:none;color:inherit">${esc(n)}</a>`).join("")}</div>
    <div class="foot">Bật/tắt web chỉ làm được trên app desktop. Đổi cổng / mật khẩu web xong cần đăng nhập lại.</div>`;
  viewTransition(kind); staggerIn($$(".ph,.sec,.grp", app).slice(0, 9), 45); bindUI();
  const ps = $("#pwa_set"); if (ps) ps.onclick = triggerInstall;
  const read = () => { const data = {}; sc.settings.forEach(([, fs]) => fs.forEach(f => { const v = readCtl(f, "s_"); if (v !== undefined) data[f.k] = v; })); return data; };
  const upd = async () => { let j; try { j = await api("/api/preview_settings", {data: read()}); } catch (e) { return; } const c = $("#cmdprev"); if (c) c.textContent = j.cmd || ""; };
  const pv = debounce(upd, 400); $("#ed").addEventListener("input", pv); $("#ed").addEventListener("change", pv); upd();
  $("#rc").onclick = async () => { const df = await api("/api/settings_defaults"); $("#s_streamlink_cmd").value = df.streamlink_cmd; $("#s_ffmpeg_cmd").value = df.ffmpeg_cmd; upd(); };
  $("#rs").onclick = async () => { const v = await choose("Khôi phục mặc định?", "Đưa toàn bộ ô nhập về giá trị mặc định?\n(Chưa lưu cho tới khi bạn bấm Lưu cài đặt)", [{t: "Khôi phục", v: true, c: "d"}]); if (!v) return; pageSettings("tab", await api("/api/settings_defaults")); toast("Đã điền mặc định — bấm Lưu cài đặt để áp dụng"); };
  $("#ss").onclick = async () => {
    const j = await api("/api/save_settings", {data: read()});
    if (errs(j)) { $("#se").textContent = errs(j); window.scrollTo({top: document.body.scrollHeight, behavior: "smooth"}); return; } $("#se").textContent = "";
    sparkleBurst(window.innerWidth / 2, 120, ["🎀", "✨", "💖"]);
    if (j.relogin) { toast("✓ Đã lưu — web đang khởi động lại, đăng nhập lại sau vài giây…", 5000); clearInterval(timer); setTimeout(() => location.reload(), 3500); } else toast("✓ Đã lưu — áp dụng ngay cho các vòng lặp tiếp theo 🎀", 3200);
  };
  $("#lo").onclick = async () => { await api("/api/logout", {}); showLogin(); };
  bkInit(); upInit(sc.about.version);
}

async function bkInit() {
  const j = await api("/api/backup/info"); const box = $("#bk"); if (!box || !j.parts) return;
  box.innerHTML = `<div class="frow stack"><label class="fl">Chọn phần cần xuất / nhập</label>${j.parts.map(([k, l, n]) => `<label style="display:flex;gap:10px;align-items:center;margin:6px 0;font-weight:700"><input type="checkbox" class="bkp" value="${k}" ${n ? "checked" : ""}> ${esc(l)} <span class="mu">(${n} file)</span></label>`).join("")}<div class="fh">File sao lưu có chứa token YouTube và mật khẩu web, đừng gửi cho ai. Nhập xong app tự khởi động lại, stream đang chạy vẫn được giữ.</div></div>
    <button class="arow" id="bk_ex">Xuất ra file .zip</button><button class="arow" id="bk_im">Nhập từ file .zip</button><input type="file" id="bk_f" accept=".zip,application/zip" hidden>`;
  const sel = () => $$(".bkp", box).filter(x => x.checked).map(x => x.value).join(",");
  $("#bk_ex").onclick = () => { const p = sel(); if (!p) return toast("Chọn ít nhất 1 phần"); location.href = "/api/backup/export?parts=" + encodeURIComponent(p); };
  $("#bk_im").onclick = () => { if (!sel()) return toast("Chọn ít nhất 1 phần"); $("#bk_f").click(); };
  $("#bk_f").onchange = async e => {
    const f = e.target.files[0]; e.target.value = ""; if (!f) return;
    const v = await choose("Nhập file sao lưu?", `Ghi đè ${sel().split(",").length} phần đã chọn bằng dữ liệu trong “${f.name}”. Dữ liệu hiện tại được tự lưu vào thư mục backups trước.`, [{t: "Nhập", v: true, c: "d"}]);
    if (!v) return;
    let r, jj = {}; try { r = await fetch("/api/backup/import?parts=" + encodeURIComponent(sel()), {method: "POST", credentials: "same-origin", headers: {"X-NW": "1"}, body: f}); jj = await r.json(); } catch (x) { return toast("Không gửi được file 😿"); }
    if (errs(jj)) return toast(errs(jj), 5000);
    if (jj.restart) { toast("✓ Đã nhập — app đang khởi động lại, tải lại trang sau vài giây…", 6000); clearInterval(timer); waitBack(); } else toast("✓ Đã nhập — hãy mở lại app để áp dụng", 6000);
  };
}
async function waitBack() {
  await new Promise(r => setTimeout(r, 3500));
  for (let i = 0; i < 60; i++) { try { const r = await fetch("/api/state", {credentials: "same-origin"}); if (r.status === 200 || r.status === 401) return location.reload(); } catch (e) {} await new Promise(r => setTimeout(r, 1500)); }
  location.reload();
}
function upInit() {
  const msg = $("#up_msg"), go = $("#up_go"), chk = $("#up_chk"); if (!chk) return;
  const say = t => { msg.style.display = ""; msg.textContent = t; };
  chk.onclick = async () => {
    say("Đang kiểm tra…"); const j = await api("/api/update/check");
    if (errs(j)) return say(errs(j));
    if (j.dev) say("Bản chạy từ mã nguồn (dev), không so sánh phiên bản.");
    else if (!j.newer) say("Bạn đang dùng bản mới nhất ✓");
    else if (j.can_apply) { say(`Có bản mới ${j.tag}.`); go.style.display = ""; }
    else say(`Có bản mới ${j.tag}. Bản đang chạy không tự cập nhật được, hãy tải về hoặc dùng git pull.`);
  };
  go.onclick = async () => {
    const v = await choose("Cập nhật và khởi động lại?", "Server sẽ tải bản mới, thay file rồi khởi động lại. Stream đang live vẫn chạy ngầm và được nối lại.", [{t: "Cập nhật", v: true, c: "d"}]);
    if (!v) return; const j = await api("/api/update/apply", {}); if (errs(j)) return say(errs(j)); go.style.display = "none";
    for (;;) {
      await new Promise(r => setTimeout(r, 1000)); let s; try { s = await (await fetch("/api/update/status", {credentials: "same-origin"})).json(); } catch (e) { clearInterval(timer); return waitBack(); }
      if (s.phase === "error") return say("Lỗi: " + s.msg);
      say(s.phase === "downloading" && s.total ? `Đang tải… ${Math.round(s.done * 100 / s.total)}%` : s.msg);
      if (s.phase === "restarting") { clearInterval(timer); return waitBack(); }
    }
  };
}

/* ================= KHỞI ĐỘNG ================= */
applyUI();
if ("serviceWorker" in navigator) {
  addEventListener("load", () => { navigator.serviceWorker.register("/sw.js").catch(() => {}); });
}
(async () => { try { await api("/api/state"); start(); } catch (e) {} })();
</script>
</body>
</html>
'''
