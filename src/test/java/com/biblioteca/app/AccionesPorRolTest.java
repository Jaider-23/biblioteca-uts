package com.biblioteca.app;

import static com.biblioteca.app.entidades.Rol.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.seguridad.*;
import com.biblioteca.app.servicios.AuditoriaService;
import com.mongodb.client.result.UpdateResult;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@Import({SecurityConfig.class, UsuarioDetailsService.class})
class AccionesPorRolTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UsuarioRepository usuarios;
    @MockitoBean LibroRepository libros;
    @MockitoBean EjemplarRepository ejemplares;
    @MockitoBean PrestamoRepository prestamos;
    @MockitoBean ReservaRepository reservas;
    @MockitoBean MultaRepository multas;
    @MockitoBean RecursoDigitalRepository recursos;
    @MockitoBean DocumentoArchivoRepository archivo;
    @MockitoBean EventoAuditoriaRepository eventos;
    @MockitoBean AvisoVencimientoRepository avisos;
    @MockitoBean AuditoriaService auditoria;
    @MockitoBean MongoTemplate mongo;

    @org.junit.jupiter.api.Test
    void catalogoPublico() throws Exception {
        Libro libro = new Libro(); libro.setId("libro"); libro.setTitulo("Atlas"); libro.setActivo(true);
        when(libros.findById("libro")).thenReturn(Optional.of(libro));
        when(libros.findByActivoTrue()).thenReturn(List.of(libro));
        mvc.perform(get("/catalogo")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Reservar material")));
        mvc.perform(get("/catalogo/disponibilidad").param("libroId","libro")).andExpect(status().isOk());
        var inicio = mvc.perform(get("/catalogo/gestionar?libroId=libro"))
                .andExpect(redirectedUrl("/login")).andReturn();
        var sesion = (MockHttpSession) inicio.getRequest().getSession(false);
        Usuario usuario = new Usuario("Ana","Prueba","ana@example.test",encoder.encode("clave"),LECTOR,true);
        when(usuarios.findByCorreoIgnoreCase("ana@example.test")).thenReturn(Optional.of(usuario));
        var resultado = mvc.perform(post("/login").session(sesion).with(csrf())
                .param("correo","ana@example.test").param("contrasena","clave"))
                .andExpect(status().is3xxRedirection()).andReturn();
        assertTrue(resultado.getResponse().getRedirectedUrl().contains("/catalogo/gestionar?libroId=libro"));
        mvc.perform(post("/catalogo/libro/reservar").with(csrf())).andExpect(redirectedUrl("/login"));
        verify(reservas,never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(Rol.class)
    void accionesDelPerfil(Rol rol) throws Exception {
        String correo = rol.name().toLowerCase(Locale.ROOT) + "@example.test";
        Usuario u = new Usuario("Persona", "Prueba", correo, encoder.encode("ClaveLocal"), rol, true);
        u.setId("persona");
        when(usuarios.findByCorreoIgnoreCase(correo)).thenReturn(Optional.of(u));
        when(usuarios.findById("persona")).thenReturn(Optional.of(u));
        var sesion = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                .param("correo", correo).param("contrasena","ClaveLocal"))
                .andExpect(redirectedUrl("/home")).andReturn().getRequest().getSession(false);
        assertNotNull(sesion);
        Libro libro = new Libro(); libro.setId("libro"); libro.setTitulo("Atlas"); libro.setActivo(true);
        when(libros.findById("libro")).thenReturn(Optional.of(libro));
        Ejemplar copia = new Ejemplar(); copia.setId("copia"); copia.setLibroId("libro");
        copia.setEstado(EstadoEjemplar.DISPONIBLE);
        when(ejemplares.findById("copia")).thenReturn(Optional.of(copia));
        when(mongo.updateFirst(any(Query.class), any(Update.class), eq(Ejemplar.class)))
                .thenReturn(UpdateResult.acknowledged(1,1L,null));
        Prestamo prestamo = new Prestamo(); prestamo.setId("prestamo"); prestamo.setUsuarioId("persona");
        prestamo.setEjemplarId("copia"); prestamo.setEstado(EstadoPrestamo.ACTIVO);
        prestamo.setFechaVencimiento(LocalDate.now().plusDays(5));
        when(prestamos.findById("prestamo")).thenReturn(Optional.of(prestamo));
        Reserva reserva = new Reserva(); reserva.setUsuarioId("persona"); reserva.setLibroId("libro");
        when(reservas.findById("reserva")).thenReturn(Optional.of(reserva));
        Multa multa = new Multa(); multa.setEstado(EstadoMulta.PENDIENTE);
        multa.setValor(java.math.BigDecimal.TEN);
        when(multas.findById("multa")).thenReturn(Optional.of(multa));
        when(avisos.findById("aviso")).thenReturn(Optional.of(new AvisoVencimiento()));

        boolean gestion = rol == ADMINISTRADOR || rol == BIBLIOTECARIO;
        boolean informes = gestion || rol == COORDINADOR;
        boolean fichas = gestion || rol == CATALOGADOR;
        boolean circulacion = gestion || rol == AUXILIAR_PRESTAMOS;
        boolean digital = gestion || rol == ENCARGADO_RECURSOS_DIGITALES;
        boolean documentos = gestion || rol == ARCHIVISTA;
        for (String ruta : List.of("/home","/catalogo","/mi-cuenta","/recursos-digitales","/archivo",
                "/catalogo/disponibilidad?libroId=libro")) consultar(sesion,ruta,true);
        consultar(sesion,"/usuarios/listar",rol == ADMINISTRADOR);
        consultar(sesion,"/ejemplares",gestion);
        consultar(sesion,"/libros/nuevo",fichas);
        consultar(sesion,"/prestamos",circulacion);
        consultar(sesion,"/reservas",gestion);
        consultar(sesion,"/multas",gestion);
        consultar(sesion,"/archivo/nuevo",documentos);
        consultar(sesion,"/recursos-digitales/nuevo",digital);
        consultar(sesion,"/informes",informes);
        consultar(sesion,"/informes/exportar",informes);
        consultar(sesion,"/auditoria",informes);

        var recurso = new RecursoDigital(); recurso.setId("digital"); recurso.setTitulo("Material restringido");
        recurso.setActivo(true); recurso.setRestringido(true); recurso.setRolesPermitidos(List.of("DOCENTE"));
        when(recursos.findById("digital")).thenReturn(Optional.of(recurso));
        when(recursos.findByActivoTrue()).thenReturn(List.of(recurso));
        mvc.perform(get("/recursos-digitales").session(sesion)).andExpect(model().attribute(
                "recursos", digital || rol == DOCENTE ? List.of(recurso) : List.of()));
        var doc = new DocumentoArchivo(); doc.setId("doc"); doc.setTitulo("Expediente");
        doc.setActivo(true); doc.setNivelAcceso("RESTRINGIDO");
        when(archivo.findById("doc")).thenReturn(Optional.of(doc));
        when(archivo.findByActivoTrue()).thenReturn(List.of(doc));
        mvc.perform(get("/archivo").session(sesion)).andExpect(model().attribute(
                "documentos", documentos ? List.of(doc) : List.of()));
        consultar(sesion,"/libros/editar/libro",fichas);
        consultar(sesion,"/ejemplares/nuevo",gestion);
        consultar(sesion,"/ejemplares/editar/copia",gestion);
        consultar(sesion,"/prestamos/nuevo",circulacion);
        consultar(sesion,"/usuarios/formulario",rol == ADMINISTRADOR);
        consultar(sesion,"/usuarios/editar/persona",rol == ADMINISTRADOR);
        consultar(sesion,"/recursos-digitales/editar/digital",digital);
        consultar(sesion,"/archivo/editar/doc",documentos);
        operar(sesion,"/usuarios/guardar",rol == ADMINISTRADOR,"nombre","Ana","apellido","Prueba",
                "correo","alta@example.test","contrasena","ClaveLocal","rol","LECTOR");
        operar(sesion,"/libros/guardar",fichas,"titulo","Atlas","autor","Ana","categoria","Mapas");
        operar(sesion,"/ejemplares/guardar",gestion,"libroId","libro","codigo","A01","ubicacion","Sala");
        operar(sesion,"/archivo/guardar",documentos,"titulo","Acta","serie","Actas","identificador","A1",
                "ubicacion","Sala","nivelAcceso","PUBLICO");
        operar(sesion,"/recursos-digitales/guardar",digital,"titulo","Atlas","tipo","PDF","ubicacion","Sala");
        operar(sesion,"/prestamos/guardar",circulacion,"usuarioId","persona","ejemplarId","copia",
                "fechaVencimiento",LocalDate.now().plusDays(5).toString());
        operar(sesion,"/mi-cuenta/renovar/prestamo",true);
        assertEquals(1,prestamo.getRenovaciones());
        copia.setEstado(EstadoEjemplar.PRESTADO);
        operar(sesion,"/prestamos/devolver/prestamo",circulacion);
        assertEquals(circulacion ? EstadoPrestamo.DEVUELTO : EstadoPrestamo.ACTIVO,prestamo.getEstado());
        operar(sesion,"/catalogo/libro/reservar",true);
        operar(sesion,"/mi-cuenta/reservas/reserva/cancelar",true);
        assertEquals(EstadoReserva.CANCELADA,reserva.getEstado());
        operar(sesion,"/multas/multa/pagar",gestion);
        operar(sesion,"/auditoria/avisos/aviso/leido",informes);
        reserva.setEstado(EstadoReserva.ACTIVA);
        operar(sesion,"/reservas/reserva/cancelar",gestion);
        when(ejemplares.existsById("copia")).thenReturn(true);
        operar(sesion,"/ejemplares/eliminar/copia",gestion);
        operar(sesion,"/libros/eliminar/libro",fichas);
        operar(sesion,"/recursos-digitales/desactivar/digital",digital);
        operar(sesion,"/archivo/desactivar/doc",documentos);
        Usuario otro = new Usuario("Otra","Persona","otra@example.test","",LECTOR,true);
        otro.setId("otra"); when(usuarios.findById("otra")).thenReturn(Optional.of(otro));
        operar(sesion,"/usuarios/eliminar/otra",rol == ADMINISTRADOR);
        prestamo.setUsuarioId("otra-persona"); prestamo.setEstado(EstadoPrestamo.ACTIVO);
        reserva.setUsuarioId("otra-persona"); reserva.setEstado(EstadoReserva.ACTIVA);
        for (String ruta : List.of("/mi-cuenta/renovar/prestamo","/mi-cuenta/reservas/reserva/cancelar")) {
            mvc.perform(post(ruta).session(sesion).with(csrf())).andExpect(flash().attributeExists("error"));
        }
        assertEquals(EstadoReserva.ACTIVA,reserva.getEstado());
        assertEquals(1,prestamo.getRenovaciones());
        mvc.perform(post("/logout").session(sesion).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertTrue(sesion.isInvalid());
    }

    private void consultar(MockHttpSession sesion,String ruta,boolean permitido) throws Exception {
        mvc.perform(get(ruta).session(sesion)).andExpect(status().is(permitido ? 200 : 403));
    }

    private void operar(MockHttpSession sesion,String ruta,boolean permitido,String... campos) throws Exception {
        var peticion = post(ruta).session(sesion).with(csrf());
        for(int i=0;i<campos.length;i+=2) peticion.param(campos[i],campos[i+1]);
        var resultado = mvc.perform(peticion);
        if(permitido) resultado.andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("mensaje"));
        else resultado.andExpect(status().isForbidden());
    }
}



