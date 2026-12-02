package com.example.DisenoProductosServicios.Controllers;

import com.example.DisenoProductosServicios.DTO.ImportacionResumen;
import com.example.DisenoProductosServicios.Importacion.ArchivoImportacionException;
import com.example.DisenoProductosServicios.Importacion.PlantillaImportacion;
import com.example.DisenoProductosServicios.Models.DispositivoESP32;
import com.example.DisenoProductosServicios.Models.User;
import com.example.DisenoProductosServicios.ResourceNotFoundException;
import com.example.DisenoProductosServicios.Services.DispositivoESP32Service;
import com.example.DisenoProductosServicios.Services.ImportacionService;
import com.example.DisenoProductosServicios.Services.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Importación masiva de lecturas desde archivos CSV / Excel.
 *
 *  GET  /importacion                    pantalla de carga
 *  POST /importacion                    procesa el archivo (patrón Post/Redirect/Get: el resumen viaja como flash)
 *  GET  /importacion/plantilla/csv      descarga de la plantilla CSV
 *  GET  /importacion/plantilla/xlsx     descarga de la plantilla Excel
 *
 * Solo orquesta la petición: la lectura y validación están en el paquete Importacion y en ImportacionService.
 * La autenticación la exige SecurityConfig (anyRequest().authenticated()).
 */
@Controller
@RequestMapping("/importacion")
public class ImportacionController {

    private static final Logger LOG = LoggerFactory.getLogger(ImportacionController.class);
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ImportacionService importacionService;
    private final DispositivoESP32Service dispositivoService;
    private final UserService userService;
    private final PlantillaImportacion plantilla = new PlantillaImportacion();

    public ImportacionController(ImportacionService importacionService,
                                 DispositivoESP32Service dispositivoService,
                                 UserService userService) {
        this.importacionService = importacionService;
        this.dispositivoService = dispositivoService;
        this.userService = userService;
    }

    @GetMapping
    public String pantalla(Model model) {
        // El administrador no usa las vistas de monitoreo: se dirige a su gestión de usuarios
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        List<DispositivoESP32> dispositivos = dispositivoService.listarPorUsuario(usuarioActual().getIdUsuarios());
        model.addAttribute("title", "Importar lecturas");
        model.addAttribute("activePage", "importacion");
        model.addAttribute("dispositivos", dispositivos);
        model.addAttribute("hayDispositivosActivos", dispositivos.stream()
                .anyMatch(d -> Boolean.TRUE.equals(d.getActivo())));
        model.addAttribute("maxFilas", importacionService.getMaxFilas());
        model.addAttribute("maxMb", importacionService.getMaxMegabytes());
        // "resumen", "error" e "idDispositivoSeleccionado" llegan como atributos flash tras procesar un archivo
        return "importacion";
    }

    @PostMapping
    public String procesar(@RequestParam(value = "archivo", required = false) MultipartFile archivo,
                           @RequestParam(value = "idDispositivo", required = false) Long idDispositivo,
                           RedirectAttributes ra) {
        if (esAdministrador()) {
            return "redirect:/panel";
        }
        ra.addFlashAttribute("idDispositivoSeleccionado", idDispositivo);

        // Solo se puede importar hacia un dispositivo que pertenezca al usuario autenticado
        DispositivoESP32 dispositivo = idDispositivo == null ? null
                : dispositivoService.listarPorUsuario(usuarioActual().getIdUsuarios()).stream()
                .filter(d -> idDispositivo.equals(d.getIdDispositivo()))
                .findFirst()
                .orElse(null);
        if (dispositivo == null) {
            ra.addFlashAttribute("error", "Selecciona uno de tus dispositivos para asociar las lecturas.");
            return "redirect:/importacion";
        }
        // No se pueden importar lecturas hacia un dispositivo inactivo
        if (!Boolean.TRUE.equals(dispositivo.getActivo())) {
            ra.addFlashAttribute("error",
                    "El dispositivo seleccionado está inactivo. Actívalo en Mi Panel para poder importar lecturas.");
            return "redirect:/importacion";
        }

        try {
            ImportacionResumen resumen = importacionService.importar(archivo, dispositivo);
            ra.addFlashAttribute("resumen", resumen);
        } catch (ArchivoImportacionException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (RuntimeException e) {
            LOG.error("Error inesperado durante la importación", e);
            ra.addFlashAttribute("error", "Ocurrió un error inesperado al procesar el archivo. Inténtalo nuevamente.");
        }
        return "redirect:/importacion";
    }

    @GetMapping("/plantilla/csv")
    public ResponseEntity<byte[]> plantillaCsv() {
        return descarga(plantilla.csv(), CSV, PlantillaImportacion.NOMBRE_CSV);
    }

    @GetMapping("/plantilla/xlsx")
    public ResponseEntity<byte[]> plantillaXlsx() {
        return descarga(plantilla.xlsx(), XLSX, PlantillaImportacion.NOMBRE_XLSX);
    }

    /** Archivo más grande que el límite configurado (spring.servlet.multipart.max-file-size). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoDemasiadoGrande(RedirectAttributes ra) {
        ra.addFlashAttribute("error",
                "El archivo supera el tamaño máximo de " + importacionService.getMaxMegabytes() + " MB.");
        return "redirect:/importacion";
    }

    private ResponseEntity<byte[]> descarga(byte[] contenido, MediaType tipo, String nombre) {
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .contentLength(contenido.length)
                .body(contenido);
    }

    private User usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : null;
        return userService.buscarPorUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión inválida o usuario inexistente"));
    }

    private boolean esAdministrador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()));
    }
}
