<?php
declare(strict_types=1);
require_once dirname(__DIR__) . '/api/bootstrap.php';
enforce_https();
?>
<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>همیار روستا — نیازمندی‌ها، حمل‌ونقل و نوبت پزشک</title>
  <style>
    :root { --primary: #B84A27; --olive: #4E6E3A; --saffron: #C88A1E; --bg: #FBF7F0; --card: #FFFFFF; --text: #241B15; }
    * { box-sizing: border-box; }
    body { margin: 0; font-family: Tahoma, Vazirmatn, sans-serif; background: var(--bg); color: var(--text); font-size: 16px; line-height: 1.7; }
    header { background: var(--primary); color: #fff; padding: 18px 16px; }
    header h1 { margin: 0 0 4px; font-size: 22px; }
    .container { max-width: 820px; margin: 0 auto; padding: 14px; }
    .tabs { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }
    .tab-btn { flex: 1; min-width: 110px; padding: 12px; border: 0; border-radius: 12px; background: #EFE4D6; color: var(--text); font-weight: bold; font-size: 15px; cursor: pointer; }
    .tab-btn.active { background: var(--primary); color: #fff; }
    .card { background: var(--card); border: 1px solid #E2D5C5; border-radius: 16px; padding: 16px; margin-bottom: 12px; }
    input, select, textarea { width: 100%; padding: 12px; margin: 6px 0 12px; border: 1px solid #CBB8A4; border-radius: 10px; font-size: 16px; font-family: inherit; }
    .btn { padding: 12px 18px; border: 0; border-radius: 12px; font-size: 16px; font-weight: bold; cursor: pointer; }
    .btn-primary { background: var(--primary); color: #fff; width: 100%; }
    .btn-olive { background: var(--olive); color: #fff; }
    .btn-danger { background: #B3261E; color: #fff; }
    .price { color: var(--primary); font-weight: bold; font-size: 18px; }
    .pill { display: inline-block; padding: 3px 10px; border-radius: 99px; background: #F3E9DC; font-size: 13px; margin-left: 6px; }
    .hidden { display: none; }
    img.thumb { width: 100%; max-height: 220px; object-fit: cover; border-radius: 12px; margin-bottom: 10px; }
  </style>
</head>
<body>
<header>
  <div class="container">
    <h1 id="siteTitle">همیار روستا</h1>
    <div id="siteSubtitle">نیازمندی‌ها، حمل‌ونقل و نوبت پزشک روستاهای همجوار</div>
  </div>
</header>

<div class="container">
  <div class="tabs">
    <button class="tab-btn active" onclick="showTab('ads', this)">آگهی‌ها</button>
    <button class="tab-btn" onclick="showTab('transport', this)">حمل‌ونقل</button>
    <button class="tab-btn" onclick="showTab('doctors', this)">پزشک و نوبت</button>
    <button class="tab-btn" onclick="showTab('account', this)">حساب من / حریم خصوصی</button>
  </div>

  <!-- Classifieds -->
  <section id="tab-ads">
    <div class="card">
      <input id="searchInput" placeholder="جست‌وجو در آگهی‌ها..." oninput="loadListings()">
      <select id="villageFilter" onchange="loadListings()"><option value="">همه روستاها</option></select>
      <select id="categoryFilter" onchange="loadListings()"><option value="">همه دسته‌ها</option></select>
    </div>
    <div id="listingsBox"></div>
  </section>

  <!-- Transport -->
  <section id="tab-transport" class="hidden">
    <div class="card">
      <h3>رانندگان تأییدشده روستا</h3>
      <p>فقط رانندگانی که مدارک و گواهینامه آن‌ها توسط مدیر تأیید شده نمایش داده می‌شوند.</p>
      <div id="driversBox"></div>
    </div>
  </section>

  <!-- Doctors -->
  <section id="tab-doctors" class="hidden">
    <div id="doctorsBox"></div>
  </section>

  <!-- Account & Privacy -->
  <section id="tab-account" class="hidden">
    <div class="card" id="authBox">
      <h3>ورود یا ثبت‌نام (اختیاری برای دیدن آگهی‌ها)</h3>
      <input id="regName" placeholder="نام و نام خانوادگی (برای ثبت‌نام)">
      <input id="regPhone" placeholder="شماره موبایل (09123456789)">
      <input id="regPass" type="password" placeholder="رمز عبور (حداقل ۶ کاراکتر)">
      <div style="display:flex;gap:8px;">
        <button class="btn btn-primary" onclick="doRegister()">ثبت‌نام</button>
        <button class="btn btn-olive" style="width:100%;" onclick="doLogin()">ورود</button>
      </div>
      <div id="authMsg" style="margin-top:10px;font-weight:bold;"></div>
    </div>
    <div class="card">
      <h3>حریم خصوصی و حذف حساب</h3>
      <p id="privacyText"></p>
      <button class="btn btn-danger" onclick="deleteMyAccount()">حذف دائمی حساب کاربری</button>
    </div>
  </section>
</div>

<script>
// Session token kept strictly in JS memory (never localStorage)
let authToken = null;
const API = '../api/index.php';

function esc(str) {
  const d = document.createElement('div');
  d.textContent = str ?? '';
  return d.innerHTML;
}

function showTab(name, btn) {
  document.querySelectorAll('section').forEach(s => s.classList.add('hidden'));
  document.getElementById('tab-' + name).classList.remove('hidden');
  document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
}

async function init() {
  const cfg = await (await fetch(API + '?route=config')).json();
  document.getElementById('siteTitle').textContent = cfg.app_name || 'همیار روستا';
  document.getElementById('siteSubtitle').textContent = cfg.welcome_subtitle || '';
  document.getElementById('privacyText').textContent = cfg.privacy_policy || '';
  if (cfg.primary_color) document.documentElement.style.setProperty('--primary', cfg.primary_color);

  const vSel = document.getElementById('villageFilter');
  (cfg.villages || []).forEach(v => {
    const o = document.createElement('option');
    o.value = v; o.textContent = v; vSel.appendChild(o);
  });
  const cSel = document.getElementById('categoryFilter');
  (cfg.categories || []).forEach(c => {
    const o = document.createElement('option');
    o.value = c; o.textContent = c; cSel.appendChild(o);
  });

  loadListings();
  loadDrivers();
  loadDoctors();
}

async function loadListings() {
  const q = encodeURIComponent(document.getElementById('searchInput').value);
  const v = encodeURIComponent(document.getElementById('villageFilter').value);
  const c = encodeURIComponent(document.getElementById('categoryFilter').value);
  const list = await (await fetch(`${API}?route=listings&q=${q}&village=${v}&category=${c}`)).json();
  const box = document.getElementById('listingsBox');
  box.innerHTML = '';
  if (!list.length) {
    box.innerHTML = '<div class="card">آگهی‌ای با این مشخصات یافت نشد.</div>';
    return;
  }
  list.forEach(item => {
    const card = document.createElement('div');
    card.className = 'card';
    const price = item.price_toman ? Number(item.price_toman).toLocaleString('fa-IR') + ' تومان' : 'توافقی';
    const safePhoto = (typeof item.photo_url === 'string' && (/^uploads\/[a-f0-9]+\.(jpg|png|webp)$/.test(item.photo_url) || item.photo_url.startsWith('https://')))
      ? item.photo_url : '';
    const safePhone = String(item.seller_phone || '').replace(/[^\d+]/g, '');
    card.innerHTML = `
      ${safePhoto ? `<img class="thumb" src="${esc(safePhoto)}" alt="">` : ''}
      <h3>${esc(item.title)}</h3>
      <div class="price">${esc(price)}</div>
      <p>${esc(item.description)}</p>
      <div><span class="pill">${esc(item.village)}</span><span class="pill">${esc(item.category_name)}</span></div>
      <p style="margin-top:10px;"><a class="btn btn-olive" style="text-decoration:none;display:inline-block;" href="tel:${esc(safePhone)}">تماس با ${esc(item.seller_name)}</a></p>
    `;
    box.appendChild(card);
  });
}

async function loadDrivers() {
  const list = await (await fetch(`${API}?route=drivers`)).json();
  const box = document.getElementById('driversBox');
  box.innerHTML = list.length ? '' : '<p>هنوز راننده تأییدشده‌ای ثبت نشده است.</p>';
  list.forEach(d => {
    const el = document.createElement('div');
    el.className = 'card';
    const safePhone = String(d.phone || '').replace(/[^\d+]/g, '');
    el.innerHTML = `<strong>${esc(d.full_name)}</strong> (${esc(d.vehicle_type)})<br>محدوده: ${esc(d.villages)}<br><a href="tel:${esc(safePhone)}">تماس تلفنی</a>`;
    box.appendChild(el);
  });
}

async function loadDoctors() {
  const list = await (await fetch(`${API}?route=doctors`)).json();
  const box = document.getElementById('doctorsBox');
  box.innerHTML = list.length ? '' : '<div class="card">هنوز پزشک تأییدشده‌ای ثبت نشده است.</div>';
  list.forEach(doc => {
    const el = document.createElement('div');
    el.className = 'card';
    el.innerHTML = `<h3>دکتر ${esc(doc.full_name)} — ${esc(doc.specialty)}</h3><p>${esc(doc.village)} — ${esc(doc.clinic_address)}</p><p>روزهای کاری: ${esc(doc.working_days)}</p>`;
    box.appendChild(el);
  });
}

async function doRegister() {
  const res = await (await fetch(API + '?route=auth/register', {
    method: 'POST', headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({ full_name: regName.value, phone: regPhone.value, password: regPass.value })
  })).json();
  if (res.ok) authToken = res.token;
  authMsg.textContent = res.ok ? 'ثبت‌نام و ورود انجام شد.' : (res.message || 'خطا');
}

async function doLogin() {
  const res = await (await fetch(API + '?route=auth/login', {
    method: 'POST', headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({ phone: regPhone.value, password: regPass.value })
  })).json();
  if (res.ok) authToken = res.token;
  authMsg.textContent = res.ok ? 'ورود موفقیت‌آمیز بود.' : (res.message || 'خطا');
}

async function deleteMyAccount() {
  if (!authToken) { alert('ابتدا وارد حساب شوید.'); return; }
  if (!confirm('آیا از حذف دائمی حساب خود مطمئن هستید؟')) return;
  const res = await (await fetch(API + '?route=auth/account', {
    method: 'DELETE', headers: { 'Authorization': 'Bearer ' + authToken }
  })).json();
  if (res.ok) { authToken = null; alert('حساب شما برای همیشه حذف شد.'); }
}

init();
</script>
</body>
</html>
