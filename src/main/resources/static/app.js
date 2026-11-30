const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const festivalTargets = {
 "Copa Revelando Talentos":"talentosEvents",
 "Copa da Amizade":"amizadeEvents",
 "Festival da Alegria":"alegriaEvents",
 "Brincando no Parque":"parqueEvents",
 "De Férias no Clube":"feriasEvents",
 "Rua da Gente":"ruaEvents"
};
let siteData = null;
async function api(url, options={}) {
 const res=await fetch(url,{...options,headers:{...(options.body instanceof FormData?{}:{"Content-Type":"application/json"}),...(options.headers||{})}});
 const data=await res.json().catch(()=>({}));
 if(!res.ok) throw new Error(data.error||"Não foi possível concluir a operação.");
 return data;
}
function esc(s=""){return String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));}
function linkify(value){const v=String(value||"").trim();if(!v)return "";const url=/^https?:\/\//i.test(v)?v:(v.startsWith("@")?"https://instagram.com/"+v.slice(1):"https://"+v);return url;}
function eventCard(e){return `<article class="event-card">${e.image?`<img src="${esc(e.image)}" alt="${esc(e.title)}">`:""}<h3>${esc(e.title)}</h3><div class="meta">${esc(e.date||"Data a confirmar")} ${e.time?"• "+esc(e.time):""}</div>${e.location?`<p class="meta">📍 ${esc(e.location)}</p>`:""}<p>${esc(e.description||"")}</p></article>`;}
async function loadSite(){
 siteData=await api("/api/site");const c=siteData.content;
 $("#orgTitle").textContent=c.organization||"Núcleo Viva";$("#heroSlogan").textContent=c.slogan||"Viva o esporte, viva a alegria.";
 $("#aboutText").textContent=c.about||"";
 for(const [festival,id] of Object.entries(festivalTargets)){
   const list=siteData.events.filter(e=>e.festival===festival);
   $("#"+id).innerHTML=list.length?list.map(eventCard).join(""):"<p class='meta'>A programação será divulgada em breve.</p>";
 }
 $("#locations").innerHTML=siteData.locations.length?siteData.locations.map(l=>`<article class="location-card"><h3>${esc(l.name)}</h3><p>${esc(l.address)}${l.city?" — "+esc(l.city):""}</p>${l.phone?`<p>☎ ${esc(l.phone)}</p>`:""}${l.instagram?`<p><a target="_blank" rel="noopener" href="${esc(linkify(l.instagram))}">Instagram: ${esc(l.instagram)}</a></p>`:""}${l.notes?`<p>${esc(l.notes)}</p>`:""}</article>`).join(""):"<p class='meta'>Os locais de treinamento serão cadastrados em breve.</p>";
 $("#gallery").innerHTML=siteData.photos.length?siteData.photos.map(p=>`<figure class="gallery-item"><img loading="lazy" src="${esc(p.image)}" alt="${esc(p.title||"Foto Núcleo Viva")}"><figcaption>${esc(p.title)}</figcaption></figure>`).join(""):"<p class='meta'>As fotos serão adicionadas em breve.</p>";
 const contact=[];if(c.phone)contact.push(`<span>WhatsApp: ${esc(c.phone)}</span>`);if(c.email)contact.push(`<a href="mailto:${esc(c.email)}">${esc(c.email)}</a>`);if(c.instagram)contact.push(`<a target="_blank" rel="noopener" href="${esc(linkify(c.instagram))}">Instagram: ${esc(c.instagram)}</a>`);if(c.website)contact.push(`<a target="_blank" rel="noopener" href="${esc(linkify(c.website))}">Site</a>`);
 $("#contactInfo").innerHTML=contact.join("")||"<p>Os contatos serão divulgados em breve.</p>";
}
function showMessage(text){$("#adminMsg").textContent=text;setTimeout(()=>$("#adminMsg").textContent="",5000);}
async function checkLogin(){
 const me=await api("/api/me");$("#loginBox").classList.toggle("hidden",me.loggedIn);$("#dashboard").classList.toggle("hidden",!me.loggedIn);
 if(me.loggedIn){await loadSite();fillGeneral();renderAdminLists();$("#usersTab").classList.toggle("hidden",me.role!=="admin");if(me.role==="admin")await renderUsers();}
}
function fillGeneral(){const f=$("#generalForm");for(const [k,v] of Object.entries(siteData.content))if(f.elements[k])f.elements[k].value=v;}
async function renderUsers(){
 try{const users=await api("/api/users");$("#userAdminList").innerHTML=users.map(u=>`<div class="admin-row"><span><b>${esc(u.username)}</b> — ${u.role==="admin"?"Administrador":"Professor"}</span><button class="danger" data-delete-user="${u.id}">Excluir acesso</button></div>`).join("");}catch(err){showMessage(err.message);}
}
function renderAdminLists(){
 $("#eventAdminList").innerHTML=siteData.events.map(e=>`<div class="admin-row"><span><b>${esc(e.festival)}</b> — ${esc(e.title)} <small>${esc(e.date)}</small></span><button class="danger" data-delete-event="${e.id}">Excluir</button></div>`).join("")||"<p>Nenhuma programação cadastrada.</p>";
 $("#locationAdminList").innerHTML=siteData.locations.map(l=>`<div class="admin-row"><span><b>${esc(l.name)}</b> — ${esc(l.address)} ${esc(l.city)}</span><button class="danger" data-delete-location="${l.id}">Excluir</button></div>`).join("")||"<p>Nenhum endereço cadastrado.</p>";
 $("#photoAdminList").innerHTML=siteData.photos.map(p=>`<div class="admin-row"><img src="${esc(p.image)}" alt=""><span>${esc(p.title)} — ${esc(p.category)}</span><button class="danger" data-delete-photo="${p.id}">Excluir</button></div>`).join("")||"<p>Nenhuma foto cadastrada.</p>";
}
async function uploadFile(file){
 const fd=new FormData();fd.append("photo",file);return (await api("/api/upload",{method:"POST",body:fd})).url;
}
$("#menuToggle").addEventListener("click",()=>$("#mainNav").classList.toggle("open"));
$$("#mainNav a").forEach(a=>a.addEventListener("click",()=>$("#mainNav").classList.remove("open")));
$("#loginForm").addEventListener("submit",async e=>{e.preventDefault();const f=new FormData(e.currentTarget);try{await api("/api/login",{method:"POST",body:JSON.stringify(Object.fromEntries(f))});$("#loginMsg").textContent="";await checkLogin();}catch(err){$("#loginMsg").textContent=err.message;}});
$("#logoutBtn").addEventListener("click",async()=>{await api("/api/logout",{method:"POST"});await checkLogin();});
$$(".tab").forEach(b=>b.addEventListener("click",()=>{$$(".tab").forEach(x=>x.classList.toggle("active",x===b));$$(".tab-panel").forEach(x=>x.classList.add("hidden"));$("#tab-"+b.dataset.tab).classList.remove("hidden");}));
$("#generalForm").addEventListener("submit",async e=>{e.preventDefault();try{await api("/api/content",{method:"PUT",body:JSON.stringify(Object.fromEntries(new FormData(e.currentTarget)))});await loadSite();fillGeneral();showMessage("Informações salvas!");}catch(err){showMessage(err.message);}});
$("#eventForm").addEventListener("submit",async e=>{e.preventDefault();try{const f=e.currentTarget;const data=Object.fromEntries(new FormData(f));const file=$("#eventPhoto").files[0];if(file)data.image=await uploadFile(file);await api("/api/events",{method:"POST",body:JSON.stringify(data)});f.reset();await loadSite();renderAdminLists();showMessage("Programação cadastrada!");}catch(err){showMessage(err.message);}});
$("#locationForm").addEventListener("submit",async e=>{e.preventDefault();try{await api("/api/locations",{method:"POST",body:JSON.stringify(Object.fromEntries(new FormData(e.currentTarget)))});e.currentTarget.reset();await loadSite();renderAdminLists();showMessage("Endereço cadastrado!");}catch(err){showMessage(err.message);}});
$("#photoForm").addEventListener("submit",async e=>{e.preventDefault();try{const f=e.currentTarget;const data=Object.fromEntries(new FormData(f));data.image=await uploadFile(f.elements.photo.files[0]);delete data.photo;await api("/api/photos",{method:"POST",body:JSON.stringify(data)});f.reset();await loadSite();renderAdminLists();showMessage("Foto adicionada à galeria!");}catch(err){showMessage(err.message);}});
document.addEventListener("click",async e=>{
 const b=e.target.closest("button[data-delete-event],button[data-delete-location],button[data-delete-photo],button[data-delete-user]");if(!b)return;
 if(!confirm("Tem certeza de que deseja excluir este item?"))return;
 try{const type=b.dataset.deleteEvent?"events":b.dataset.deleteLocation?"locations":b.dataset.deletePhoto?"photos":"users";const id=b.dataset.deleteEvent||b.dataset.deleteLocation||b.dataset.deletePhoto||b.dataset.deleteUser;await api(`/api/${type}/${id}`,{method:"DELETE"});await loadSite();renderAdminLists();if(type==="users")await renderUsers();showMessage("Item excluído.");}catch(err){showMessage(err.message);}
});
$("#userForm").addEventListener("submit",async e=>{e.preventDefault();try{await api("/api/users",{method:"POST",body:JSON.stringify(Object.fromEntries(new FormData(e.currentTarget)))});e.currentTarget.reset();await renderUsers();showMessage("Acesso criado com sucesso.");}catch(err){showMessage(err.message);}});
$("#passwordForm").addEventListener("submit",async e=>{e.preventDefault();try{await api("/api/change-password",{method:"POST",body:JSON.stringify(Object.fromEntries(new FormData(e.currentTarget)))});e.currentTarget.reset();showMessage("Senha alterada com sucesso.");}catch(err){showMessage(err.message);}});
loadSite().catch(err=>console.error(err));checkLogin().catch(err=>console.error(err));

// ---------- Aba lateral (desliza da esquerda para a direita) ----------
const desktop=window.matchMedia("(min-width:1100px)");
function setSide(open){document.body.classList.toggle("side-open",open);$("#sideHandle").setAttribute("aria-expanded",String(open));}
setSide(desktop.matches);
desktop.addEventListener("change",e=>setSide(e.matches));
$("#sideHandle").addEventListener("click",()=>setSide(!document.body.classList.contains("side-open")));
$("#sidebarClose").addEventListener("click",()=>setSide(false));
$("#sideOverlay").addEventListener("click",()=>setSide(false));
$("#heroSideBtn").addEventListener("click",()=>setSide(true));
document.addEventListener("keydown",e=>{if(e.key==="Escape"&&!desktop.matches)setSide(false);});
$$(".side-nav a").forEach(a=>a.addEventListener("click",()=>{if(!desktop.matches)setSide(false);}));
const sideLinks=$$(".side-nav a");
const spy=new IntersectionObserver(entries=>{entries.forEach(en=>{if(en.isIntersecting)sideLinks.forEach(a=>a.classList.toggle("active",a.getAttribute("href")==="#"+en.target.id));});},{rootMargin:"-40% 0px -55% 0px"});
sideLinks.forEach(a=>{const sec=document.querySelector(a.getAttribute("href"));if(sec)spy.observe(sec);});
