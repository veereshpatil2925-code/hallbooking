/* =========================================================
   SITE PREMIUM MOTION – used by every page except the home page
   ========================================================= */
(function () {
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const fine = matchMedia('(hover: hover) and (pointer: fine)').matches;
    const body = document.body;
    const make = (tag, cls) => { const e = document.createElement(tag); if (cls) e.className = cls; return e; };

    /* ---------- page curtain: lifts when the page opens ---------- */
    const veil = make('div', 'pm-veil');
    veil.setAttribute('aria-hidden', 'true');
    body.prepend(veil);
    if (calm) veil.remove();
    veil.addEventListener('animationend', () => { if (!veil.classList.contains('cover')) veil.style.display = 'none'; });
    addEventListener('pageshow', () => { veil.style.display = ''; });
    // Coming back with the Back button: make sure the curtain is open
    addEventListener('pageshow', e => { if (e.persisted) { veil.classList.remove('cover'); veil.classList.add('down'); } });

    // Curtain comes down before going to another page
    document.addEventListener('click', e => {
        const a = e.target.closest('a');
        if (!a || calm || e.defaultPrevented) return;
        const href = a.getAttribute('href');
        if (!href || href.startsWith('#') || href.startsWith('javascript') || a.target === '_blank' || a.hasAttribute('download')
            || e.ctrlKey || e.metaKey || e.shiftKey || e.button !== 0) return;
        if (a.origin !== location.origin) return;
        if (/\/export|\.csv|\.pdf/i.test(href)) return;   // downloads stay on the page
        e.preventDefault();
        veil.classList.remove('down');
        veil.style.display = '';
        veil.classList.add('cover');
        setTimeout(() => { location.href = a.href; }, 220);
    });

    /* ---------- extras added to every page ---------- */
    const progress = make('div', 'pm-progress');
    const grain = make('div', 'pm-grain');
    grain.setAttribute('aria-hidden', 'true');
    body.append(progress);

    /* ---------- mini marigold garland under the menu ---------- */
    const nav = document.querySelector('.navbar');
    if (nav) {
        const ns = 'http://www.w3.org/2000/svg';
        const el = (t, a) => { const e = document.createElementNS(ns, t); for (const k in a) e.setAttribute(k, a[k]); return e; };
        const svg = el('svg', { class: 'pm-toran', viewBox: '0 0 1200 46', preserveAspectRatio: 'xMidYMin slice', 'aria-hidden': 'true' });
        const bead = (g, x, y, r, i) => {
            g.appendChild(el('circle', { cx: x, cy: y, r: r, fill: i % 2 ? '#F29F05' : '#E06A00' }));
            g.appendChild(el('circle', { cx: x, cy: y, r: r * .38, fill: '#FFD36B' }));
        };
        const gap = 120;
        let n = 0;
        for (let x0 = 0; x0 < 1200; x0 += gap) {
            const sw = el('g', { class: 'sw' });
            sw.style.animationDelay = (n++ * .05) + 's';
            for (let i = 0; i <= 12; i++) { const t = i / 12; bead(sw, x0 + gap * t, 4 + 4 * 16 * t * (1 - t), 4.6, i); }
            svg.appendChild(sw);
        }
        n = 0;
        for (let x = 0; x <= 1200; x += gap) {
            const g = el('g', { class: 'st' });
            g.style.transformOrigin = x + 'px 4px';
            g.style.animationDelay = (n * .05) + 's, ' + (1 + n * .2) + 's';
            n++;
            for (let i = 0; i < 3; i++) bead(g, x, 10 + i * 9, 4, i + 1);
            g.appendChild(el('path', { d: `M${x} 34 q-6 6 0 12 q6 -6 0 -12z`, fill: '#2E7D5B' }));
            svg.appendChild(g);
        }
        nav.after(svg);

        // Mark the menu link for the page you are on
        nav.querySelectorAll('a.btn').forEach(a => {
            const p = new URL(a.href, location.href).pathname;
            if (p !== '/' && location.pathname.startsWith(p)) a.classList.add('pm-here');
        });

        // Menu hides when scrolling down, comes back when scrolling up
        let last = 0;
        addEventListener('scroll', () => {
            const y = scrollY;
            if (y > 300 && y > last + 4) nav.classList.add('pm-hide');
            else if (y < last - 4 || y < 300) nav.classList.remove('pm-hide');
            last = y;
        }, { passive: true });
    }

    /* ---------- smooth gliding scroll (computer only) ---------- */
    let lenis = null;
    if (false) {
        document.querySelectorAll('.table-responsive, .compare-box, [role="dialog"], .modal, .gallery-thumbs, .pano-box, textarea, select')
            .forEach(e => e.setAttribute('data-lenis-prevent', ''));
        lenis = new Lenis({ lerp: .1, smoothWheel: true });
        window.lenis = lenis;
        (function raf(t) { lenis.raf(t); requestAnimationFrame(raf); })(performance.now());
    }

    /* ---------- things appear as you scroll ---------- */
    const io = new IntersectionObserver(entries => entries.forEach(en => {
        if (!en.isIntersecting) return;
        const t = en.target;
        t.classList.add('pm-in');
        io.unobserve(t);
        if (t.dataset.count !== undefined) countUp(t);
        setTimeout(() => { t.style.transitionDelay = ''; }, 1600);
    }), { threshold: .12, rootMargin: '0px 0px -30px 0px' });

    function reveal(list, step) {
        list.forEach((e, i) => {
            if (e.classList.contains('pm-r') || e.closest('.navbar, .pm-toran, .compare-box, .compare-bar, [role="dialog"], .modal')) return;
            if (getComputedStyle(e).position === 'fixed') return;
            e.classList.add('pm-r');
            e.style.transitionDelay = Math.min(i, 8) * step + 'ms';
            io.observe(e);
        });
    }

    // Big headings rise letter by letter
    document.querySelectorAll('.container h1, .container h2, .container > h3, .container .card-body > h3:first-child').forEach(h => {
        if (h.children.length || calm || h.id || h.closest('.navbar, [role="dialog"], .compare-box, .modal')) return;
        const text = h.textContent.trim();
        if (!text || text.length > 60) return;
        let i = 0;
        h.innerHTML = text.split(/\s+/).map(w => '<span class="pm-w">' + [...w].map(c =>
            `<span class="pm-ch" style="transition-delay:${(i++) * 28}ms">${c.replace(/</g, '&lt;')}</span>`).join('') + '</span>').join(' ');
        h.classList.add('pm-split');
        io.observe(h);
    });

    if (!calm) {
        reveal([...document.querySelectorAll('.container > .card, .container > form, .container > .alert, .container > p, .container > .table-responsive, .container > .d-flex, .container > .filter-panel')], 70);
        document.querySelectorAll('.row').forEach(r => reveal([...r.children], 80));
        document.querySelectorAll('table tbody').forEach(tb => reveal([...tb.rows].slice(0, 40), 40));
        reveal([...document.querySelectorAll('.card .card-body > .mb-3, .card form > .mb-3, .card-body > form > *')].filter(e => !e.closest('.row')), 45);
    }

    /* ---------- numbers count up (dashboard figures, prices in big text) ---------- */
    function countUp(el) {
        const raw = el.textContent.trim();
        const m = raw.match(/^([^\d]*)([\d,]+(?:\.\d+)?)(.*)$/);
        if (!m) return;
        const end = parseFloat(m[2].replace(/,/g, ''));
        if (!isFinite(end) || end === 0) return;
        const dec = (m[2].split('.')[1] || '').length, comma = m[2].includes(',');
        const fmt = v => {
            const s = v.toFixed(dec);
            return comma ? Number(s).toLocaleString('en-IN', { minimumFractionDigits: dec, maximumFractionDigits: dec }) : s;
        };
        const t0 = performance.now();
        (function tick(t) {
            const p = Math.min(1, (t - t0) / 1400), e = 1 - Math.pow(1 - p, 3);
            el.textContent = m[1] + fmt(end * e) + m[3];
            if (p < 1) requestAnimationFrame(tick); else el.textContent = raw;
        })(t0);
    }
    if (!calm) {
        document.querySelectorAll('.fs-1, .fs-2, .display-4, .display-5, .display-6, .stat-num, .card h3, .card h2').forEach(el => {
            if (el.children.length || !/^[^\d]{0,3}[\d,]+(\.\d+)?[^\d]{0,6}$/.test(el.textContent.trim())) return;
            el.dataset.count = '';
            io.observe(el);
        });
    }

    /* ---------- one smooth loop: progress line + soft cursor ---------- */
    const dot = make('div', 'pm-cur'), ring = make('div', 'pm-ring');
    if (fine && !calm) body.append(dot, ring);
    let mx = innerWidth / 2, my = innerHeight / 2, rx = mx, ry = my;
    addEventListener('pointermove', e => { mx = e.clientX; my = e.clientY; body.classList.add('pm-moved'); }, { passive: true });
    const setBar = () => { const max = document.documentElement.scrollHeight - innerHeight; progress.style.transform = `scaleX(${max > 0 ? scrollY / max : 0})`; };
    addEventListener('scroll', setBar, { passive: true }); setBar();
    let running = false;
    function loop() {
        rx += (mx - rx) * .25; ry += (my - ry) * .25;
        dot.style.transform = `translate(${mx}px,${my}px)`;
        ring.style.transform = `translate(${rx}px,${ry}px)`;
        if (Math.abs(mx - rx) + Math.abs(my - ry) > .5) requestAnimationFrame(loop); else running = false;
    }
    if (fine && !calm) addEventListener('pointermove', () => { if (!running) { running = true; requestAnimationFrame(loop); } }, { passive: true });
    if (fine && !calm) {
        document.addEventListener('pointerover', e => {
            const t = e.target;
            ring.classList.toggle('big', !!t.closest('a, button, .btn, select, label.btn, .cal-day, tr'));
            ring.classList.toggle('text', !!t.closest('input:not([type=checkbox]):not([type=radio]):not([type=date]), textarea'));
        });
        document.addEventListener('pointerdown', () => ring.animate([{ scale: 1 }, { scale: .7 }, { scale: 1 }], { duration: 400, easing: 'ease-out' }));
    }

    /* ---------- magnetic buttons ---------- */
    if (fine && !calm) {
        document.querySelectorAll('.btn:not(.w-100):not(.btn-link), .navbar-brand').forEach(el => {
            el.classList.add('pm-mag');
            el.addEventListener('pointermove', e => {
                const r = el.getBoundingClientRect();
                el.style.transform = `translate(${(e.clientX - r.left - r.width / 2) * .22}px,${(e.clientY - r.top - r.height / 2) * .3}px)`;
            });
            el.addEventListener('pointerleave', () => { el.style.transform = ''; });
        });
    }

    /* ---------- 3D tilt + light on cards that are just for looking (not forms) ---------- */
    if (fine && !calm) {
        document.querySelectorAll('.hall-card, .card').forEach(card => {
            if (card.querySelector('form, input, select, textarea, table, canvas, iframe, .pano-box, .cal-grid')) return;
            card.classList.add('pm-tilt');
            if (getComputedStyle(card).position === 'static') card.style.position = 'relative';
            const glare = make('span', 'pm-glare');
            card.appendChild(glare);
            card.addEventListener('pointermove', e => {
                const r = card.getBoundingClientRect(), px = (e.clientX - r.left) / r.width, py = (e.clientY - r.top) / r.height;
                card.style.transition = 'transform .15s linear, box-shadow .6s';
                card.style.transform = `perspective(1000px) rotateX(${(.5 - py) * 5}deg) rotateY(${(px - .5) * 6}deg) translateY(-4px)`;
                card.style.setProperty('--gx', px * 100 + '%');
                card.style.setProperty('--gy', py * 100 + '%');
            });
            card.addEventListener('pointerleave', () => { card.style.transition = ''; card.style.transform = ''; });
        });
    }

    /* ---------- click ripple on buttons ---------- */
    document.addEventListener('click', e => {
        const b = e.target.closest('.btn');
        if (!b || calm) return;
        const r = b.getBoundingClientRect(), d = Math.max(r.width, r.height) * 2.2, s = make('span', 'pm-ripple');
        s.style.cssText = `width:${d}px;height:${d}px;left:${e.clientX - r.left - d / 2}px;top:${e.clientY - r.top - d / 2}px`;
        b.appendChild(s);
        setTimeout(() => s.remove(), 700);
    });

    /* ---------- forms: shake when something is missing, dots while sending ---------- */
    document.addEventListener('invalid', e => {
        const f = e.target;
        if (calm || !f.classList) return;
        f.classList.remove('pm-shake'); void f.offsetWidth; f.classList.add('pm-shake');
    }, true);
    document.addEventListener('submit', e => {
        if (e.defaultPrevented) return;
        const form = e.target;
        if ((form.getAttribute('method') || 'get').toLowerCase() !== 'post') return;
        const btn = e.submitter || form.querySelector('button[type=submit], button:not([type])');
        if (btn && btn.classList.contains('btn')) setTimeout(() => btn.classList.add('pm-busy'), 0);
    });
    addEventListener('pageshow', () => document.querySelectorAll('.pm-busy').forEach(b => b.classList.remove('pm-busy')));

    /* ---------- in-page links glide ---------- */
    document.querySelectorAll('a[href^="#"]').forEach(a => {
        const id = a.getAttribute('href');
        if (id.length < 2) return;
        a.addEventListener('click', e => {
            const t = document.querySelector(id);
            if (!t) return;
            e.preventDefault();
            if (lenis) lenis.scrollTo(t, { offset: -100, duration: 1.3 }); else t.scrollIntoView({ behavior: calm ? 'auto' : 'smooth' });
        });
    });
})();


/* =========================================================
   PREMIUM LAYER 3
   ========================================================= */
(function () {
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const fine = matchMedia('(hover: hover) and (pointer: fine)').matches;
    const body = document.body;
    const ns = 'http://www.w3.org/2000/svg';
    const make = (t, c) => { const e = document.createElement(t); if (c) e.className = c; return e; };
    const colours = ['#F29F05', '#E06A00', '#F6B93B', '#C2185B'];

    /* falling petals (a few at a time, only near the top, paused when the tab is hidden) */
    if (!calm) {
        const box = make('div', 'pm-petals');
        box.setAttribute('aria-hidden', 'true');
        body.appendChild(box);
        let live = 0;
        const drop = () => {
            if (document.hidden || live > 9 || scrollY > 600) return;
            const p = make('i', 'pm-petal'), s = .6 + Math.random() * .7, dur = 4 + Math.random() * 2.5;
            live++;
            p.style.cssText = `left:${Math.random() * 100}vw;width:${13 * s}px;height:${9 * s}px;background:${colours[Math.floor(Math.random() * 4)]};animation-duration:${dur}s`;
            p.style.setProperty('--dx', (Math.random() * 160 - 80) + 'px');
            p.style.setProperty('--rot', (Math.random() * 720 - 360) + 'deg');
            box.appendChild(p);
            setTimeout(() => { p.remove(); live--; }, dur * 1000);
        };
        setTimeout(() => { for (let k = 0; k < 4; k++) setTimeout(drop, k * 250); }, 600);
        const pid = setInterval(drop, 1400);
        setTimeout(() => clearInterval(pid), 3500);
    }

    /* mouse glow around card edges */
    if (fine && !calm) {
        document.querySelectorAll('.card').forEach(c => {
            c.classList.add('pm-spot');
            if (getComputedStyle(c).position === 'static') c.style.position = 'relative';
            c.addEventListener('pointermove', e => {
                const r = c.getBoundingClientRect();
                c.style.setProperty('--sx', (e.clientX - r.left) + 'px');
                c.style.setProperty('--sy', (e.clientY - r.top) + 'px');
            });
        });
    }

    /* login / register / forgot password: special box */
    document.querySelectorAll('.container').forEach(c => {
        const mw = parseInt(c.style.maxWidth || '0', 10);
        const card = c.querySelector(':scope > .card');
        if (!mw || mw > 640 || !card || !card.querySelector('form')) return;
        c.classList.add('pm-auth');
        if (calm) return;
        const m = document.createElementNS(ns, 'svg');
        m.setAttribute('class', 'pm-mandala');
        m.setAttribute('viewBox', '-100 -100 200 200');
        m.setAttribute('aria-hidden', 'true');
        const ring = (n, r, len, w, col) => { for (let i = 0; i < n; i++) {
            const g = document.createElementNS(ns, 'g'); g.setAttribute('transform', `rotate(${i * 360 / n})`);
            const p = document.createElementNS(ns, 'path');
            p.setAttribute('d', `M0 ${-r} q${w} ${-len / 2} 0 ${-len} q${-w} ${len / 2} 0 ${len}z`);
            p.setAttribute('fill', 'none'); p.setAttribute('stroke', col); p.setAttribute('stroke-width', '.8');
            g.appendChild(p); m.appendChild(g); } };
        ring(12, 20, 22, 7, '#C2185B'); ring(16, 46, 24, 6, '#E06A00'); ring(24, 72, 20, 4, '#2E7D5B');
        c.prepend(m);
    });

    /* pictures wipe in as they appear */
    if (!calm) {
        // Watch the picture's frame (works even before the picture has loaded)
        const io = new IntersectionObserver(es => es.forEach(e => { if (e.isIntersecting) { e.target._pmImg.classList.add('pm-in'); io.unobserve(e.target); } }), { threshold: .1 });
        document.querySelectorAll('.container img').forEach(img => {
            if (img.closest('.navbar, .compare-box, #qr, .gallery-thumbs')) return;
            const frame = img.parentElement;
            if (!frame) return;
            img.classList.add('pm-img');
            frame._pmImg = img;
            io.observe(frame);
            setTimeout(() => img.classList.add('pm-in'), 4000);   // safety: never stay hidden
        });
    }

    /* "PENDING" status badges breathe softly */
    document.querySelectorAll('.badge, .status-pill, td span').forEach(b => {
        if (/^\s*(PENDING|WAITING)\s*$/i.test(b.textContent)) b.classList.add('pm-pending');
    });

    /* back to top button with progress ring */
    const top = make('button', 'pm-top');
    top.type = 'button';
    top.setAttribute('aria-label', 'Back to top');
    top.innerHTML = '<svg viewBox="0 0 54 54"><defs><linearGradient id="pmRing"><stop offset="0" stop-color="#F29F05"/><stop offset="1" stop-color="#C2185B"/></linearGradient></defs>'
        + '<circle class="bg" cx="27" cy="27" r="24"/><circle class="fg" cx="27" cy="27" r="24"/></svg><span aria-hidden="true">&#8593;</span>';
    body.appendChild(top);
    const fg = top.querySelector('.fg');
    addEventListener('scroll', () => {
        const max = document.documentElement.scrollHeight - innerHeight, p = max > 0 ? scrollY / max : 0;
        top.classList.toggle('on', scrollY > 500);
        fg.style.strokeDashoffset = 151 - 151 * p;
    }, { passive: true });
    top.addEventListener('click', () => {
        if (window.lenis && !calm) window.lenis.scrollTo(0, { duration: 1.4 }); else scrollTo({ top: 0, behavior: calm ? 'auto' : 'smooth' });
    });

    /* petal burst when a success message appears (booking sent, saved, approved...) */
    const ok = document.querySelector('.alert-success');
    if (ok && !calm) {
        setTimeout(() => {
            const r = ok.getBoundingClientRect(), cx = r.left + r.width / 2, cy = r.top + r.height / 2;
            for (let i = 0; i < 36; i++) {
                const p = make('i', 'pm-burst'), a = Math.random() * Math.PI * 2, d = 90 + Math.random() * 220;
                p.style.cssText = `left:${cx}px;top:${cy}px;background:${colours[i % 4]}`;
                p.style.setProperty('--bx', Math.cos(a) * d + 'px');
                p.style.setProperty('--by', Math.sin(a) * d + 120 + 'px');
                p.style.setProperty('--br', (Math.random() * 720 - 360) + 'deg');
                body.appendChild(p);
                setTimeout(() => p.remove(), 1700);
            }
        }, 900);
    }
})();


/* lighter mode for laptops/phones with few processor cores or little memory */
window.pmLite = (navigator.hardwareConcurrency || 8) <= 4 || (navigator.deviceMemory || 8) <= 4;
if (window.pmLite) document.documentElement.classList.add('pm-lite');

/* =========================================================
   PREMIUM LAYER 4 – motion you see without touching anything
   ========================================================= */
(function () {
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const ns = 'http://www.w3.org/2000/svg';
    const el = (t, a) => { const e = document.createElementNS(ns, t); for (const k in a) e.setAttribute(k, a[k]); return e; };
    const body = document.body;

    /* living colour background that drifts slowly */
    if (!calm) {
        const t0 = performance.now();
        if (false) (function drift(t) {
            const s = (t - t0) / 1000, r = document.documentElement.style;
            r.setProperty('--m1x', 10 + Math.sin(s / 9) * 14 + '%'); r.setProperty('--m1y', 10 + Math.cos(s / 11) * 12 + '%');
            r.setProperty('--m2x', 90 + Math.sin(s / 13) * 12 + '%'); r.setProperty('--m2y', 30 + Math.cos(s / 10) * 16 + '%');
            r.setProperty('--m3x', 50 + Math.sin(s / 12) * 25 + '%'); r.setProperty('--m3y', 95 + Math.cos(s / 14) * 8 + '%');
            setTimeout(() => requestAnimationFrame(drift), 60);
        })(t0);
    }

    /* fairy lights across the top */
    if (!calm) {
        const box = document.createElement('div');
        box.className = 'pm-lights';
        box.setAttribute('aria-hidden', 'true');
        const svg = el('svg', { viewBox: '0 0 1200 70', preserveAspectRatio: 'none' });
        const defs = el('defs', {});
        const g = el('radialGradient', { id: 'pmBulbGlow' });
        g.appendChild(el('stop', { offset: '0', 'stop-color': '#FFE6A3', 'stop-opacity': '.95' }));
        g.appendChild(el('stop', { offset: '1', 'stop-color': '#FFB020', 'stop-opacity': '0' }));
        defs.appendChild(g); svg.appendChild(defs);
        const strands = [{ y0: 4, sag: 34 }];
        const cols = ['#FFE08A', '#FFC36B', '#FFD8E4', '#FFF3C4'];
        strands.forEach((st, si) => {
            const span = si ? 400 : 300;
            for (let x0 = si ? -200 : 0; x0 < 1200; x0 += span) {
                const pts = [];
                for (let i = 0; i <= 20; i++) { const t = i / 20; pts.push([x0 + span * t, st.y0 + 4 * st.sag * t * (1 - t)]); }
                svg.appendChild(el('path', { d: 'M' + pts.map(p => p.join(' ')).join(' L'), fill: 'none', stroke: '#5A4A3A', 'stroke-width': .8, opacity: .45 }));
                pts.forEach((p, i) => {
                    if (i % 2) return;
                    const d = ((p[0] + si * 37) % 240) / 100 + 's';
                    const glow = el('circle', { class: 'pm-bulb-glow', cx: p[0], cy: p[1] + 4, r: 9, fill: 'url(#pmBulbGlow)' });
                    const b = el('circle', { class: 'pm-bulb', cx: p[0], cy: p[1] + 4, r: 2.6, fill: cols[(i / 2 + si) % 4] });
                    glow.style.animationDelay = d; b.style.animationDelay = d;
                    svg.appendChild(b);
                });
            }
        });
        box.appendChild(svg);
        body.appendChild(box);
    }

    /* big mandalas turning behind the page */
    const mandala = (cls) => {
        const m = el('svg', { class: 'pm-bg-mandala ' + cls, viewBox: '-100 -100 200 200', 'aria-hidden': 'true' });
        const ring = (n, r, len, w, col) => { for (let i = 0; i < n; i++) {
            const gg = el('g', { transform: `rotate(${i * 360 / n})` });
            gg.appendChild(el('path', { d: `M0 ${-r} q${w} ${-len / 2} 0 ${-len} q${-w} ${len / 2} 0 ${len}z`, fill: 'none', stroke: col, 'stroke-width': .6 }));
            m.appendChild(gg); } };
        ring(8, 8, 14, 6, '#C2185B'); ring(16, 24, 18, 5, '#E06A00'); ring(24, 44, 20, 4, '#2E7D5B'); ring(32, 66, 18, 3, '#C2185B'); ring(48, 86, 10, 2, '#E06A00');
        [22, 42, 64, 84, 97].forEach((r, i) => m.appendChild(el('circle', { r, fill: 'none', stroke: ['#C2185B', '#E06A00', '#2E7D5B', '#C2185B', '#E06A00'][i], 'stroke-width': .4, 'stroke-dasharray': i % 2 ? '1.5 2.5' : 'none' })));
        body.appendChild(m);
    };
    mandala('');

    /* golden sparkles drifting up */
    if (!calm) {
        for (let i = 0; i < 6; i++) {
            const s = document.createElement('i');
            s.className = 'pm-sparkle';
            const side = i % 2 ? Math.random() * 14 : 86 + Math.random() * 14;
            s.style.left = side + 'vw';
            s.style.setProperty('--sx', (Math.random() * 80 - 40) + 'px');
            s.style.animationDuration = (9 + Math.random() * 9) + 's';
            s.style.animationDelay = (-Math.random() * 18) + 's';
            s.style.scale = .5 + Math.random() * .9;
            body.appendChild(s);
        }
    }
})();


/* =========================================================
   PREMIUM LAYER 5 – every touch and click answers back
   ========================================================= */
(function () {
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const fine = matchMedia('(hover: hover) and (pointer: fine)').matches;
    if (calm) return;
    const colours = ['#F29F05', '#E06A00', '#C2185B', '#F6B93B', '#2E7D5B'];

    /* sparkle burst where you tap or click */
    document.addEventListener('pointerdown', e => {
        if (e.button !== 0 && e.pointerType === 'mouse') return;
        const t = document.createElement('div');
        t.className = 'pm-tap';
        t.style.left = e.clientX + 'px';
        t.style.top = e.clientY + 'px';
        t.innerHTML = '<b></b>';
        for (let i = 0; i < 5; i++) {
            const p = document.createElement('i'), a = (i / 5) * Math.PI * 2 + Math.random() * .4, d = 22 + Math.random() * 18;
            p.style.background = colours[i % colours.length];
            p.style.setProperty('--tx', Math.cos(a) * d + 'px');
            p.style.setProperty('--ty', Math.sin(a) * d + 'px');
            t.appendChild(p);
        }
        document.body.appendChild(t);
        setTimeout(() => t.remove(), 750);
    }, { passive: true });

    /* press feedback + a tiny buzz on phones that support it */
    document.addEventListener('pointerdown', e => {
        const target = e.target.closest('.btn, .card, a, .cal-day, .heart-btn');
        if (!target) return;
        target.classList.add('pm-press');
        if (e.pointerType === 'touch' && navigator.vibrate && target.matches('.btn, .cal-day, .heart-btn')) { try { navigator.vibrate(8); } catch (x) {} }
        const up = () => { target.classList.remove('pm-press'); removeEventListener('pointerup', up); removeEventListener('pointercancel', up); };
        addEventListener('pointerup', up); addEventListener('pointercancel', up);
        setTimeout(up, 600);
    }, { passive: true });

    /* menu: gliding pill under the mouse */
    const group = document.querySelector('.navbar .d-flex');
    if (group && fine) {
        const pill = document.createElement('span');
        pill.className = 'pm-pill';
        group.prepend(pill);
        group.querySelectorAll('a.btn, button.btn').forEach(a => a.addEventListener('pointerenter', () => {
            const g = group.getBoundingClientRect(), r = a.getBoundingClientRect();
            pill.style.width = r.width + 'px';
            pill.style.top = (r.top - g.top + (r.height - 38) / 2) + 'px';
            pill.style.transform = `translateX(${r.left - g.left}px)`;
            pill.style.opacity = 1;
        }));
        group.addEventListener('pointerleave', () => { pill.style.opacity = 0; });
    }

    /* typing: light line under the box */
    document.querySelectorAll('.form-control').forEach(input => {
        const holder = input.parentElement;
        if (!holder || input.type === 'hidden') return;
        if (getComputedStyle(holder).position === 'static') holder.style.position = 'relative';
        const line = document.createElement('span');
        line.className = 'pm-line';
        holder.appendChild(line);
        const place = () => { line.style.top = (input.offsetTop + input.offsetHeight - 2) + 'px'; };
        input.addEventListener('focus', () => { place(); line.classList.add('on'); });
        input.addEventListener('blur', () => line.classList.remove('on'));
    });

    /* selects and dates bounce when changed */
    document.addEventListener('change', e => {
        const f = e.target;
        if (!f.matches || !f.matches('.form-select, input[type=date], input[type=number]')) return;
        f.classList.remove('pm-changed'); void f.offsetWidth; f.classList.add('pm-changed');
    });

    /* pictures drift inside their frame with the mouse */
    if (fine) {
        document.querySelectorAll('.hall-media, .photo-tile').forEach(frame => {
            const img = frame.querySelector('img');
            if (!img) return;
            frame.addEventListener('pointermove', e => {
                const r = frame.getBoundingClientRect(), x = (e.clientX - r.left) / r.width - .5, y = (e.clientY - r.top) / r.height - .5;
                img.style.transition = 'transform .4s ease-out';
                img.style.transform = `scale(1.12) translate(${x * -14}px, ${y * -14}px)`;
            });
            frame.addEventListener('pointerleave', () => { img.style.transition = 'transform 1s cubic-bezier(.16,1,.3,1)'; img.style.transform = ''; });
        });
    }

    /* little labels for icon-only buttons (bell, heart) */
    document.querySelectorAll('.heart-btn[aria-label]').forEach(b => b.setAttribute('data-pm-tip', b.getAttribute('aria-label')));
})();


/* =========================================================
   LAYER 6 – ORNAMENTS: rich details that sit still (fast)
   ========================================================= */
(function () {
    const ns = 'http://www.w3.org/2000/svg';
    const make = (html) => { const t = document.createElement('template'); t.innerHTML = html.trim(); return t.content.firstChild; };
    const T = (k, en) => (window.PM_T && window.PM_T[k]) || en;
    // Turns < > & " into plain text, so a name like <img ...> is shown as words and never runs as code
    const safe = (s) => String(s || '').replace(/[&<>"']/g, c => '&#' + c.charCodeAt(0) + ';');

    /* marigold flower drawn with petals */
    const flower = () => {
        let s = '<svg class="pm-orn-top" viewBox="-50 -50 100 100" aria-hidden="true">';
        for (let r = 0; r < 2; r++) for (let i = 0; i < 12; i++)
            s += `<g transform="rotate(${i * 30 + r * 15})"><ellipse class="pt" style="transition-delay:${(r * 12 + i) * 25}ms" cx="0" cy="${-(16 + r * 12)}" rx="${6 - r}" ry="${11 - r * 2}" fill="${r ? '#F6B93B' : '#E06A00'}"/></g>`;
        return make(s + '<circle class="pt" r="9" fill="#C2185B"/></svg>');
    };
    const line = () => make(`<svg class="pm-orn-line" viewBox="0 0 220 18" aria-hidden="true">
        <path d="M2 9 H80" stroke="#F29F05"/><path d="M140 9 H218" stroke="#F29F05"/>
        <path d="M84 9 Q97 -2 110 9 Q123 20 136 9" stroke="#C2185B"/><path d="M84 9 Q97 20 110 9 Q123 -2 136 9" stroke="#C2185B"/>
        <circle class="dot" cx="110" cy="9" r="3.5"/><circle class="dot" cx="80" cy="9" r="2.2"/><circle class="dot" cx="140" cy="9" r="2.2"/></svg>`);

    /* page title: flower above, rangoli line below (first big heading only) */
    const h = document.querySelector('.container h1, .container > h2, .container > h3, .hall-banner h1, .rec-head h1');
    if (h && !h.closest('.card .card-body form')) {
        const centred = getComputedStyle(h).textAlign === 'center' || h.closest('.text-center, .hall-banner, .rec-head');
        const wrap = document.createElement('div');
        if (centred) wrap.className = 'pm-center';
        h.before(wrap);
        const f = flower(), l = line();
        wrap.append(f, h, l);
        h.classList.add('pm-orned');
        requestAnimationFrame(() => setTimeout(() => { f.classList.add('go'); l.classList.add('go'); }, 350));
    }

    /* cards: colour edge + corner ornament */
    const corner = '<svg class="pm-corner" viewBox="-50 -50 100 100" aria-hidden="true"><g fill="none" stroke-width="1.2">'
        + Array.from({ length: 8 }, (_, i) => `<path transform="rotate(${i * 45})" d="M0 -10 Q10 -26 0 -44 Q-10 -26 0 -10z" stroke="${i % 2 ? '#F29F05' : '#C2185B'}"/>`).join('')
        + '<circle r="6" stroke="#2E7D5B"/></g></svg>';
    document.querySelectorAll('.card').forEach(c => {
        if (c.closest('.compare-box, [role="dialog"]')) return;
        if (getComputedStyle(c).position === 'static') c.style.position = 'relative';
        c.prepend(make('<span class="pm-edge"></span>'));
        if (!c.classList.contains('hall-card')) c.prepend(make(corner));
        if (!c.classList.contains('pm-r')) c.classList.add('pm-edge-on');
    });

    /* rich footer on every page */
    if (!document.querySelector('footer, .pm-foot')) {
        const lang = document.documentElement.lang || 'en';
        const brand = (document.querySelector('.navbar-brand') || {}).textContent || 'Function Hall Booking';
        const links = [...document.querySelectorAll('.navbar a.btn')].filter(a => !a.getAttribute('aria-label'))
            .map(a => `<a href="${safe(a.getAttribute('href'))}">${safe(a.textContent.trim())}</a>`).join('');
        let toran = '<svg class="pm-foot-toran" viewBox="0 0 1200 34" preserveAspectRatio="none" aria-hidden="true">';
        for (let x0 = 0; x0 < 1200; x0 += 100) for (let i = 0; i <= 10; i++) {
            const t = i / 10;
            toran += `<circle cx="${x0 + 100 * t}" cy="${4 + 4 * 18 * t * (1 - t)}" r="4" fill="${i % 2 ? '#F29F05' : '#E06A00'}"/>`;
        }
        toran += '</svg>';
        let mand = '<svg class="pm-foot-mandala" viewBox="-100 -100 200 200" aria-hidden="true"><g fill="none" stroke="#F6B93B" stroke-width=".7">';
        for (let r = 0; r < 3; r++) for (let i = 0; i < 12 + r * 8; i++) mand += `<path transform="rotate(${i * 360 / (12 + r * 8)})" d="M0 ${-(18 + r * 26)} q6 -10 0 -22 q-6 10 0 22z"/>`;
        mand += '<circle r="16"/><circle r="94"/></g></svg>';
        document.body.appendChild(make(`<footer class="pm-foot">${toran}${mand}
            <div class="pm-foot-in">
              <div><h4>${safe(brand.trim())}</h4><p>${T('foot.about', 'Halls for weddings, receptions, engagements and every celebration. Check a date, send a request, get your QR entry pass.')}</p></div>
              <div><h5>${T('foot.explore', 'Explore')}</h5>${links}<a href="/recommend">${T('foot.choose', 'Help me choose')}</a></div>
              <div><h5>${T('foot.lang', 'Language')}</h5><a href="?lang=en" onclick="switchLang('en');return false">English</a><a href="?lang=kn" onclick="switchLang('kn');return false">ಕನ್ನಡ</a><a href="?lang=hi" onclick="switchLang('hi');return false">हिन्दी</a></div>
            </div>
            <div class="pm-foot-base">© ${new Date().getFullYear()} ${safe(brand.trim())}</div></footer>`));
    }
})();

/* PHONE FIT: give every table cell its column name, so phones can show rows as cards */
(function () {
    function label() {
        document.querySelectorAll('table.table').forEach(function (t) {
            var heads = Array.prototype.map.call(t.querySelectorAll('thead th'), function (th) { return th.textContent.trim(); });
            if (!heads.length) {
                var first = t.querySelector('tr');
                if (first && first.querySelector('th')) heads = Array.prototype.map.call(first.children, function (c) { return c.textContent.trim(); });
            }
            t.querySelectorAll('tbody tr').forEach(function (tr) {
                Array.prototype.forEach.call(tr.children, function (td, i) {
                    var h = heads[i] || '';
                    if (h) td.setAttribute('data-label', h); else td.classList.add('pm-nolabel');
                });
            });
        });
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', label); else label();
})();

/* PHONE SPEED: on touch phones, stop decorations that loop forever once the page has settled */
(function () {
    if (!matchMedia('(max-width: 760px), (pointer: coarse)').matches) return;
    const still = () => document.getAnimations().forEach(a => {
        try { if (a.effect && a.effect.getTiming().iterations === Infinity) a.pause(); } catch (e) {}
    });
    setTimeout(still, 2500); setTimeout(still, 7000);
})();
