// Kullanici girdisini HTML'e basmadan once temizler (XSS korumasi).
// YALNIZCA HTML metin ve tirnakli oznitelik (value="...", data-*="...") baglamlarinda guvenlidir.
// JavaScript baglaminda (onclick="f('...')") KULLANILMAZ: tarayici oznitelik degerini JS'e
// cozumlemeden once HTML-decode eder, bu yuzden &#39; tekrar ' olur. Degerler data-* ile tasinir.
function esc(v) {
    return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const state = {
    token: localStorage.getItem('otel_token') || null,
    user: JSON.parse(localStorage.getItem('otel_user') || 'null'),
    kurallar: {
        checkInSaati: '14:00',
        checkOutSaati: '12:00',
        iptalSuresiSaat: 6,
        paraBirimi: 'TRY'
    },
    roomsCache: [],
    lastLoadedRooms: [],
    customersCache: [],
    customerReservationsCache: [],
    staffReservationsCache: [],
    paymentsCache: []
};

const ODA_RESIM_SECENEKLERI = [
    { label: 'Standart - Şehir Manzaralı', url: '/images/rooms/standart-1.jpg' },
    { label: 'Standart - Bahçe / Çift Yataklı', url: '/images/rooms/standart-2.jpg' },
    { label: 'Deluxe - Deniz Manzaralı Balkon', url: '/images/rooms/deluxe-1.jpg' },
    { label: 'Deluxe - Köşe Süit Tarzı', url: '/images/rooms/deluxe-2.jpg' },
    { label: 'Suit - Jakuzili Panoramik', url: '/images/rooms/suit-1.jpg' },
    { label: 'Suit - Kral / Başkanlık Teraslı', url: '/images/rooms/suit-2.jpg' }
];

function odaResimUrl(oda) {
    if (oda && oda.resimUrl && String(oda.resimUrl).trim()) {
        return String(oda.resimUrl).trim();
    }
    const tip = oda?.odaTipi;
    if (tip === 'DELUXE') return '/images/rooms/deluxe-1.jpg';
    if (tip === 'SUIT') return '/images/rooms/suit-1.jpg';
    return '/images/rooms/standart-1.jpg';
}

function iadeEngelEtiketi(odeme) {
    if (odeme.odemeDurumu === 'IADE_EDILDI') return 'İade Edildi';
    if (odeme.rezervasyonDurumu === 'KONAKLAMADA') return 'Check-in Yapıldı';
    if (odeme.rezervasyonDurumu === 'TAMAMLANDI') return 'Tamamlandı';
    return 'Tarihi Geçmiş';
}

function bugunTarih(gunEkle = 0) {
    const d = new Date();
    d.setDate(d.getDate() + gunEkle);
    const yil = d.getFullYear();
    const ay = String(d.getMonth() + 1).padStart(2, '0');
    const gun = String(d.getDate()).padStart(2, '0');
    return `${yil}-${ay}-${gun}`;
}

function toast(mesaj, hata = false) {
    const box = document.createElement('div');
    box.className = `toast ${hata ? 'toast-err' : 'toast-ok'}`;
    box.textContent = mesaj;
    document.getElementById('toast-container').appendChild(box);
    setTimeout(() => box.remove(), 4200);
}

async function api(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) {
        headers['Authorization'] = `Bearer ${state.token}`;
    }
    const res = await fetch(url, { ...options, headers });
    if (res.status === 204) return null;
    const text = await res.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch (_) {
            data = { hata: text };
        }
    }
    if (res.status === 401 && state.token && !url.startsWith('/api/auth/')) {
        state.token = null;
        state.user = null;
        localStorage.removeItem('otel_token');
        localStorage.removeItem('otel_user');
        gorunumuGuncelle();
        throw new Error('Oturumunuz sona erdi, lütfen tekrar giriş yapın.');
    }
    if (!res.ok) {
        throw new Error(data?.hata || data?.message || `İstek hatası (${res.status})`);
    }
    return data;
}

function paraFormat(tutar) {
    if (tutar === null || tutar === undefined) return '-';
    return `${Number(tutar).toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ₺`;
}

function durumBadge(durum) {
    const map = {
        MUSAIT: 'st-success',
        ONAYLANDI: 'st-info',
        ODENDI: 'st-success',
        TAMAMLANDI: 'st-success',
        KONAKLAMADA: 'st-warn',
        DOLU: 'st-warn',
        REZERVE: 'st-info',
        BEKLEMEDE: 'st-warn',
        TEMIZLIKTE: 'st-warn',
        KISMI: 'st-warn',
        BAKIMDA: 'st-danger',
        IPTAL_EDILDI: 'st-danger',
        ODENMEDI: 'st-danger',
        IADE_EDILDI: 'st-danger',
        ODEME_IADE_EDILDI: 'st-warn',
        ODEME_ALINDI: 'st-success'
    };
    return `<span class="status-badge ${map[durum] || 'st-muted'}">${esc(durum)}</span>`;
}

function oturumKaydet(girisYaniti) {
    state.token = girisYaniti.token;
    state.user = girisYaniti;
    localStorage.setItem('otel_token', girisYaniti.token);
    localStorage.setItem('otel_user', JSON.stringify(girisYaniti));
    gorunumuGuncelle();
}

function cikisYap() {
    state.token = null;
    state.user = null;
    state.roomsCache = [];
    state.lastLoadedRooms = [];
    state.customersCache = [];
    state.paymentsCache = [];
    state.staffReservationsCache = [];
    state.customerReservationsCache = [];
    localStorage.removeItem('otel_token');
    localStorage.removeItem('otel_user');
    ['staff-stats', 'staff-reservations-list', 'staff-rooms-list', 'staff-customers-list', 'staff-payments-list', 'staff-logs-list']
        .forEach(id => {
            const el = document.getElementById(id);
            if (el) el.innerHTML = '';
        });
    gorunumuGuncelle();
    toast('Oturum kapatıldı.');
}

async function gorunumuGuncelle() {
    const nav = document.getElementById('nav-actions');
    const pubView = document.getElementById('public-view');
    const custView = document.getElementById('customer-view');
    const staffView = document.getElementById('staff-view');

    pubView.classList.add('hidden');
    custView.classList.add('hidden');
    staffView.classList.add('hidden');

    if (!state.token || !state.user) {
        nav.innerHTML = `<span class="user-chip">Ziyaretçi Modu</span>`;
        pubView.classList.remove('hidden');
        publicOdaAra();
        return;
    }

    nav.innerHTML = `
        <span class="user-chip">${esc(state.user.ad)} ${esc(state.user.soyad)} (${esc(state.user.kullaniciKodu)} • ${esc(state.user.rol)})</span>
        <button class="btn btn-gold btn-sm" data-action="cikis">Çıkış Yap</button>
    `;

    if (state.user.rol === 'MUSTERI') {
        custView.classList.remove('hidden');
        await Promise.all([
            custOdaAra(),
            yukleMusteriRezervasyonlari(),
            yukleMusteriGecmis(),
            yukleBildirimler(),
            yukleProfil()
        ]);
    } else {
        staffView.classList.remove('hidden');
        const sekmeler = {
            ADMIN: ['reservations', 'rooms', 'customers', 'payments', 'logs'],
            RESEPSIYONIST: ['reservations', 'rooms', 'customers'],
            MUHASEBE: ['payments', 'reservations'],
            KAT_GOREVLISI: ['rooms']
        }[state.user.rol] || [];
        const staffStats = document.getElementById('staff-stats');
        if (staffStats && !izinli('ADMIN', 'RESEPSIYONIST', 'KAT_GOREVLISI')) {
            staffStats.innerHTML = '';
        }
        document.querySelectorAll('#staff-tabs .subnav-btn').forEach(b => b.classList.toggle('hidden', !sekmeler.includes(b.dataset.stab)));
        document.querySelector(`#staff-tabs [data-stab="${sekmeler[0]}"]`)?.click();
        document.querySelectorAll('[onclick="acYeniOdaModal()"]').forEach(b => b.classList.toggle('hidden', !izinli('ADMIN')));
        document.querySelectorAll('[onclick="acYeniMusteriModal()"], [onclick="acPersonelRezervasyonModal()"]').forEach(b => b.classList.toggle('hidden', !izinli('ADMIN', 'RESEPSIYONIST')));
        const yukleyiciler = { rooms: yuklePersonelOdalar, reservations: yuklePersonelRezervasyonlar,
            customers: yuklePersonelMusteriler, payments: yuklePersonelOdemeler, logs: yukleIslemLoglari };
        await Promise.all(sekmeler.map(s => yukleyiciler[s]()));
    }
}

/* --- Auth --- */
async function girisYap(kimlik, sifre) {
    try {
        const res = await api('/api/auth/giris', {
            method: 'POST',
            body: JSON.stringify({ kimlik, sifre })
        });
        oturumKaydet(res);
        toast(`Hoş geldiniz, ${res.ad} ${res.soyad}`);
    } catch (e) {
        toast(e.message, true);
    }
}

document.querySelectorAll('[data-auth-tab]').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('[data-auth-tab]').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        const tab = btn.dataset.authTab;
        document.getElementById('login-form').classList.toggle('hidden', tab !== 'login');
        document.getElementById('register-form').classList.toggle('hidden', tab !== 'register');
    });
});

document.getElementById('login-form').addEventListener('submit', async e => {
    e.preventDefault();
    await girisYap(
        document.getElementById('login-kimlik').value,
        document.getElementById('login-sifre').value
    );
});

document.getElementById('register-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const res = await api('/api/auth/kayit', {
            method: 'POST',
            body: JSON.stringify({
                ad: document.getElementById('reg-ad').value,
                soyad: document.getElementById('reg-soyad').value,
                eposta: document.getElementById('reg-eposta').value,
                telefon: document.getElementById('reg-telefon').value,
                kullaniciAdi: document.getElementById('reg-kullaniciAdi').value,
                sifre: document.getElementById('reg-sifre').value,
                adres: document.getElementById('reg-adres').value
            })
        });
        oturumKaydet(res);
        toast(`Kayıt tamamlandı! Müşteri numaranız: ${res.kullaniciKodu}`);
    } catch (err) {
        toast(err.message, true);
    }
});

/* --- Oda Arama (Ziyaretci & Musteri) --- */
function odaKartlariCiz(containerId, odalar, giris, cikis, kisi, rezervasyonAktif) {
    const el = document.getElementById(containerId);
    if (!odalar.length) {
        el.innerHTML = `<p style="color: var(--muted); grid-column: 1/-1;">Seçilen tarih ve kriterlere uygun müsait oda bulunamadı.</p>`;
        return;
    }
    el.innerHTML = odalar.map(o => `
        <div class="room-card">
            <div>
                <div class="room-media">
                    <img src="${esc(odaResimUrl(o))}" alt="Oda #${esc(o.odaNumarasi)} (${esc(o.odaTipi)})" loading="lazy">
                    <span class="room-type-pill">${esc(o.odaTipi)}</span>
                </div>
                <div class="room-head">
                    <strong>Oda #${esc(o.odaNumarasi)} (${esc(o.odaTipi)})</strong>
                    ${durumBadge(o.aramaIcinMusait ? 'MUSAIT' : o.durum)}
                </div>
                <p style="font-size:0.84rem; color:var(--muted); margin:6px 0;">Kat ${o.kat} • Maks. ${o.kapasite} Kişi • Konfor x${o.konforCarpani}</p>
                <p style="font-size:0.86rem; margin-bottom:8px;">${esc(o.ozellikler || '')}</p>
                <div class="feature-chips">
                    ${(o.varsayilanDonanimlar || []).slice(0, 4).map(d => `<span class="chip">${esc(d)}</span>`).join('')}
                </div>
            </div>
            <div>
                <div class="room-head" style="margin-bottom:10px;">
                    <span class="room-price">${paraFormat(o.gecelikFiyat)} <small style="font-size:0.75rem;color:var(--muted)">/ gece</small></span>
                    ${o.tahminiKonaklamaTutari ? `<small style="font-weight:700;color:var(--success)">Tahmini: ${paraFormat(o.tahminiKonaklamaTutari)}</small>` : ''}
                </div>
                ${rezervasyonAktif
                    ? `<button class="btn btn-gold" style="width:100%" data-action="rez-modal" data-oda-id="${esc(o.id)}" data-oda-no="${esc(o.odaNumarasi)}" data-oda-tip="${esc(o.odaTipi)}" data-giris="${esc(giris)}" data-cikis="${esc(cikis)}" data-kisi="${esc(kisi)}">Rezervasyon Yap</button>`
                    : `<small style="color:var(--muted)">Rezervasyon için giriş yapınız.</small>`}
            </div>
        </div>
    `).join('');
}

async function publicOdaAra() {
    const giris = document.getElementById('pub-giris').value;
    const cikis = document.getElementById('pub-cikis').value;
    const kisi = document.getElementById('pub-kisi').value;
    const tip = document.getElementById('pub-tip').value;
    try {
        const params = new URLSearchParams({ girisTarihi: giris, cikisTarihi: cikis, kisiSayisi: kisi });
        if (tip) params.append('odaTipi', tip);
        const odalar = await api(`/api/odalar/musait?${params}`);
        odaKartlariCiz('public-rooms-grid', odalar, giris, cikis, kisi, false);
    } catch (e) {
        document.getElementById('public-rooms-grid').innerHTML = `<p style="color: var(--danger); grid-column: 1/-1;">${esc(e.message)}</p>`;
        toast(e.message, true);
    }
}

async function custOdaAra() {
    const giris = document.getElementById('cust-giris').value;
    const cikis = document.getElementById('cust-cikis').value;
    const kisi = document.getElementById('cust-kisi').value;
    const tip = document.getElementById('cust-tip').value;
    try {
        const params = new URLSearchParams({ girisTarihi: giris, cikisTarihi: cikis, kisiSayisi: kisi });
        if (tip) params.append('odaTipi', tip);
        const odalar = await api(`/api/odalar/musait?${params}`);
        odaKartlariCiz('cust-rooms-grid', odalar, giris, cikis, kisi, true);
    } catch (e) {
        document.getElementById('cust-rooms-grid').innerHTML = `<p style="color: var(--danger); grid-column: 1/-1;">${esc(e.message)}</p>`;
        toast(e.message, true);
    }
}

document.getElementById('public-search-form').addEventListener('submit', e => { e.preventDefault(); publicOdaAra(); });
document.getElementById('cust-search-form').addEventListener('submit', e => { e.preventDefault(); custOdaAra(); });

/* --- Musteri Sekmeleri & Islemleri --- */
document.querySelectorAll('#customer-tabs .subnav-btn').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('#customer-tabs .subnav-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        document.querySelectorAll('.ctab-panel').forEach(p => p.classList.add('hidden'));
        document.getElementById(`ctab-${btn.dataset.ctab}`).classList.remove('hidden');
    });
});

function fiyatBilgiKutusuHtml() {
    const checkIn = state.kurallar?.checkInSaati || '14:00';
    const iptalSaat = state.kurallar?.iptalSuresiSaat ?? 6;
    return `
        <div class="info-box">
            <strong>Fiyatlandırma ve İptal Bilgisi</strong>
            <ul class="info-list">
                <li><strong>Hafta Sonu Ücret Artışı:</strong> Cuma ve Cumartesi gecelerinde gecelik ücrete <strong>+%15</strong> fark uygulanır.</li>
                <li><strong>Uzun Konaklama İndirimi:</strong> 5 gece ve üzeri konaklamalarda <strong>%12</strong> indirim uygulanır.</li>
                <li>Diğer günlerde <strong>Standart Tarife</strong> geçerlidir; seçim tarihlerinize göre tutar otomatik hesaplanır.</li>
                <li><strong>İptal ve İade:</strong> Rezervasyon, check-in saatinden (${esc(checkIn)}) en az <strong>${esc(iptalSaat)} saat önce</strong> iptal edilebilir; daha az süre kalmışsa iptal edilemez. Ödemesi yapılmışsa ücret otomatik iade edilir.</li>
            </ul>
        </div>
    `;
}

function sonIptalHesapla(girisTarihi) {
    const [yil, ay, gun] = String(girisTarihi).split('-').map(Number);
    const [saat, dk] = String(state.kurallar?.checkInSaati || '14:00').split(':').map(Number);
    const iptalSaat = state.kurallar?.iptalSuresiSaat ?? 6;
    const deadline = new Date(yil, ay - 1, gun, saat || 14, dk || 0, 0, 0);
    deadline.setHours(deadline.getHours() - iptalSaat);
    const pad = n => String(n).padStart(2, '0');
    const metin = `${pad(deadline.getDate())}.${pad(deadline.getMonth() + 1)}.${deadline.getFullYear()} ${pad(deadline.getHours())}:${pad(deadline.getMinutes())}`;
    return { deadline, metin, suresiGecti: new Date() > deadline };
}

function onizlemeHtml(p) {
    return `
        <div><strong>${esc(p.geceSayisi)} Gece</strong> • ${esc(p.stratejiAciklamasi)}</div>
        <div>Temel Oda Tutarı: <strong>${paraFormat(p.temelTutar)}</strong> | Ek Hizmetler: <strong>${paraFormat(p.ekHizmetTutari)}</strong></div>
        <div style="font-size:1.05rem; margin-top:4px; color:var(--navy);">Toplam Tutar: <strong>${paraFormat(p.toplamTutar)}</strong></div>
    `;
}

function acRezervasyonModal(odaId, odaNo, odaTipi, giris, cikis, kisi) {
    acModal(`Oda #${odaNo} (${odaTipi}) Rezervasyonu`, `
        <form id="rez-create-form" class="form-stack">
            <div class="grid-2">
                <label>Giriş Tarihi <input type="date" id="m-rez-giris" value="${esc(giris)}" required></label>
                <label>Çıkış Tarihi <input type="date" id="m-rez-cikis" value="${esc(cikis)}" required></label>
            </div>
            <label>Kişi Sayısı <input type="number" id="m-rez-kisi" min="1" value="${esc(kisi)}" required></label>
            ${fiyatBilgiKutusuHtml()}
            <div>
                <strong style="font-size:0.85rem;">Ek Hizmetler (Decorator Deseni)</strong>
                <div style="display:flex; gap:14px; flex-wrap:wrap; margin-top:6px;">
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="ekHizmet" value="KAHVALTI"> Kahvaltı (+250₺/kişi/gün)</label>
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="ekHizmet" value="SPA"> SPA & Havuz (+400₺/gün)</label>
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="ekHizmet" value="GEC_CIKIS"> Geç Check-Out (+500₺)</label>
                </div>
            </div>
            <label>Özel Notlar <textarea id="m-rez-not" rows="2" placeholder="Varsa talebinizi yazın..."></textarea></label>
            <div id="m-rez-onizleme" class="price-box">Fiyat hesaplanıyor...</div>
            <button type="submit" class="btn btn-gold">Rezervasyon Oluştur</button>
        </form>
    `);

    const fiyatGuncelle = async () => {
        const seciliHizmetler = [...document.querySelectorAll('input[name="ekHizmet"]:checked')].map(c => c.value);
        try {
            const p = await api('/api/rezervasyonlar/onizleme', {
                method: 'POST',
                body: JSON.stringify({
                    odaId,
                    girisTarihi: document.getElementById('m-rez-giris').value,
                    cikisTarihi: document.getElementById('m-rez-cikis').value,
                    kisiSayisi: Number(document.getElementById('m-rez-kisi').value),
                    ekHizmetler: seciliHizmetler
                })
            });
            document.getElementById('m-rez-onizleme').innerHTML = onizlemeHtml(p);
        } catch (err) {
            document.getElementById('m-rez-onizleme').innerHTML = `<span style="color:var(--danger)">${esc(err.message)}</span>`;
        }
    };

    ['m-rez-giris', 'm-rez-cikis', 'm-rez-kisi'].forEach(id => {
        document.getElementById(id).addEventListener('change', fiyatGuncelle);
    });
    document.querySelectorAll('input[name="ekHizmet"]').forEach(c => c.addEventListener('change', fiyatGuncelle));
    fiyatGuncelle();

    document.getElementById('rez-create-form').addEventListener('submit', async e => {
        e.preventDefault();
        const seciliHizmetler = [...document.querySelectorAll('input[name="ekHizmet"]:checked')].map(c => c.value);
        try {
            const rez = await api('/api/rezervasyonlar', {
                method: 'POST',
                body: JSON.stringify({
                    odaId,
                    girisTarihi: document.getElementById('m-rez-giris').value,
                    cikisTarihi: document.getElementById('m-rez-cikis').value,
                    kisiSayisi: Number(document.getElementById('m-rez-kisi').value),
                    ekHizmetler: seciliHizmetler,
                    ozelNotlar: document.getElementById('m-rez-not').value
                })
            });
            kapatModal();
            toast(`Rezervasyon oluşturuldu: ${rez.rezervasyonKodu}`);
            await Promise.all([custOdaAra(), yukleMusteriRezervasyonlari(), yukleBildirimler()]);
        } catch (err) {
            toast(err.message, true);
        }
    });
}

async function yukleMusteriRezervasyonlari() {
    const liste = await api('/api/rezervasyonlar/benim');
    state.customerReservationsCache = liste;
    const el = document.getElementById('cust-reservations-list');
    if (!liste.length) {
        el.innerHTML = `<p style="color:var(--muted)">Henüz rezervasyonunuz bulunmamaktadır.</p>`;
        return;
    }
    el.innerHTML = `<table>
        <thead><tr><th>Kod</th><th>Oda</th><th>Tarihler</th><th>Kişi</th><th>Toplam</th><th>Ödeme</th><th>Durum</th><th>İşlemler</th></tr></thead>
        <tbody>
        ${liste.map(r => {
            const iptalBilgi = sonIptalHesapla(r.girisTarihi);
            const iptalSaat = state.kurallar?.iptalSuresiSaat ?? 6;
            const sonIptalNotu = (r.durum === 'ONAYLANDI' && !r.tarihiGecmis)
                ? (iptalBilgi.suresiGecti
                    ? `<br><small style="color:var(--danger)">Son iptal süresi doldu (${esc(iptalBilgi.metin)} • ${esc(iptalSaat)}s kuralı)</small>`
                    : `<br><small style="color:var(--muted)">En geç iptal: ${esc(iptalBilgi.metin)} (Check-in'den ${esc(iptalSaat)}s önce)</small>`)
                : (r.tarihiGecmis && r.durum !== 'TAMAMLANDI' && r.durum !== 'IPTAL_EDILDI'
                    ? `<br><small style="color:var(--muted)">Konaklama tarihi geçmiş</small>`
                    : '');
            const odemeAcik = !r.tarihiGecmis && r.durum !== 'IPTAL_EDILDI' && r.durum !== 'TAMAMLANDI' && r.genelOdemeDurumu !== 'ODENDI';
            const iptalAcik = !r.tarihiGecmis && (r.durum === 'BEKLEMEDE' || r.durum === 'ONAYLANDI');
            return `<tr>
            <td><strong>${esc(r.rezervasyonKodu)}</strong></td>
            <td>#${esc(r.odaNumarasi)} (${esc(r.odaTipi)})</td>
            <td>${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)} (${esc(r.geceSayisi)}g)${sonIptalNotu}</td>
            <td>${r.kisiSayisi}</td>
            <td>${paraFormat(r.toplamTutar)}</td>
            <td>${durumBadge(r.genelOdemeDurumu)}</td>
            <td>${durumBadge(r.durum)}</td>
            <td class="action-group">
                <button class="btn btn-outline btn-sm" data-action="rez-detay" data-id="${esc(r.id)}">Detay</button>
                ${odemeAcik
                    ? `<button class="btn btn-outline btn-sm" data-action="kart-modal" data-id="${esc(r.id)}" data-kod="${esc(r.rezervasyonKodu)}">Öde</button>`
                    : ''}
                ${iptalAcik
                    ? `<button class="btn btn-danger btn-sm" data-action="rez-iptal" data-id="${esc(r.id)}">İptal Et</button>`
                    : ''}
            </td>
        </tr>`;
        }).join('')}
        </tbody>
    </table>`;
}

async function acKartOdemeModal(rezervasyonId, kod) {
    const [liste, odemeler] = await Promise.all([
        api('/api/rezervasyonlar/benim'),
        api(`/api/odemeler/rezervasyon/${rezervasyonId}`)
    ]);
    const odenen = odemeler.filter(o => o.odemeDurumu !== 'IADE_EDILDI').reduce((t, o) => t + Number(o.tutar), 0);
    const kalan = Number(liste.find(r => r.id === rezervasyonId).toplamTutar) - odenen;
    const alan = (id, etiket, ek) => `<label style="display:block;margin-bottom:10px">${etiket}
        <input id="${id}" ${ek} style="display:block;width:100%"></label>`;
    acModal(`Ödeme: ${kod}`, `
        <p style="margin-bottom:12px">Ödenecek tutar: <strong>${paraFormat(kalan)}</strong></p>
        ${alan('kart-sahibi', 'Kart üzerindeki isim', 'autocomplete="off"')}
        ${alan('kart-no', 'Kart numarası', 'inputmode="numeric" maxlength="19" placeholder="4242 4242 4242 4242"')}
        ${alan('kart-skt', 'Son kullanma (AA/YY)', 'inputmode="numeric" maxlength="5" placeholder="12/28"')}
        ${alan('kart-cvv', 'CVV', 'type="password" inputmode="numeric" maxlength="3"')}
        <p style="font-size:0.8rem;color:var(--muted);margin-bottom:12px">Deneme ödemesidir, gerçek para çekilmez. Gerçek kart bilgisi girmeyin.</p>
        <button id="kart-ode-btn" class="btn btn-primary" data-action="kart-ode" data-id="${esc(rezervasyonId)}">Ödemeyi tamamla</button>`);

    const sktInput = document.getElementById('kart-skt');
    sktInput.addEventListener('input', e => {
        const rakamlar = sktInput.value.replace(/\D/g, '').slice(0, 4);
        if (rakamlar.length >= 3) {
            sktInput.value = `${rakamlar.slice(0, 2)}/${rakamlar.slice(2)}`;
        } else if (rakamlar.length === 2 && e.inputType !== 'deleteContentBackward') {
            sktInput.value = `${rakamlar}/`;
        } else {
            sktInput.value = rakamlar;
        }
    });
}

async function kartlaOde(rezervasyonId) {
    const deger = id => document.getElementById(id).value.trim();
    const btn = document.getElementById('kart-ode-btn');
    btn.disabled = true; // cift tiklamada iki odeme olusmasin
    try {
        await api('/api/odemeler/kart', { method: 'POST', body: JSON.stringify({
            rezervasyonId,
            kartSahibi: deger('kart-sahibi'),
            kartNumarasi: deger('kart-no').replace(/\s/g, ''),
            sonKullanma: deger('kart-skt'),
            cvv: deger('kart-cvv')
        }) });
        kapatModal();
        toast('Ödemeniz alındı.');
        await Promise.all([yukleMusteriRezervasyonlari(), yukleMusteriGecmis(), yukleBildirimler()]);
    } catch (e) {
        toast(e.message, true);
        btn.disabled = false;
    }
}

async function yukleMusteriGecmis() {
    const liste = await api('/api/rezervasyonlar/gecmis-konaklamalar');
    const el = document.getElementById('cust-history-list');
    if (!liste.length) {
        el.innerHTML = `<p style="color:var(--muted)">Tamamlanmış geçmiş konaklamanız bulunmamaktadır.</p>`;
        return;
    }
    el.innerHTML = `<table>
        <thead><tr><th>Kod</th><th>Oda</th><th>Giriş - Çıkış</th><th>Gece</th><th>Toplam Ücret</th><th>Ödeme Durumu</th></tr></thead>
        <tbody>
        ${liste.map(r => `<tr>
            <td><strong>${esc(r.rezervasyonKodu)}</strong></td>
            <td>#${esc(r.odaNumarasi)} (${esc(r.odaTipi)})</td>
            <td>${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)}</td>
            <td>${esc(r.geceSayisi)} Gece</td>
            <td><strong>${paraFormat(r.toplamTutar)}</strong></td>
            <td>${durumBadge(r.genelOdemeDurumu)}</td>
        </tr>`).join('')}
        </tbody>
    </table>`;
}

async function yukleBildirimler() {
    const liste = await api('/api/sistem/bildirimler');
    const okunmamis = liste.filter(b => !b.okundu).length;
    const badge = document.getElementById('notif-badge');
    badge.textContent = okunmamis;
    badge.classList.toggle('hidden', okunmamis === 0);

    const el = document.getElementById('cust-notifications-list');
    if (!liste.length) {
        el.innerHTML = `<p style="color:var(--muted)">Bildiriminiz bulunmuyor.</p>`;
        return;
    }
    el.innerHTML = liste.map(b => `
        <div class="notif-item ${b.okundu ? '' : 'unread'}">
            <div>
                <strong>${esc(b.baslik)}</strong>
                <p style="font-size:0.86rem; color:var(--muted)">${esc(b.mesaj)}</p>
            </div>
            ${b.okundu ? `<span class="chip">Okundu</span>` : `<button class="btn btn-outline btn-sm" data-action="bildirim-oku" data-id="${esc(b.id)}">Okundu İşaretle</button>`}
        </div>
    `).join('');
}

async function bildirimOku(id) {
    await api(`/api/sistem/bildirimler/${id}/okundu`, { method: 'PATCH' });
    await yukleBildirimler();
}

async function yukleProfil() {
    const p = await api('/api/musteriler/profil');
    document.getElementById('prof-no').value = p.musteriNo;
    document.getElementById('prof-ad').value = p.ad;
    document.getElementById('prof-soyad').value = p.soyad;
    document.getElementById('prof-eposta').value = p.eposta;
    document.getElementById('prof-telefon').value = p.telefon;
    document.getElementById('prof-adres').value = p.adres || '';
}

document.getElementById('profile-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const guncel = await api('/api/musteriler/profil', {
            method: 'PUT',
            body: JSON.stringify({
                ad: document.getElementById('prof-ad').value,
                soyad: document.getElementById('prof-soyad').value,
                eposta: document.getElementById('prof-eposta').value,
                telefon: document.getElementById('prof-telefon').value,
                adres: document.getElementById('prof-adres').value
            })
        });
        state.user.ad = guncel.ad;
        state.user.soyad = guncel.soyad;
        localStorage.setItem('otel_user', JSON.stringify(state.user));
        const chip = document.querySelector('#nav-actions .user-chip');
        if (chip) chip.textContent = `${state.user.ad} ${state.user.soyad} (${state.user.kullaniciKodu} • ${state.user.rol})`;
        toast('Profil bilgileriniz güncellendi.');
    } catch (err) {
        toast(err.message, true);
    }
});

document.getElementById('password-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const res = await api('/api/musteriler/sifre', {
            method: 'PUT',
            body: JSON.stringify({
                mevcutSifre: document.getElementById('pwd-mevcut').value,
                yeniSifre: document.getElementById('pwd-yeni').value
            })
        });
        e.target.reset();
        toast(res.mesaj);
    } catch (err) {
        toast(err.message, true);
    }
});

/* --- Personel Paneli --- */
document.querySelectorAll('#staff-tabs .subnav-btn').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('#staff-tabs .subnav-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        document.querySelectorAll('.stab-panel').forEach(p => p.classList.add('hidden'));
        document.getElementById(`stab-${btn.dataset.stab}`).classList.remove('hidden');
    });
});

async function yuklePersonelOdalar() {
    const params = new URLSearchParams();
    const no = document.getElementById('f-oda-no').value;
    const tip = document.getElementById('f-oda-tip').value;
    const kap = document.getElementById('f-oda-kapasite').value;
    const dur = document.getElementById('f-oda-durum').value;
    if (no) params.append('odaNumarasi', no);
    if (tip) params.append('odaTipi', tip);
    if (kap) params.append('minKapasite', kap);
    if (dur) params.append('durum', dur);

    const odalar = await api(`/api/odalar?${params}`);
    state.lastLoadedRooms = odalar;
    if (!no && !tip && !kap && !dur) {
        state.roomsCache = odalar;
        istatistikCiz();
    }

    document.getElementById('staff-rooms-list').innerHTML = `<table>
        <thead><tr><th>Görsel</th><th>Oda No</th><th>Tip</th><th>Kat</th><th>Kapasite</th><th>Gecelik Fiyat</th><th>Durum</th><th>Özellikler</th><th>İşlemler</th></tr></thead>
        <tbody>
        ${odalar.map(o => `<tr>
            <td><img class="room-thumb" src="${esc(odaResimUrl(o))}" alt="Oda #${esc(o.odaNumarasi)}"></td>
            <td><strong>#${esc(o.odaNumarasi)}</strong></td>
            <td>${esc(o.odaTipi)}</td>
            <td>${esc(o.kat)}. Kat</td>
            <td>${esc(o.kapasite)} Kişi</td>
            <td>${paraFormat(o.gecelikFiyat)}</td>
            <td>${durumBadge(o.durum)}</td>
            <td style="max-width:220px;font-size:0.8rem">${esc(o.ozellikler || '')}</td>
            <td class="action-group">
                ${izinli('ADMIN') ? `<button class="btn btn-outline btn-sm" data-action="oda-duzenle" data-id="${esc(o.id)}">Düzenle</button>` : ''}
                ${izinli('ADMIN', 'KAT_GOREVLISI') ? `<select class="btn-sm" data-change="oda-durum" data-id="${esc(o.id)}">
                    <option value="">Durum Seç...</option>
                    ${(izinli('KAT_GOREVLISI') ? ['MUSAIT','TEMIZLIKTE','BAKIMDA'] : ['MUSAIT','REZERVE','DOLU','TEMIZLIKTE','BAKIMDA']).map(d => `<option value="${esc(d)}" ${o.durum===d?'disabled':''}>${esc(d)}</option>`).join('')}
                </select>` : ''}
                ${izinli('ADMIN') ? `<button class="btn btn-danger btn-sm" data-action="oda-sil" data-id="${esc(o.id)}" data-oda-no="${esc(o.odaNumarasi)}">Sil</button>` : ''}
            </td>
        </tr>`).join('')}
        </tbody>
    </table>`;
}

const izinli = (...roller) => roller.includes(state.user?.rol);

async function personelVerileriniYenile({
    rezervasyonlar = false,
    odalar = false,
    musteriler = false,
    odemeler = false,
    loglar = false
} = {}) {
    const gorevler = [];
    if (rezervasyonlar && izinli('ADMIN', 'RESEPSIYONIST', 'MUHASEBE')) gorevler.push(yuklePersonelRezervasyonlar());
    if (odalar && izinli('ADMIN', 'RESEPSIYONIST', 'KAT_GOREVLISI')) gorevler.push(yuklePersonelOdalar());
    if (musteriler && izinli('ADMIN', 'RESEPSIYONIST')) gorevler.push(yuklePersonelMusteriler());
    if (odemeler && izinli('ADMIN', 'MUHASEBE')) gorevler.push(yuklePersonelOdemeler());
    if (loglar && izinli('ADMIN')) gorevler.push(yukleIslemLoglari());
    await Promise.all(gorevler);
}

function istatistikCiz() {
    const odalar = state.roomsCache || [];
    const say = d => odalar.filter(o => o.durum === d).length;
    document.getElementById('staff-stats').innerHTML = `
        <div class="stat-box"><small>Toplam Oda</small><strong>${odalar.length}</strong></div>
        <div class="stat-box"><small>Müsait Oda</small><strong style="color:var(--success)">${say('MUSAIT')}</strong></div>
        <div class="stat-box"><small>Rezerve Oda</small><strong style="color:var(--info)">${say('REZERVE')}</strong></div>
        <div class="stat-box"><small>Dolu (Konaklama)</small><strong style="color:var(--warn)">${say('DOLU')}</strong></div>
        <div class="stat-box"><small>Temizlik / Bakım</small><strong style="color:var(--danger)">${say('TEMIZLIKTE') + say('BAKIMDA')}</strong></div>
    `;
}

async function odaDurumDegistir(odaId, durum) {
    if (!durum) return;
    try {
        await api(`/api/odalar/${odaId}/durum`, {
            method: 'PATCH',
            body: JSON.stringify({ durum })
        });
        toast(`Oda durumu '${durum}' olarak güncellendi.`);
        await yuklePersonelOdalar();
    } catch (err) {
        toast(err.message, true);
        await yuklePersonelOdalar();
    }
}

async function odaSil(odaId, odaNumarasi) {
    if (!window.confirm(`#${odaNumarasi} numaralı oda kalıcı olarak silinecek. Devam edilsin mi?`)) return;
    try {
        await api(`/api/odalar/${odaId}`, { method: 'DELETE' });
        toast(`Oda #${odaNumarasi} silindi.`);
    } catch (err) {
        toast(err.message, true);
    }
    await yuklePersonelOdalar();
}

function resimSeciciHtml(selectId, inputId, mevcutUrl = '') {
    const secenekler = ODA_RESIM_SECENEKLERI
        .map(s => `<option value="${esc(s.url)}" ${mevcutUrl === s.url ? 'selected' : ''}>${esc(s.label)}</option>`)
        .join('');
    return `
        <label>Hazır Oda Görseli Seç
            <select id="${esc(selectId)}">
                <option value="">Oda tipine göre varsayılan / özel URL</option>
                ${secenekler}
            </select>
        </label>
        <label>Oda Görsel URL <input type="text" id="${esc(inputId)}" value="${esc(mevcutUrl)}" placeholder="/images/rooms/standart-1.jpg"></label>
    `;
}

function baglaResimSecici(selectId, inputId) {
    const sel = document.getElementById(selectId);
    const inp = document.getElementById(inputId);
    if (!sel || !inp) return;
    sel.addEventListener('change', () => {
        if (sel.value) inp.value = sel.value;
    });
}

function acYeniOdaModal() {
    acModal('Yeni Oda Ekle (Factory Deseni)', `
        <form id="new-room-form" class="form-stack">
            <div class="grid-2">
                <label>Oda Numarası <input type="text" id="nr-no" required placeholder="Örn: 401"></label>
                <label>Oda Tipi
                    <select id="nr-tip">
                        <option value="STANDART">Standart</option>
                        <option value="DELUXE">Deluxe</option>
                        <option value="SUIT">Suit</option>
                    </select>
                </label>
            </div>
            <div class="grid-2">
                <label>Kapasite <input type="number" id="nr-kap" min="1" value="2" required></label>
                <label>Kat <input type="number" id="nr-kat" min="1" value="1" required></label>
            </div>
            <label>Gecelik Fiyat (₺) <input type="number" id="nr-fiyat" min="1" step="0.01" value="2200" required></label>
            <label>Özellikler <input type="text" id="nr-ozellik" placeholder="Wi-Fi, Klima, Manzara..."></label>
            ${resimSeciciHtml('nr-resim-sec', 'nr-resim')}
            <button type="submit" class="btn btn-primary">Odayı Oluştur</button>
        </form>
    `);
    baglaResimSecici('nr-resim-sec', 'nr-resim');
    document.getElementById('new-room-form').addEventListener('submit', async e => {
        e.preventDefault();
        try {
            await api('/api/odalar', {
                method: 'POST',
                body: JSON.stringify({
                    odaNumarasi: document.getElementById('nr-no').value,
                    odaTipi: document.getElementById('nr-tip').value,
                    kapasite: Number(document.getElementById('nr-kap').value),
                    gecelikFiyat: Number(document.getElementById('nr-fiyat').value),
                    ozellikler: document.getElementById('nr-ozellik').value,
                    kat: Number(document.getElementById('nr-kat').value),
                    resimUrl: document.getElementById('nr-resim').value
                })
            });
            kapatModal();
            toast('Yeni oda eklendi.');
            await yuklePersonelOdalar();
        } catch (err) {
            toast(err.message, true);
        }
    });
}

function acOdaGuncelleModal(id) {
    const oda = (state.lastLoadedRooms || []).find(r => r.id === id) || (state.roomsCache || []).find(r => r.id === id);
    if (!oda) { toast('Oda bilgisi bulunamadı.', true); return; }
    const escOzellik = esc(oda.ozellikler || '');
    acModal(`Oda #${oda.odaNumarasi} Düzenle`, `
        <form id="edit-room-form" class="form-stack">
            <div class="grid-2">
                <label>Kapasite <input type="number" id="er-kap" min="1" value="${esc(oda.kapasite)}" required></label>
                <label>Kat <input type="number" id="er-kat" min="1" value="${esc(oda.kat)}" required></label>
            </div>
            <label>Gecelik Fiyat (₺) <input type="number" id="er-fiyat" min="1" step="0.01" value="${esc(oda.gecelikFiyat)}" required></label>
            <label>Özellikler <input type="text" id="er-ozellik" value="${escOzellik}"></label>
            ${resimSeciciHtml('er-resim-sec', 'er-resim', oda.resimUrl || '')}
            <button type="submit" class="btn btn-primary">Değişiklikleri Kaydet</button>
        </form>
    `);
    baglaResimSecici('er-resim-sec', 'er-resim');
    document.getElementById('edit-room-form').addEventListener('submit', async e => {
        e.preventDefault();
        try {
            await api(`/api/odalar/${id}`, {
                method: 'PUT',
                body: JSON.stringify({
                    kapasite: Number(document.getElementById('er-kap').value),
                    kat: Number(document.getElementById('er-kat').value),
                    gecelikFiyat: Number(document.getElementById('er-fiyat').value),
                    ozellikler: document.getElementById('er-ozellik').value,
                    resimUrl: document.getElementById('er-resim').value
                })
            });
            kapatModal();
            toast('Oda bilgileri güncellendi.');
            await yuklePersonelOdalar();
        } catch (err) {
            toast(err.message, true);
        }
    });
}

async function yuklePersonelRezervasyonlar() {
    const params = new URLSearchParams();
    const bas = document.getElementById('f-rez-baslangic').value;
    const bit = document.getElementById('f-rez-bitis').value;
    const mus = document.getElementById('f-rez-musteri').value;
    const oda = document.getElementById('f-rez-oda').value;
    const tip = document.getElementById('f-rez-tip').value;
    const dur = document.getElementById('f-rez-durum').value;
    if (bas) params.append('baslangic', bas);
    if (bit) params.append('bitis', bit);
    if (mus) params.append('musteriArama', mus);
    if (oda) params.append('odaNumarasi', oda);
    if (tip) params.append('odaTipi', tip);
    if (dur) params.append('durum', dur);

    const liste = await api(`/api/rezervasyonlar?${params}`);
    state.staffReservationsCache = liste;
    document.getElementById('staff-reservations-list').innerHTML = `<table>
        <thead><tr><th>Kod</th><th>Müşteri</th><th>Oda</th><th>Tarih</th><th>Toplam / Kalan</th><th>Ödeme</th><th>Durum</th><th>İşlemler</th></tr></thead>
        <tbody>
        ${liste.map(r => {
            const yonetim = izinli('ADMIN', 'RESEPSIYONIST');
            const checkInAcik = yonetim && !r.tarihiGecmis && r.durum === 'ONAYLANDI';
            const checkOutAcik = yonetim && r.durum === 'KONAKLAMADA';
            const odemeAlAcik = izinli('ADMIN', 'MUHASEBE') && r.durum !== 'IPTAL_EDILDI' && r.durum !== 'TAMAMLANDI' && r.kalanTutar > 0 && (!r.tarihiGecmis || r.durum === 'KONAKLAMADA');
            const iptalAcik = yonetim && !r.tarihiGecmis && (r.durum === 'BEKLEMEDE' || r.durum === 'ONAYLANDI');
            return `<tr>
            <td><strong>${esc(r.rezervasyonKodu)}</strong></td>
            <td>${esc(r.musteriAdSoyad)}<br><small style="color:var(--muted)">${esc(r.musteriNo)}</small></td>
            <td>#${esc(r.odaNumarasi)} (${esc(r.odaTipi)})</td>
            <td>${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)}${r.tarihiGecmis && (r.durum === 'ONAYLANDI' || r.durum === 'BEKLEMEDE') ? '<br><small style="color:var(--muted)">Tarihi geçmiş</small>' : ''}</td>
            <td>${paraFormat(r.toplamTutar)}<br><small style="color:var(--muted)">Kalan: ${paraFormat(r.kalanTutar)}</small></td>
            <td>${durumBadge(r.genelOdemeDurumu)}</td>
            <td>${durumBadge(r.durum)}</td>
            <td class="action-group">
                <button class="btn btn-outline btn-sm" data-action="rez-detay" data-id="${esc(r.id)}">Detay</button>
                ${checkInAcik ? `<button class="btn btn-success btn-sm" data-action="rez-aksiyon" data-id="${esc(r.id)}" data-aksiyon="check-in">Check-In</button>` : ''}
                ${checkOutAcik ? `<button class="btn btn-gold btn-sm" data-action="rez-aksiyon" data-id="${esc(r.id)}" data-aksiyon="check-out">Check-Out</button>` : ''}
                ${odemeAlAcik ? `<button class="btn btn-outline btn-sm" data-action="odeme-modal" data-id="${esc(r.id)}" data-kod="${esc(r.rezervasyonKodu)}" data-kalan="${esc(r.kalanTutar)}">Ödeme Al</button>` : ''}
                ${iptalAcik ? `<button class="btn btn-danger btn-sm" data-action="rez-iptal" data-id="${esc(r.id)}">İptal</button>` : ''}
            </td>
        </tr>`;
        }).join('')}
        </tbody>
    </table>`;
}

async function rezAksiyon(id, aksiyon) {
    try {
        await api(`/api/rezervasyonlar/${id}/${aksiyon}`, { method: 'POST' });
        toast(`İşlem tamamlandı (${aksiyon}).`);
        await personelVerileriniYenile({ rezervasyonlar: true, odalar: true, musteriler: true, loglar: true });
    } catch (err) {
        toast(err.message, true);
    }
}

async function rezervasyonIptalOnay(id) {
    let r = (state.customerReservationsCache || []).find(x => x.id === id)
        || (state.staffReservationsCache || []).find(x => x.id === id);
    if (!r) {
        try {
            r = await api(`/api/rezervasyonlar/${id}`);
        } catch (err) {
            toast(err.message, true);
            return;
        }
    }
    const iadeBilgi = Number(r.odenenTutar || 0) > 0
        ? `<div><strong>Otomatik İade:</strong> Ödenmiş <strong>${paraFormat(r.odenenTutar)}</strong> tutar iptal işlemiyle birlikte otomatik olarak iade edilecektir.</div>`
        : '';
    acModal('Rezervasyon İptal Onayı', `
        <div class="form-stack">
            <p class="confirm-message">Bu rezervasyonu iptal etmek istediğinize emin misiniz? İptal edilen rezervasyon tekrar aktif hale getirilemez.</p>
            <div class="confirm-detail">
                <div><strong>Rezervasyon Kodu:</strong> ${esc(r.rezervasyonKodu)}</div>
                <div><strong>Oda:</strong> #${esc(r.odaNumarasi)} (${esc(r.odaTipi)})</div>
                <div><strong>Tarihler:</strong> ${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)}</div>
                <div><strong>Toplam Tutar:</strong> ${paraFormat(r.toplamTutar)}</div>
                ${iadeBilgi}
            </div>
            <div class="confirm-actions">
                <button type="button" class="btn btn-outline" id="confirm-cancel-no">Vazgeç</button>
                <button type="button" class="btn btn-danger" id="confirm-cancel-yes">Evet, İptal Et</button>
            </div>
        </div>
    `);
    document.getElementById('confirm-cancel-no').addEventListener('click', kapatModal);
    document.getElementById('confirm-cancel-yes').addEventListener('click', async e => {
        const btn = e.currentTarget;
        btn.disabled = true;
        await rezervasyonIptal(id);
        kapatModal();
    });
}

async function rezervasyonIptal(id) {
    try {
        const guncel = await api(`/api/rezervasyonlar/${id}/iptal`, { method: 'POST' });
        const iadeMesaji = guncel && guncel.genelOdemeDurumu === 'IADE_EDILDI'
            ? 'Rezervasyon iptal edildi ve ödemeniz otomatik olarak iade edildi.'
            : 'Rezervasyon iptal edildi.';
        toast(iadeMesaji);
        if (state.user.rol === 'MUSTERI') {
            await Promise.all([yukleMusteriRezervasyonlari(), custOdaAra(), yukleBildirimler()]);
        } else {
            await personelVerileriniYenile({ rezervasyonlar: true, odalar: true, odemeler: true, loglar: true });
        }
    } catch (err) {
        toast(err.message, true);
    }
}

async function rezervasyonDetayGoster(id) {
    try {
        const [r, odemeler] = await Promise.all([
            api(`/api/rezervasyonlar/${id}`),
            api(`/api/odemeler/rezervasyon/${id}`)
        ]);
        acModal(`Rezervasyon ${r.rezervasyonKodu}`, `
            <div class="form-stack">
                <div class="price-box">
                    <div><strong>Müşteri:</strong> ${esc(r.musteriAdSoyad)} (${esc(r.musteriNo)})</div>
                    <div><strong>Oda:</strong> #${esc(r.odaNumarasi)} (${esc(r.odaTipi)}) • ${esc(r.kisiSayisi)} Kişi</div>
                    <div><strong>Tarihler:</strong> ${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)} (${esc(r.geceSayisi)} Gece)</div>
                    <div><strong>Strateji:</strong> ${esc(r.fiyatStratejisi)} | <strong>Durum:</strong> ${esc(r.durum)}</div>
                    <div><strong>Ek Hizmetler:</strong> ${(r.ekHizmetAdlari || []).length ? esc(r.ekHizmetAdlari.join(', ')) : 'Yok'}</div>
                    <div><strong>Notlar:</strong> ${esc(r.ozelNotlar || '-')}</div>
                    <hr style="margin:8px 0; border:none; border-top:1px solid var(--border);">
                    <div>Temel: ${paraFormat(r.temelTutar)} + Ek Hizmet: ${paraFormat(r.ekHizmetTutari)} = <strong>Toplam: ${paraFormat(r.toplamTutar)}</strong></div>
                    <div>Ödenen: <strong>${paraFormat(r.odenenTutar)}</strong> | Kalan: <strong>${paraFormat(r.kalanTutar)}</strong></div>
                </div>
                <h4>Ödeme Hareketleri</h4>
                ${odemeler.length ? `<table><thead><tr><th>Ref</th><th>Yöntem</th><th>Tutar</th><th>Durum</th>${state.user?.rol !== 'MUSTERI' && ['ADMIN','MUHASEBE'].includes(state.user.rol) ? '<th>İşlem</th>' : ''}</tr></thead><tbody>
                    ${odemeler.map(o => `<tr>
                        <td>${esc(o.referansKodu)}</td>
                        <td>${esc(o.odemeYontemi)}</td>
                        <td>${paraFormat(o.tutar)}</td>
                        <td>${durumBadge(o.odemeDurumu)}</td>
                        ${state.user?.rol !== 'MUSTERI' && ['ADMIN','MUHASEBE'].includes(state.user.rol)
                            ? `<td>${o.iadeEdilebilir
                                ? `<button class="btn btn-danger btn-sm" data-action="odeme-iade" data-id="${esc(o.id)}" data-rez-id="${esc(id)}">İade Et</button>`
                                : `<span class="chip" title="${esc(o.iadeEngelNedeni || '')}">${esc(iadeEngelEtiketi(o))}</span>`}</td>`
                            : ''}
                    </tr>`).join('')}
                </tbody></table>` : '<p style="color:var(--muted)">Henüz ödeme kaydı yok.</p>'}
            </div>
        `);
    } catch (err) {
        toast(err.message, true);
    }
}

function acOdemeModal(rezervasyonId, kod, kalanTutar) {
    acModal(`Ödeme Kaydı (${kod})`, `
        <form id="pay-form" class="form-stack">
            <label>Tutar (₺) <input type="number" id="pay-tutar" step="0.01" min="0.01" max="${esc(kalanTutar)}" value="${esc(kalanTutar)}" required></label>
            <label>Ödeme Yöntemi
                <select id="pay-yontem">
                    <option value="KREDI_KARTI">Kredi Kartı</option>
                    <option value="NAKIT">Nakit</option>
                    <option value="HAVALE_EFT">Havale / EFT</option>
                </select>
            </label>
            <label>Açıklama <input type="text" id="pay-aciklama" value="${state.user?.rol === 'MUHASEBE' ? 'Muhasebe tahsilatı' : 'Resepsiyon tahsilatı'}"></label>
            <button type="submit" class="btn btn-success">Ödemeyi Kaydet</button>
        </form>
    `);
    document.getElementById('pay-form').addEventListener('submit', async e => {
        e.preventDefault();
        try {
            await api('/api/odemeler', {
                method: 'POST',
                body: JSON.stringify({
                    rezervasyonId,
                    tutar: Number(document.getElementById('pay-tutar').value),
                    odemeYontemi: document.getElementById('pay-yontem').value,
                    aciklama: document.getElementById('pay-aciklama').value
                })
            });
            kapatModal();
            toast('Ödeme kaydedildi.');
            await personelVerileriniYenile({ rezervasyonlar: true, odemeler: true, loglar: true });
        } catch (err) {
            toast(err.message, true);
        }
    });
}

function acPersonelRezervasyonModal() {
    const musteriler = state.customersCache || [];
    const uygunOdalar = (state.roomsCache || []).filter(o => o.durum !== 'BAKIMDA');
    if (!musteriler.length) {
        toast('Rezervasyon oluşturmak için önce müşteri kaydı bulunmalıdır.', true);
        return;
    }
    if (!uygunOdalar.length) {
        toast('Rezervasyon oluşturulabilecek uygun oda bulunmamaktadır.', true);
        return;
    }
    const musteriOpsiyonlari = musteriler
        .map(m => `<option value="${esc(m.id)}">${esc(m.musteriNo)} - ${esc(m.ad)} ${esc(m.soyad)}</option>`).join('');
    const odaOpsiyonlari = uygunOdalar
        .map(o => `<option value="${esc(o.id)}">#${esc(o.odaNumarasi)} (${esc(o.odaTipi)}, ${esc(o.kapasite)} Kişi, ${paraFormat(o.gecelikFiyat)})</option>`).join('');

    acModal('Müşteri Adına Rezervasyon Oluştur', `
        <form id="staff-new-rez-form" class="form-stack">
            <label>Müşteri <select id="sr-musteri" required>${musteriOpsiyonlari}</select></label>
            <label>Oda <select id="sr-oda" required>${odaOpsiyonlari}</select></label>
            <div class="grid-2">
                <label>Giriş Tarihi <input type="date" id="sr-giris" value="${bugunTarih(1)}" required></label>
                <label>Çıkış Tarihi <input type="date" id="sr-cikis" value="${bugunTarih(3)}" required></label>
            </div>
            <label>Kişi Sayısı <input type="number" id="sr-kisi" min="1" value="2" required></label>
            ${fiyatBilgiKutusuHtml()}
            <div>
                <strong style="font-size:0.85rem;">Ek Hizmetler (Decorator Deseni)</strong>
                <div style="display:flex; gap:14px; flex-wrap:wrap; margin-top:6px;">
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="srEkHizmet" value="KAHVALTI"> Kahvaltı (+250₺/kişi/gün)</label>
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="srEkHizmet" value="SPA"> SPA & Havuz (+400₺/gün)</label>
                    <label style="flex-direction:row;align-items:center;"><input type="checkbox" name="srEkHizmet" value="GEC_CIKIS"> Geç Check-Out (+500₺)</label>
                </div>
            </div>
            <label>Özel Not <input type="text" id="sr-not" placeholder="Personel kaydı"></label>
            <div id="sr-onizleme" class="price-box">Fiyat hesaplanıyor...</div>
            <button type="submit" class="btn btn-primary">Rezervasyonu Oluştur</button>
        </form>
    `);

    const srFiyatGuncelle = async () => {
        const seciliHizmetler = [...document.querySelectorAll('input[name="srEkHizmet"]:checked')].map(c => c.value);
        try {
            const p = await api('/api/rezervasyonlar/onizleme', {
                method: 'POST',
                body: JSON.stringify({
                    odaId: Number(document.getElementById('sr-oda').value),
                    girisTarihi: document.getElementById('sr-giris').value,
                    cikisTarihi: document.getElementById('sr-cikis').value,
                    kisiSayisi: Number(document.getElementById('sr-kisi').value),
                    ekHizmetler: seciliHizmetler
                })
            });
            document.getElementById('sr-onizleme').innerHTML = onizlemeHtml(p);
        } catch (err) {
            document.getElementById('sr-onizleme').innerHTML = `<span style="color:var(--danger)">${esc(err.message)}</span>`;
        }
    };

    ['sr-oda', 'sr-giris', 'sr-cikis', 'sr-kisi'].forEach(id => {
        document.getElementById(id).addEventListener('change', srFiyatGuncelle);
    });
    document.querySelectorAll('input[name="srEkHizmet"]').forEach(c => c.addEventListener('change', srFiyatGuncelle));
    srFiyatGuncelle();

    document.getElementById('staff-new-rez-form').addEventListener('submit', async e => {
        e.preventDefault();
        const seciliHizmetler = [...document.querySelectorAll('input[name="srEkHizmet"]:checked')].map(c => c.value);
        try {
            const rez = await api('/api/rezervasyonlar/personel', {
                method: 'POST',
                body: JSON.stringify({
                    musteriId: Number(document.getElementById('sr-musteri').value),
                    odaId: Number(document.getElementById('sr-oda').value),
                    girisTarihi: document.getElementById('sr-giris').value,
                    cikisTarihi: document.getElementById('sr-cikis').value,
                    kisiSayisi: Number(document.getElementById('sr-kisi').value),
                    ekHizmetler: seciliHizmetler,
                    ozelNotlar: document.getElementById('sr-not').value
                })
            });
            kapatModal();
            toast(`Rezervasyon oluşturuldu: ${rez.rezervasyonKodu}`);
            await personelVerileriniYenile({ rezervasyonlar: true, odalar: true, loglar: true });
        } catch (err) {
            toast(err.message, true);
        }
    });
}

async function yuklePersonelMusteriler() {
    const q = document.getElementById('f-cust-q').value;
    const params = q ? `?q=${encodeURIComponent(q)}` : '';
    const musteriler = await api(`/api/musteriler${params}`);
    if (!q) state.customersCache = musteriler;

    document.getElementById('staff-customers-list').innerHTML = `<table>
        <thead><tr><th>Müşteri No</th><th>Ad Soyad</th><th>E-posta</th><th>Telefon</th><th>Konaklama Sayısı</th><th>İşlem</th></tr></thead>
        <tbody>
        ${musteriler.map(m => `<tr>
            <td><strong>${esc(m.musteriNo)}</strong></td>
            <td>${esc(m.ad)} ${esc(m.soyad)}</td>
            <td>${esc(m.eposta)}</td>
            <td>${esc(m.telefon)}</td>
            <td>${esc(m.toplamKonaklama)}</td>
            <td><button class="btn btn-outline btn-sm" data-action="musteri-detay" data-id="${esc(m.id)}">Detay & Geçmiş</button></td>
        </tr>`).join('')}
        </tbody>
    </table>`;
}

async function musteriDetayGoster(id) {
    try {
        const d = await api(`/api/musteriler/${id}/detay`);
        acModal(`Müşteri Detayı: ${d.musteri.ad} ${d.musteri.soyad} (${d.musteri.musteriNo})`, `
            <div class="form-stack">
                <div class="price-box">
                    <div><strong>E-posta:</strong> ${esc(d.musteri.eposta)} • <strong>Telefon:</strong> ${esc(d.musteri.telefon)}</div>
                    <div><strong>Adres:</strong> ${esc(d.musteri.adres || '-')} • <strong>Toplam Ödenen:</strong> ${paraFormat(d.toplamOdenen)}</div>
                </div>
                <h4>Rezervasyonlar (${d.rezervasyonlar.length})</h4>
                ${d.rezervasyonlar.length ? `<table><thead><tr><th>Kod</th><th>Oda</th><th>Tarih</th><th>Tutar</th><th>Durum</th></tr></thead><tbody>
                    ${d.rezervasyonlar.map(r => `<tr><td>${esc(r.rezervasyonKodu)}</td><td>#${esc(r.odaNumarasi)}</td><td>${esc(r.girisTarihi)} → ${esc(r.cikisTarihi)}</td><td>${paraFormat(r.toplamTutar)}</td><td>${durumBadge(r.durum)}</td></tr>`).join('')}
                </tbody></table>` : '<p style="color:var(--muted)">Rezervasyon yok.</p>'}
                <h4>Geçmiş Konaklamalar (${d.gecmisKonaklamalar.length})</h4>
                <p style="font-size:0.85rem;color:var(--muted)">${d.gecmisKonaklamalar.length ? d.gecmisKonaklamalar.map(g => `${esc(g.rezervasyonKodu)} (Oda #${esc(g.odaNumarasi)}, ${esc(g.girisTarihi)} → ${esc(g.cikisTarihi)})`).join(' • ') : 'Geçmiş konaklama yok.'}</p>
            </div>
        `);
    } catch (err) {
        toast(err.message, true);
    }
}

function acYeniMusteriModal() {
    acModal('Yeni Müşteri Kaydı Oluştur', `
        <form id="staff-new-cust-form" class="form-stack">
            <div class="grid-2">
                <label>Ad <input type="text" id="sc-ad" required></label>
                <label>Soyad <input type="text" id="sc-soyad" required></label>
            </div>
            <div class="grid-2">
                <label>E-posta <input type="email" id="sc-eposta" required></label>
                <label>Telefon <input type="text" id="sc-tel" required></label>
            </div>
            <div class="grid-2">
                <label>Kullanıcı Adı <input type="text" id="sc-kadi" required></label>
                <label>Geçici Şifre <input type="password" id="sc-sifre" minlength="6" value="123456" required></label>
            </div>
            <label>Adres <input type="text" id="sc-adres"></label>
            <button type="submit" class="btn btn-primary">Müşteriyi Kaydet</button>
        </form>
    `);
    document.getElementById('staff-new-cust-form').addEventListener('submit', async e => {
        e.preventDefault();
        try {
            const m = await api('/api/musteriler', {
                method: 'POST',
                body: JSON.stringify({
                    ad: document.getElementById('sc-ad').value,
                    soyad: document.getElementById('sc-soyad').value,
                    eposta: document.getElementById('sc-eposta').value,
                    telefon: document.getElementById('sc-tel').value,
                    kullaniciAdi: document.getElementById('sc-kadi').value,
                    sifre: document.getElementById('sc-sifre').value,
                    adres: document.getElementById('sc-adres').value
                })
            });
            kapatModal();
            toast(`Müşteri kaydedildi: ${m.musteriNo}`);
            document.getElementById('f-cust-q').value = '';
            await yuklePersonelMusteriler();
        } catch (err) {
            toast(err.message, true);
        }
    });
}

async function odemeIadeOnay(odemeId, modalRezId = null) {
    let o = (state.paymentsCache || []).find(p => p.id === odemeId);
    if (!o && modalRezId) {
        try {
            const list = await api(`/api/odemeler/rezervasyon/${modalRezId}`);
            o = list.find(p => p.id === odemeId);
        } catch (err) {
            toast(err.message, true);
            return;
        }
    }
    if (o && !o.iadeEdilebilir) {
        toast(o.iadeEngelNedeni || 'Bu ödeme iade edilemez.', true);
        return;
    }
    const detayHtml = o
        ? `<div><strong>Referans Kodu:</strong> ${esc(o.referansKodu)}</div>
           <div><strong>Rezervasyon:</strong> ${esc(o.rezervasyonKodu)} (${esc(o.rezervasyonDurumu)})</div>
           <div><strong>İade Tutarı:</strong> ${paraFormat(o.tutar)} (${esc(o.odemeYontemi)})</div>`
        : `<div><strong>Ödeme ID:</strong> #${esc(odemeId)}</div>`;

    acModal('Ödeme İade Onayı', `
        <div class="form-stack">
            <p class="confirm-message">Bu ödemeyi iade etmek istediğinize emin misiniz? İade işlemi geri alınamaz.</p>
            <div class="confirm-detail">${detayHtml}</div>
            <label>İade Açıklaması (Opsiyonel)
                <input type="text" id="refund-note" placeholder="Örn: Müşteri talebi üzerine iade">
            </label>
            <div class="confirm-actions">
                <button type="button" class="btn btn-outline" id="confirm-refund-no">Vazgeç</button>
                <button type="button" class="btn btn-danger" id="confirm-refund-yes">Evet, Ödemeyi İade Et</button>
            </div>
        </div>
    `);

    document.getElementById('confirm-refund-no').addEventListener('click', () => {
        if (modalRezId) {
            rezervasyonDetayGoster(modalRezId);
        } else {
            kapatModal();
        }
    });
    document.getElementById('confirm-refund-yes').addEventListener('click', async e => {
        const btn = e.currentTarget;
        btn.disabled = true;
        const aciklama = document.getElementById('refund-note').value.trim();
        await odemeIadeEt(odemeId, modalRezId, aciklama);
    });
}

async function odemeIadeEt(odemeId, modalRezId = null, aciklama = '') {
    try {
        const qs = aciklama ? `?aciklama=${encodeURIComponent(aciklama)}` : '';
        await api(`/api/odemeler/${odemeId}/iade${qs}`, { method: 'POST' });
        kapatModal();
        toast('Ödeme iade edildi.');
        await personelVerileriniYenile({ rezervasyonlar: true, odemeler: true, loglar: true });
        if (modalRezId) {
            await rezervasyonDetayGoster(modalRezId);
        }
    } catch (err) {
        toast(err.message, true);
        if (modalRezId) {
            await rezervasyonDetayGoster(modalRezId);
        } else {
            kapatModal();
        }
    }
}

async function yuklePersonelOdemeler() {
    const odemeler = await api('/api/odemeler');
    state.paymentsCache = odemeler;
    document.getElementById('staff-payments-list').innerHTML = `<table>
        <thead><tr><th>Referans</th><th>Rezervasyon</th><th>Tutar</th><th>Yöntem</th><th>Durum</th><th>Açıklama</th><th>İşlem</th></tr></thead>
        <tbody>
        ${odemeler.map(o => `<tr>
            <td><strong>${esc(o.referansKodu)}</strong></td>
            <td>${esc(o.rezervasyonKodu)}<br><small style="color:var(--muted)">${esc(o.rezervasyonDurumu || '')}</small></td>
            <td>${paraFormat(o.tutar)}</td>
            <td>${esc(o.odemeYontemi)}</td>
            <td>${durumBadge(o.odemeDurumu)}</td>
            <td>${esc(o.aciklama || '-')}</td>
            <td>${o.iadeEdilebilir
                ? `<button class="btn btn-danger btn-sm" data-action="odeme-iade" data-id="${esc(o.id)}">İade Et</button>`
                : `<span class="chip" title="${esc(o.iadeEngelNedeni || '')}">${esc(iadeEngelEtiketi(o))}</span>`}</td>
        </tr>`).join('')}
        </tbody>
    </table>`;
}

async function yukleIslemLoglari() {
    const loglar = await api('/api/sistem/loglar');
    document.getElementById('staff-logs-list').innerHTML = `<table>
        <thead><tr><th>Olay Tipi</th><th>Rezervasyon Kodu</th><th>Açıklama</th></tr></thead>
        <tbody>
        ${loglar.map(l => `<tr>
            <td>${durumBadge(l.olayTipi)}</td>
            <td><strong>${esc(l.rezervasyonKodu || '-')}</strong></td>
            <td>${esc(l.aciklama)}</td>
        </tr>`).join('')}
        </tbody>
    </table>`;
}

document.getElementById('staff-rez-filter').addEventListener('submit', e => { e.preventDefault(); yuklePersonelRezervasyonlar(); });
document.getElementById('staff-room-filter').addEventListener('submit', e => { e.preventDefault(); yuklePersonelOdalar(); });
document.getElementById('staff-cust-filter').addEventListener('submit', e => { e.preventDefault(); yuklePersonelMusteriler(); });

document.getElementById('pub-search-reset').addEventListener('click', () => {
    document.getElementById('pub-giris').value = bugunTarih(1);
    document.getElementById('pub-cikis').value = bugunTarih(3);
    document.getElementById('pub-kisi').value = '2';
    document.getElementById('pub-tip').value = '';
    publicOdaAra();
});

document.getElementById('cust-search-reset').addEventListener('click', () => {
    document.getElementById('cust-giris').value = bugunTarih(1);
    document.getElementById('cust-cikis').value = bugunTarih(3);
    document.getElementById('cust-kisi').value = '2';
    document.getElementById('cust-tip').value = '';
    custOdaAra();
});

document.getElementById('staff-rez-reset').addEventListener('click', () => {
    document.getElementById('staff-rez-filter').reset();
    yuklePersonelRezervasyonlar();
});

document.getElementById('staff-room-reset').addEventListener('click', () => {
    document.getElementById('staff-room-filter').reset();
    yuklePersonelOdalar();
});

document.getElementById('staff-cust-reset').addEventListener('click', () => {
    document.getElementById('staff-cust-filter').reset();
    yuklePersonelMusteriler();
});

/* --- Olay Yonetimi (inline onclick yerine data-* + olay delegasyonu) ---
   Dinamik HTML'deki degerler data-* oznitelikleriyle tasinir ve dataset uzerinden duz metin olarak okunur;
   boylece kullanici girdisi hicbir zaman JavaScript kodu olarak yorumlanmaz. */
const tiklamaEylemleri = {
    'cikis': () => cikisYap(),
    'rez-modal': el => acRezervasyonModal(Number(el.dataset.odaId), el.dataset.odaNo, el.dataset.odaTip,
        el.dataset.giris, el.dataset.cikis, el.dataset.kisi),
    'rez-detay': el => rezervasyonDetayGoster(Number(el.dataset.id)),
    'kart-modal': el => acKartOdemeModal(Number(el.dataset.id), el.dataset.kod),
    'kart-ode': el => kartlaOde(Number(el.dataset.id)),
    'rez-iptal': el => rezervasyonIptalOnay(Number(el.dataset.id)),
    'rez-aksiyon': el => rezAksiyon(Number(el.dataset.id), el.dataset.aksiyon),
    'bildirim-oku': el => bildirimOku(Number(el.dataset.id)),
    'oda-duzenle': el => acOdaGuncelleModal(Number(el.dataset.id)),
    'oda-sil': el => odaSil(Number(el.dataset.id), el.dataset.odaNo),
    'odeme-modal': el => acOdemeModal(Number(el.dataset.id), el.dataset.kod, Number(el.dataset.kalan)),
    'odeme-iade': el => odemeIadeOnay(Number(el.dataset.id), el.dataset.rezId ? Number(el.dataset.rezId) : null),
    'musteri-detay': el => musteriDetayGoster(Number(el.dataset.id))
};

document.addEventListener('click', e => {
    const el = e.target.closest('[data-action]');
    const eylem = el && tiklamaEylemleri[el.dataset.action];
    if (eylem) eylem(el);
});

document.addEventListener('change', e => {
    const el = e.target.closest('[data-change="oda-durum"]');
    if (el) odaDurumDegistir(Number(el.dataset.id), el.value);
});

/* --- Modal Yardimcilari --- */
function acModal(baslik, html) {
    document.getElementById('modal-title').textContent = baslik;
    document.getElementById('modal-body').innerHTML = html;
    document.getElementById('modal-backdrop').classList.remove('hidden');
}

function kapatModal() {
    document.getElementById('modal-backdrop').classList.add('hidden');
}

/* --- Baslangic --- */
(async function baslat() {
    document.getElementById('pub-giris').value = bugunTarih(1);
    document.getElementById('pub-cikis').value = bugunTarih(3);
    document.getElementById('cust-giris').value = bugunTarih(1);
    document.getElementById('cust-cikis').value = bugunTarih(3);

    try {
        const kurallar = await api('/api/sistem/kurallar');
        state.kurallar = kurallar;
        document.getElementById('hotel-name').textContent = kurallar.otelAdi;
        document.getElementById('hotel-rules-banner').textContent =
            `Check-In: ${kurallar.checkInSaati} • Check-Out: ${kurallar.checkOutSaati} • İptal: Check-In'den en az ${kurallar.iptalSuresiSaat} saat önce • Para Birimi: ${kurallar.paraBirimi}`;
        const cancelBanner = document.getElementById('cust-cancel-rule-banner');
        if (cancelBanner) {
            cancelBanner.innerHTML = `<strong>İptal ve Otomatik İade Kuralı:</strong> Rezervasyonlar, check-in saatinden (${esc(kurallar.checkInSaati)}) en az <strong>${esc(kurallar.iptalSuresiSaat)} saat önce</strong> iptal edilebilir; daha az süre kalmışsa iptal edilemez. Ödemesi yapılmış bir rezervasyon iptal edildiğinde ücret otomatik olarak iade edilir.`;
        }
    } catch (_) { /* sessiz */ }

    await gorunumuGuncelle();
})();
