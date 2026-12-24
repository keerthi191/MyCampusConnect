/* ==========================================================
   CampusConnect — app.js
   Mobile menu + scroll reveal animations
   ========================================================== */

document.addEventListener('DOMContentLoaded', () => {

    /* ---------- Mobile menu ---------- */

    const menuBtn = document.getElementById('mobileMenuBtn');
    const mobileMenu = document.getElementById('mobileMenu');

    if (menuBtn && mobileMenu) {
        menuBtn.addEventListener('click', () => {
            const isOpen = mobileMenu.classList.toggle('open');
            menuBtn.textContent = isOpen ? '✕' : '☰';
            menuBtn.setAttribute('aria-expanded', isOpen);
        });

        // Close the menu when a link inside it is tapped
        mobileMenu.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => {
                mobileMenu.classList.remove('open');
                menuBtn.textContent = '☰';
                menuBtn.setAttribute('aria-expanded', 'false');
            });
        });
    }

    /* ---------- Scroll reveal ---------- */

    const revealEls = document.querySelectorAll('.reveal');

    if ('IntersectionObserver' in window && revealEls.length) {
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('visible');
                    observer.unobserve(entry.target);
                }
            });
        }, {
            threshold: 0.15,
            rootMargin: '0px 0px -60px 0px'
        });

        revealEls.forEach(el => observer.observe(el));
    } else {
        // Fallback: just show everything
        revealEls.forEach(el => el.classList.add('visible'));
    }

    /* ---------- Navbar shadow on scroll ---------- */

    const navbar = document.querySelector('.navbar');

    if (navbar) {
        const onScroll = () => {
            if (window.scrollY > 8) {
                navbar.style.boxShadow = '0 8px 24px rgba(0,0,0,0.25)';
            } else {
                navbar.style.boxShadow = 'none';
            }
        };
        window.addEventListener('scroll', onScroll, { passive: true });
        onScroll();
    }

});
