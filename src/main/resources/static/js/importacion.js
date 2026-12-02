/* Importación masiva — interacciones de la pantalla:
   1. Selección o arrastre del archivo, con nombre y tamaño visibles
   2. Validación en el navegador (extensión, tamaño, dispositivo) antes de enviar
   3. Indicadores de procesamiento al enviar (botón, barra y mensaje para lectores de pantalla)
   La validación real se repite siempre en el servidor. */

(function () {
    'use strict';

    var form = document.getElementById('form-importacion');
    var resumen = document.getElementById('resumen');

    // Al volver con un resumen, llevar la vista y el foco hasta él
    if (resumen) {
        resumen.scrollIntoView({ block: 'start' });
        resumen.focus({ preventScroll: true });
    }
    if (!form) return;

    var input = document.getElementById('archivo');
    var zona = document.getElementById('dropzone');
    var selector = document.getElementById('dispositivo');
    var cajaArchivo = document.getElementById('archivo-elegido');
    var nombreEl = document.getElementById('archivo-nombre');
    var tamanoEl = document.getElementById('archivo-tamano');
    var quitar = document.getElementById('archivo-quitar');
    var mensajeError = document.getElementById('mensaje-error');
    var boton = document.getElementById('btn-importar');
    var botonTexto = document.getElementById('btn-importar-texto');
    var procesando = document.getElementById('procesando');

    var MAX_BYTES = parseInt(form.getAttribute('data-max-bytes'), 10) || 5 * 1024 * 1024;
    var EXTENSIONES = ['.csv', '.xlsx'];
    var enviando = false;

    function formatearTamano(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
    }

    function mostrarError(texto) {
        mensajeError.textContent = texto;
        mensajeError.hidden = false;
    }

    function limpiarError() {
        mensajeError.hidden = true;
        mensajeError.textContent = '';
        zona.classList.remove('invalid');
        if (selector) selector.classList.remove('invalid');
    }

    /** Devuelve un texto de error si el archivo no es válido, o null si lo es. */
    function validarArchivo(archivo) {
        var nombre = archivo.name.toLowerCase();
        var valido = EXTENSIONES.some(function (ext) { return nombre.slice(-ext.length) === ext; });
        if (!valido) {
            if (nombre.slice(-4) === '.xls') {
                return 'El formato .xls (Excel antiguo) no es compatible. Guarda el archivo como .xlsx o .csv.';
            }
            return 'Formato no permitido. Sube un archivo .csv o .xlsx.';
        }
        if (archivo.size === 0) return 'El archivo está vacío.';
        if (archivo.size > MAX_BYTES) {
            return 'El archivo pesa ' + formatearTamano(archivo.size) + ' y supera el máximo de ' +
                formatearTamano(MAX_BYTES) + '.';
        }
        return null;
    }

    function actualizarArchivo() {
        limpiarError();
        var archivo = input.files && input.files[0];
        if (!archivo) {
            cajaArchivo.hidden = true;
            return;
        }
        var error = validarArchivo(archivo);
        if (error) {
            input.value = '';
            cajaArchivo.hidden = true;
            zona.classList.add('invalid');
            mostrarError(error);
            return;
        }
        nombreEl.textContent = archivo.name;
        tamanoEl.textContent = '(' + formatearTamano(archivo.size) + ')';
        cajaArchivo.hidden = false;
    }

    input.addEventListener('change', actualizarArchivo);

    quitar.addEventListener('click', function () {
        input.value = '';
        actualizarArchivo();
        input.focus();
    });

    /* ── Arrastrar y soltar (el input cubre la zona, así que el navegador ya recibe el archivo) ── */
    ['dragenter', 'dragover'].forEach(function (tipo) {
        zona.addEventListener(tipo, function () { zona.classList.add('dropzone-activa'); });
    });
    ['dragleave', 'drop'].forEach(function (tipo) {
        zona.addEventListener(tipo, function () { zona.classList.remove('dropzone-activa'); });
    });

    /* Evita que el navegador abra el archivo si se suelta fuera de la zona */
    ['dragover', 'drop'].forEach(function (tipo) {
        window.addEventListener(tipo, function (e) {
            if (e.target !== input) e.preventDefault();
        });
    });

    /* ── Envío ── */
    function marcarProcesando(activo) {
        enviando = activo;
        boton.classList.toggle('cargando', activo);
        boton.setAttribute('aria-disabled', activo ? 'true' : 'false');
        botonTexto.textContent = activo ? 'Procesando…' : 'Importar lecturas';
        procesando.hidden = !activo;
        form.setAttribute('aria-busy', activo ? 'true' : 'false');
    }

    form.addEventListener('submit', function (e) {
        if (enviando) {          // evita enviar dos veces el mismo archivo
            e.preventDefault();
            return;
        }
        limpiarError();

        if (selector && !selector.value) {
            e.preventDefault();
            selector.classList.add('invalid');
            mostrarError('Selecciona el dispositivo al que pertenecen las lecturas.');
            selector.focus();
            return;
        }
        var opcion = selector ? selector.options[selector.selectedIndex] : null;
        if (opcion && (opcion.disabled || opcion.getAttribute('data-activo') === 'false')) {
            e.preventDefault();
            selector.classList.add('invalid');
            mostrarError('El dispositivo seleccionado está inactivo. Actívalo en Mi Panel para poder importar lecturas.');
            selector.focus();
            return;
        }
        var archivo = input.files && input.files[0];
        if (!archivo) {
            e.preventDefault();
            zona.classList.add('invalid');
            mostrarError('Selecciona o arrastra un archivo .csv o .xlsx.');
            input.focus();
            return;
        }
        var error = validarArchivo(archivo);
        if (error) {
            e.preventDefault();
            zona.classList.add('invalid');
            mostrarError(error);
            return;
        }
        marcarProcesando(true);
    });

    /* Si el usuario vuelve con el botón «Atrás», no dejar el formulario bloqueado */
    window.addEventListener('pageshow', function (e) {
        if (e.persisted) marcarProcesando(false);
    });
})();
