// 3D effects: card tilt, scroll reveal and video depth.
// Turned off for people who prefer less motion, and tilt is off on touch screens.
document.addEventListener('DOMContentLoaded', () => {
    const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const fineMouse = window.matchMedia('(hover: hover) and (pointer: fine)').matches;
    if (reduceMotion) return;

    /* ---------- Cards tilt toward the mouse ---------- */
    if (fineMouse) {
        document.querySelectorAll('.card').forEach(card => {
            // Skip forms and tables so typing and reading stay steady
            if (card.querySelector('input, select, textarea, table, canvas')) return;
            if (getComputedStyle(card).position === 'static') card.style.position = 'relative';

            card.addEventListener('pointermove', e => {
                const box = card.getBoundingClientRect();
                const x = (e.clientX - box.left) / box.width - 0.5;
                const y = (e.clientY - box.top) / box.height - 0.5;
                card.style.transform =
                    'perspective(900px) rotateX(' + (-y * 9).toFixed(2) + 'deg) rotateY(' + (x * 11).toFixed(2) + 'deg) translateY(-4px)';
                card.style.setProperty('--gx', ((x + 0.5) * 100).toFixed(1) + '%');
                card.style.setProperty('--gy', ((y + 0.5) * 100).toFixed(1) + '%');
                card.classList.add('tilt-on');
            });
            card.addEventListener('pointerleave', () => {
                card.style.transform = '';
                card.classList.remove('tilt-on');
            });
        });
    }

    /* ---------- Sections swing up as you scroll ---------- */
    if ('IntersectionObserver' in window) {
        const parts = document.querySelectorAll(
            '.row > [class*="col"]:has(> .card), .filter-panel, .hall-banner, .receipt .card');
        const watcher = new IntersectionObserver(entries => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('in');
                    watcher.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12 });
        parts.forEach((part, i) => {
            part.classList.add('reveal3d');
            part.style.transitionDelay = Math.min(i % 4, 3) * 0.08 + 's';
            watcher.observe(part);
        });
    }

    /* ---------- Background video moves a little with the mouse ---------- */
    if (fineMouse) {
        let frame = 0;
        document.addEventListener('pointermove', e => {
            if (frame) return;
            frame = requestAnimationFrame(() => {
                frame = 0;
                const video = document.querySelector('.page-video, .mega-video');
                if (!video) return;
                const x = e.clientX / window.innerWidth - 0.5;
                const y = e.clientY / window.innerHeight - 0.5;
                video.style.transform =
                    'scale(1.08) translate(' + (-x * 18).toFixed(1) + 'px, ' + (-y * 12).toFixed(1) + 'px)';
                const hero = document.querySelector('.mega-content');
                if (hero) {
                    hero.style.transform = 'translate(' + (x * 10).toFixed(1) + 'px, ' + (y * 6).toFixed(1) + 'px)';
                }
            });
        });
    }
});
