/* Navegación responsive — menú hamburguesa para móvil/tableta:
   1. Alterna la visibilidad del menú desplegable
   2. Cierra al hacer clic fuera, al pulsar Escape o al navegar
   3. Se cierra solo al volver a un ancho de escritorio
*/

(function () {
    'use strict';

    var header = document.querySelector('header');
    var toggle = document.querySelector('.nav-toggle');
    var nav = document.getElementById('main-nav');

    if (!header || !toggle || !nav) return;

    var MOBILE_QUERY = '(max-width: 1100px)';

    function estaAbierto() {
        return header.classList.contains('nav-open');
    }

    function setAbierto(abierto) {
        header.classList.toggle('nav-open', abierto);
        toggle.setAttribute('aria-expanded', abierto ? 'true' : 'false');
    }

    /* ── 1. Alternar el menú ── */
    toggle.addEventListener('click', function () {
        setAbierto(!estaAbierto());
    });

    /* ── 2a. Cerrar al hacer clic fuera del header ── */
    document.addEventListener('click', function (e) {
        if (!estaAbierto()) return;
        if (header.contains(e.target)) return;
        setAbierto(false);
    });

    /* ── 2b. Cerrar con la tecla Escape ── */
    document.addEventListener('keydown', function (e) {
        if (e.key !== 'Escape' || !estaAbierto()) return;
        setAbierto(false);
        toggle.focus();
    });

    /* ── 2c. Cerrar al pulsar un enlace del menú ── */
    nav.addEventListener('click', function (e) {
        var enlace = e.target.closest ? e.target.closest('.nav-btn') : null;
        if (enlace && estaAbierto()) setAbierto(false);
    });

    /* ── 3. Volver a escritorio: cerrar el menú ── */
    var mq = window.matchMedia(MOBILE_QUERY);
    var alCambiar = function () {
        if (!mq.matches) setAbierto(false);
    };
    if (mq.addEventListener) {
        mq.addEventListener('change', alCambiar);
    } else if (mq.addListener) {
        mq.addListener(alCambiar);
    }
})();
