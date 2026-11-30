/* Panel de usuario — interacciones:
   1. Formateo automático y validación del campo MAC
   2. Auto-envío del selector de rol (sección admin)
   3. Modal de confirmación para acciones destructivas (js-confirm)
*/

(function () {
    'use strict';

    /* ── 1. Campo MAC ── */
    var macInput = document.getElementById('mac-input');
    var macHint = document.getElementById('mac-hint');
    var btnRegistrar = document.getElementById('btn-registrar');

    var MAC_RE = /^([0-9A-F]{2}:){5}[0-9A-F]{2}$/;

    function formatearMac(raw) {
        // Solo caracteres hex, en mayúsculas
        var hex = raw.toUpperCase().replace(/[^0-9A-F]/g, '');
        // Agrupar de a 2 con ':'
        return hex.replace(/(.{2})(?=.)/g, '$1:').slice(0, 17);
    }

    if (macInput) {
        macInput.addEventListener('input', function () {
            macInput.value = formatearMac(macInput.value);
            actualizarEstadoMac();
        });
    }

    function actualizarEstadoMac() {
        if (!macInput || !macHint) return;
        var valor = macInput.value.trim();
        if (valor === '') {
            macInput.classList.remove('invalid');
            macHint.classList.remove('err');
            macHint.textContent = 'Se formatea automáticamente al escribir.';
            return;
        }
        if (!MAC_RE.test(valor)) {
            macInput.classList.add('invalid');
            macHint.classList.add('err');
            macHint.textContent = 'Formato inválido. Ejemplo: AA:BB:CC:DD:EE:FF';
        } else {
            macInput.classList.remove('invalid');
            macHint.classList.remove('err');
            macHint.textContent = '✓ Formato válido.';
        }
    }

    if (macInput && macInput.form) {
        macInput.form.addEventListener('submit', function (e) {
            if (!MAC_RE.test(macInput.value.trim())) {
                e.preventDefault();
                actualizarEstadoMac();
                macInput.focus();
            }
        });
    }

    /* ── 2. Auto-envío del selector de rol ── */
    var selectoresRol = document.querySelectorAll('.js-role-select');
    selectoresRol.forEach(function (select) {
        select.addEventListener('change', function () {
            select.form.submit();
        });
    });

    /* ── 2b. Cambio de contraseña: validación de coincidencia ── */
    var passNueva = document.getElementById('pass-nueva');
    var passConfirmar = document.getElementById('pass-confirmar');
    var passHint = document.getElementById('pass-hint');

    function validarPassword() {
        if (!passNueva || !passConfirmar) return;
        var valida =
            passNueva.value.length >= 8 &&
            passNueva.value === passConfirmar.value;
        passConfirmar.classList.toggle('invalid', !valida);
        if (passHint) {
            passHint.classList.toggle('err', !valida && passConfirmar.value.length > 0);
            if (!valida && passConfirmar.value.length > 0) {
                passHint.textContent = 'Las contraseñas no coinciden o faltan caracteres (mín. 8).';
            } else {
                passHint.textContent = '';
            }
        }
        return valida;
    }

    if (passNueva && passConfirmar) {
        passNueva.addEventListener('input', validarPassword);
        passConfirmar.addEventListener('input', validarPassword);
        if (passConfirmar.form) {
            passConfirmar.form.addEventListener('submit', function (e) {
                if (!validarPassword()) {
                    e.preventDefault();
                    if (passNueva) passNueva.focus();
                }
            });
        }
    }

    /* ── 3. Modal de confirmación ── */
    var modal = document.getElementById('confirm-modal');
    var modalText = document.getElementById('confirm-text');
    var modalOk = document.getElementById('modal-ok');
    var modalCancel = document.getElementById('modal-cancel');
    var modalBackdrop = document.getElementById('modal-backdrop');

    var formularioPendiente = null;

    function abrirModal(mensaje) {
        if (!modal) return;
        modalText.textContent = mensaje;
        modal.classList.remove('modal-hidden');
    }

    function cerrarModal() {
        if (!modal) return;
        modal.classList.add('modal-hidden');
        formularioPendiente = null;
    }

    document.querySelectorAll('form.js-confirm').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            var mensaje = form.getAttribute('data-message') ||
                '¿Confirmas esta acción? Esta acción no se puede deshacer.';
            e.preventDefault();
            formularioPendiente = form;
            abrirModal(mensaje);
        });
    });

    if (modalOk) {
        modalOk.addEventListener('click', function () {
            if (formularioPendiente) {
                // Evita que el listener vuelva a interceptar el submit
                formularioPendiente.classList.remove('js-confirm');
                formularioPendiente.submit();
            }
            cerrarModal();
        });
    }
    if (modalCancel) modalCancel.addEventListener('click', cerrarModal);
    if (modalBackdrop) modalBackdrop.addEventListener('click', cerrarModal);

    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') cerrarModal();
    });
})();