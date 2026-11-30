package com.biblioteca.app.controladores;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;
import jakarta.validation.Valid;

@Controller
public class RecursosController {
    private final RecursoDigitalRepository recursos;
    private final DocumentoArchivoRepository archivo;
    private final AuditoriaService auditoria;
    public RecursosController(RecursoDigitalRepository recursos, DocumentoArchivoRepository archivo, AuditoriaService auditoria) { this.recursos=recursos; this.archivo=archivo; this.auditoria=auditoria; }

    @GetMapping("/recursos-digitales")
    public String listarRecursos(@RequestParam(required=false) String q, Authentication auth, Model model) {
        List<RecursoDigital> encontrados=(q==null||q.isBlank())?recursos.findByActivoTrue():recursos.findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrTipoContainingIgnoreCase(q,q,q);
        model.addAttribute("recursos",encontrados.stream().filter(RecursoDigital::isActivo).filter(r->autorizado(r,auth)).toList());
        model.addAttribute("q",q==null?"":q); model.addAttribute("puedeAdministrar",tieneRol(auth,"ADMINISTRADOR","ENCARGADO_RECURSOS_DIGITALES","BIBLIOTECARIO"));
        return "recursos-digitales";
    }
    @GetMapping("/recursos-digitales/nuevo")
    public String nuevoRecurso(Model m){m.addAttribute("recurso",new RecursoDigital());m.addAttribute("roles",Rol.values());return "recurso-formulario";}
    @GetMapping("/recursos-digitales/editar/{id}")
    public String editarRecurso(@PathVariable String id, Model m, RedirectAttributes flash){
        RecursoDigital r=recursos.findById(id).orElse(null); if(r==null){flash.addFlashAttribute("error","Recurso no encontrado.");return "redirect:/recursos-digitales";}
        m.addAttribute("recurso",r);m.addAttribute("roles",Rol.values());return "recurso-formulario";
    }
    @PostMapping("/recursos-digitales/guardar")
    public String guardarRecurso(@Valid @ModelAttribute("recurso") RecursoDigital recurso, BindingResult errors, Model m, RedirectAttributes flash, Authentication auth){
        if(recurso.getId()==null||recurso.getId().isBlank())recurso.setId(null);
        if(errors.hasErrors()){m.addAttribute("roles",Rol.values());return "recurso-formulario";}
        RecursoDigital original=recurso.getId()==null?null:recursos.findById(recurso.getId()).orElse(null);
        if(recurso.getId()!=null&&original==null){flash.addFlashAttribute("error","Recurso no encontrado.");return "redirect:/recursos-digitales";}
        recurso.setActivo(original==null||original.isActivo());
        recurso.setTitulo(limpiar(recurso.getTitulo())); recurso.setTipo(limpiar(recurso.getTipo())); recurso.setUbicacion(limpiar(recurso.getUbicacion()));
        if(!recurso.isRestringido()) recurso.setRolesPermitidos(List.of());
        else recurso.setRolesPermitidos(recurso.getRolesPermitidos().stream().filter(x->rolValido(x)).distinct().toList());
        recursos.save(recurso); auditoria.registrar(auth, original==null?"RECURSO_DIGITAL_CREADO":"RECURSO_DIGITAL_ACTUALIZADO","RECURSO_DIGITAL",recurso.getId(),recurso.getTitulo()); flash.addFlashAttribute("mensaje","Recurso digital guardado."); return "redirect:/recursos-digitales";
    }
    @PostMapping("/recursos-digitales/desactivar/{id}")
    public String desactivarRecurso(@PathVariable String id, RedirectAttributes flash, Authentication auth){RecursoDigital r=recursos.findById(id).orElse(null);if(r==null)flash.addFlashAttribute("error","Recurso no encontrado.");else{r.setActivo(false);recursos.save(r);auditoria.registrar(auth,"RECURSO_DIGITAL_DESACTIVADO","RECURSO_DIGITAL",id,r.getTitulo());flash.addFlashAttribute("mensaje","Recurso desactivado.");}return "redirect:/recursos-digitales";}

    @GetMapping("/archivo")
    public String listarArchivo(@RequestParam(required=false) String q, Authentication auth, Model model){
        List<DocumentoArchivo> docs=(q==null||q.isBlank())?archivo.findByActivoTrue():archivo.findByIdentificadorContainingIgnoreCaseOrTituloContainingIgnoreCaseOrSerieContainingIgnoreCase(q,q,q);
        model.addAttribute("documentos",docs.stream().filter(DocumentoArchivo::isActivo).filter(d->autorizado(d,auth)).toList());
        model.addAttribute("q",q==null?"":q); model.addAttribute("puedeAdministrar",tieneRol(auth,"ADMINISTRADOR","ARCHIVISTA","BIBLIOTECARIO"));
        return "archivo";
    }
    @GetMapping("/archivo/nuevo")
    public String nuevoDocumento(Model m){m.addAttribute("documento",new DocumentoArchivo());return "archivo-formulario";}
    @GetMapping("/archivo/editar/{id}")
    public String editarDocumento(@PathVariable String id, Model m, RedirectAttributes flash){DocumentoArchivo d=archivo.findById(id).orElse(null);if(d==null){flash.addFlashAttribute("error","Documento no encontrado.");return "redirect:/archivo";}m.addAttribute("documento",d);return "archivo-formulario";}
    @PostMapping("/archivo/guardar")
    public String guardarDocumento(@Valid @ModelAttribute("documento") DocumentoArchivo d, BindingResult errors, Model m, RedirectAttributes flash, Authentication auth){
        if(d.getId()==null||d.getId().isBlank())d.setId(null);
        if(errors.hasErrors())return "archivo-formulario";
        DocumentoArchivo original=d.getId()==null?null:archivo.findById(d.getId()).orElse(null);
        if(d.getId()!=null&&original==null){flash.addFlashAttribute("error","Documento no encontrado.");return "redirect:/archivo";}
        d.setActivo(original==null||original.isActivo());
        d.setIdentificador(limpiar(d.getIdentificador())); d.setTitulo(limpiar(d.getTitulo())); d.setSerie(limpiar(d.getSerie()));
        if(!List.of("PUBLICO","RESTRINGIDO").contains(d.getNivelAcceso())) d.setNivelAcceso("RESTRINGIDO");
        DocumentoArchivo existente=archivo.findByIdentificadorIgnoreCase(d.getIdentificador()).orElse(null);
        if(existente!=null && (d.getId()==null || !existente.getId().equals(d.getId()))){errors.rejectValue("identificador","duplicado","El identificador ya está registrado.");return "archivo-formulario";}
        archivo.save(d); auditoria.registrar(auth,original==null?"DOCUMENTO_ARCHIVO_CREADO":"DOCUMENTO_ARCHIVO_ACTUALIZADO","DOCUMENTO_ARCHIVO",d.getId(),d.getIdentificador()+" · "+d.getTitulo()); flash.addFlashAttribute("mensaje","Documento de archivo guardado.");return "redirect:/archivo";
    }
    @PostMapping("/archivo/desactivar/{id}")
    public String desactivarDocumento(@PathVariable String id, RedirectAttributes flash, Authentication auth){DocumentoArchivo d=archivo.findById(id).orElse(null);if(d==null)flash.addFlashAttribute("error","Documento no encontrado.");else{d.setActivo(false);archivo.save(d);auditoria.registrar(auth,"DOCUMENTO_ARCHIVO_DESACTIVADO","DOCUMENTO_ARCHIVO",id,d.getIdentificador());flash.addFlashAttribute("mensaje","Documento desactivado.");}return "redirect:/archivo";}

    private boolean autorizado(RecursoDigital r,Authentication a){return !r.isRestringido()||tieneRol(a,"ADMINISTRADOR","BIBLIOTECARIO","ENCARGADO_RECURSOS_DIGITALES")||r.getRolesPermitidos().stream().anyMatch(x->tieneRol(a,x));}
    private boolean autorizado(DocumentoArchivo d,Authentication a){return "PUBLICO".equals(d.getNivelAcceso())||tieneRol(a,"ADMINISTRADOR","BIBLIOTECARIO","ARCHIVISTA");}
    private boolean tieneRol(Authentication a,String... roles){return a!=null&&java.util.Arrays.stream(roles).anyMatch(r->a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_"+r)));}
    private boolean rolValido(String r){try{Rol.valueOf(r);return true;}catch(Exception e){return false;}}
    private String limpiar(String s){return s==null?"":s.trim();}
}
