// Ubicación sugerida: src/main/resources/static/js/calidad-agua.js
// Solo animaciones. Los datos y la lógica vienen del backend (Thymeleaf).

(function () {
    "use strict";

    const reducirMovimiento = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    // Easing suave para el conteo
    function easeOutCubic(t) {
        return 1 - Math.pow(1 - t, 3);
    }

    // Anima un número desde 0 hasta el valor que Thymeleaf dejó en el elemento
    function contarHasta(el, duracion) {
        const texto = el.textContent.trim().replace(",", ".");
        const destino = parseFloat(texto);
        if (isNaN(destino)) return;

        const decimales = (texto.split(".")[1] || "").length;
        const inicio = performance.now();

        function paso(ahora) {
            const progreso = Math.min((ahora - inicio) / duracion, 1);
            const valor = destino * easeOutCubic(progreso);
            el.textContent = valor.toFixed(decimales);
            if (progreso < 1) {
                requestAnimationFrame(paso);
            } else {
                el.textContent = destino.toFixed(decimales);
            }
        }
        requestAnimationFrame(paso);
    }

    // Aparición escalonada de las tarjetas
    function animarEntrada() {
        const tarjetas = document.querySelectorAll(".tarjeta");
        tarjetas.forEach(function (t, i) {
            t.classList.add("anim-oculto");
            setTimeout(function () {
                t.classList.remove("anim-oculto");
                t.classList.add("anim-visible");
            }, 120 * i);
        });
    }

    // Secuencia del semáforo: recorre las luces y se queda en la activa
    function animarSemaforo() {
        const semaforo = document.querySelector(".semaforo");
        if (!semaforo) return;
        semaforo.classList.add("semaforo-arranque");
        setTimeout(function () {
            semaforo.classList.remove("semaforo-arranque");
        }, 1200);
    }

    // Animación del botón al enviar: el icono gira y el texto cambia
    function animarBoton() {
        const btn = document.getElementById("btn-obtener");
        if (!btn) return;
        btn.closest("form").addEventListener("submit", function () {
            btn.classList.add("cargando");
            btn.querySelector("span").textContent = "Obteniendo...";
        });
    }

    // Al cambiar el dispositivo, recargar el dashboard con el elegido
    function activarSelectorDispositivo() {
        const sel = document.getElementById("select-dispositivo");
        const form = document.getElementById("form-selector-dispositivo");
        if (!sel || !form) return;
        sel.addEventListener("change", function () {
            form.submit();
        });
    }

    document.addEventListener("DOMContentLoaded", function () {
        activarSelectorDispositivo();
        animarBoton();
        if (reducirMovimiento) return;

        animarEntrada();
        animarSemaforo();

        document.querySelectorAll("#valor-ph, #valor-turbidez").forEach(function (el) {
            contarHasta(el, 900);
        });
    });
})();
// Mejor lógica: al pulsar "Obtener calidad", realizar petición HTTP para solicitar
// al ESP32 del usuario que envíe las mediciones a la base de datos
(function(){
    "use strict";
    document.addEventListener("DOMContentLoaded", function(){
        var form = document.getElementById("form-obtener-calidad");
        if (!form) return;
        form.addEventListener("submit", function(e){
            var btn = document.getElementById("btn-obtener");
            if (btn) {
                btn.classList.add("cargando");
                var span = btn.querySelector("span");
                if (span) span.textContent = "Solicitando al ESP32...";
            }
            // Intentar enviar petición para activar el envío de datos por parte del ESP32
            try {
                var selector = document.getElementById("select-dispositivo");
                var url = '/api/esp32/obtener-medidas';
                if (selector && selector.value) {
                    url += '?dispositivo=' + encodeURIComponent(selector.value);
                }
                fetch(url, {
                    method: 'POST',
                    headers: { 'X-Requested-With': 'XMLHttpRequest' },
                    credentials: 'same-origin'
                }).catch(function(){});
            } catch(err) {}
        });
    });
})();
