package com.biblioteca.app.seguridad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;

/** Completa un conjunto de datos ficticios de demostración sin eliminar registros existentes. */
@Configuration
public class DemoDataInitializer {
    private static final String[] AREAS = {"Matemáticas", "Ciencias naturales", "Lengua y literatura", "Historia", "Geografía", "Tecnología", "Arte", "Inglés", "Filosofía", "Educación ambiental"};
    private static final String[] TEMAS = {"para jóvenes lectores", "guía ilustrada", "fundamentos y prácticas", "proyectos para el aula", "exploraciones y descubrimientos", "lecturas esenciales", "actividades paso a paso", "preguntas para investigar", "aprendizaje creativo", "retos y experimentos"};
    private static final String[] AUTORES = {"María Fernanda Ríos", "Carlos Andrés Méndez", "Laura Patricia Gómez", "Andrés Felipe Torres", "Sofía Ramírez", "Daniela Castillo", "Jorge Eduardo Pérez", "Camila Herrera", "Miguel Ángel Rojas", "Valentina Ortiz", "Santiago Moreno", "Paula Andrea Díaz"};
    private static final String[] EDITORIALES = {"Aula Abierta", "Ediciones Horizonte", "Biblioteca Escolar", "Nuevos Saberes", "Editorial Andina", "Aprender"};

    @Bean
    @Order(100)
    CommandLineRunner cargarDatosDeDemostracion(LibroRepository libros, EjemplarRepository ejemplares,
            UsuarioRepository usuarios, PrestamoRepository prestamos, MultaRepository multas,
            @Value("${app.demo-data.enabled:true}") boolean habilitado) {
        return args -> {
            if (!habilitado) return;
            if (libros.count() < 100) cargarCatalogo(libros);
            if (ejemplares.count() < 160) cargarEjemplares(libros, ejemplares);
            // Las cuentas demo se inicializan en DemoUsersInitializer. El orden bajo garantiza que ya existan.
            if (prestamos.count() < 100 && usuarios.count() > 0 && ejemplares.count() >= 100)
                cargarCirculacion(usuarios, ejemplares, prestamos, multas);
        };
    }

    private void cargarCatalogo(LibroRepository repo) {
        List<Libro> datos = new ArrayList<>();
        int existentes = (int) repo.count();
        for (int i = existentes; i < 100; i++) {
            String area = AREAS[i % AREAS.length];
            Libro l = new Libro();
            l.setTitulo(titulo(area, TEMAS[(i / AREAS.length) % TEMAS.length], i + 1));
            l.setAutor(AUTORES[i % AUTORES.length]);
            l.setCategoria(area);
            l.setEditorial(EDITORIALES[i % EDITORIALES.length]);
            l.setAnioPublicacion(2012 + (i % 14));
            l.setIsbn(String.format("978958%07d", 1000000 + i));
            l.setDescripcion("Material de demostración académica para consulta y préstamo en la biblioteca educativa.");
            l.setActivo(true);
            datos.add(l);
        }
        repo.saveAll(datos);
    }

    private String titulo(String area, String tema, int n) {
        return switch (area) {
            case "Matemáticas" -> "Matemáticas " + tema + " " + n;
            case "Ciencias naturales" -> "Ciencia y naturaleza: " + tema + " " + n;
            case "Lengua y literatura" -> "Palabras, historias y lectura " + n;
            case "Historia" -> "Historias del mundo: " + tema + " " + n;
            case "Geografía" -> "Atlas escolar y territorio " + n;
            case "Tecnología" -> "Tecnología e innovación " + tema + " " + n;
            case "Arte" -> "Arte, color y creatividad " + n;
            case "Inglés" -> "English learning: " + tema + " " + n;
            case "Filosofía" -> "Pensamiento y preguntas " + n;
            default -> "Cuidemos el planeta: " + tema + " " + n;
        };
    }

    private void cargarEjemplares(LibroRepository libros, EjemplarRepository repo) {
        List<Libro> fichas = libros.findByActivoTrue();
        List<Ejemplar> existentes = repo.findAll();
        java.util.Set<String> librosConCopia = new java.util.HashSet<>();
        java.util.Set<String> codigos = new java.util.HashSet<>();
        for (Ejemplar e : existentes) { librosConCopia.add(e.getLibroId()); codigos.add(e.getCodigo()); }
        List<Ejemplar> nuevas = new ArrayList<>();
        int codigo = 1;
        for (Libro ficha : fichas) {
            if (!librosConCopia.contains(ficha.getId())) {
                Ejemplar e = nuevoEjemplar(ficha, codigo, codigos);
                nuevas.add(e); codigos.add(e.getCodigo()); codigo++;
            }
        }
        int total = existentes.size() + nuevas.size();
        int indice = 0;
        while (total < 160 && !fichas.isEmpty()) {
            Libro ficha = fichas.get(indice++ % fichas.size());
            Ejemplar e = nuevoEjemplar(ficha, codigo, codigos);
            nuevas.add(e); codigos.add(e.getCodigo()); codigo++; total++;
        }
        if (!nuevas.isEmpty()) repo.saveAll(nuevas);
    }

    private Ejemplar nuevoEjemplar(Libro libro, int secuencia, java.util.Set<String> codigos) {
        int numero = secuencia;
        String codigo;
        do { codigo = String.format("EDU-%04d", numero++); } while (codigos.contains(codigo));
        Ejemplar e = new Ejemplar();
        e.setCodigo(codigo); e.setLibroId(libro.getId());
        int ubicacion = Math.abs(libro.getTitulo().hashCode());
        e.setUbicacion("Bloque " + (char)('A' + (ubicacion % 4)) + " · Estante " + (1 + (ubicacion % 12)));
        e.setEstado(EstadoEjemplar.DISPONIBLE);
        return e;
    }

    private void cargarCirculacion(UsuarioRepository usuariosRepo, EjemplarRepository ejemplaresRepo,
            PrestamoRepository prestamosRepo, MultaRepository multasRepo) {
        List<Usuario> lectores = usuariosRepo.findAll().stream().filter(u -> u.getRol() == Rol.LECTOR || u.getRol() == Rol.DOCENTE || u.getRol() == Rol.INVESTIGADOR).toList();
        if (lectores.isEmpty()) return;
        List<Ejemplar> todasLasCopias = ejemplaresRepo.findAll();
        java.util.Set<String> yaUsadas = prestamosRepo.findAll().stream().map(Prestamo::getEjemplarId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        List<Ejemplar> copias = todasLasCopias.stream().filter(e -> !yaUsadas.contains(e.getId())).toList();
        Random random = new Random(UTS_SEED);
        LocalDate hoy = LocalDate.now();
        List<Multa> sanciones = new ArrayList<>();
        int existentes = (int) prestamosRepo.count();
        int faltantes = Math.min(100 - existentes, copias.size());
        for (int n = 0; n < faltantes; n++) {
            int i = existentes + n;
            Ejemplar copia = copias.get(n);
            Usuario lector = lectores.get(i % lectores.size());
            int diasAtras = i < 58 ? 14 + random.nextInt(17) : 2 + random.nextInt(29);
            LocalDate inicio = hoy.minusDays(diasAtras);
            Prestamo p = new Prestamo();
            p.setUsuarioId(lector.getId()); p.setEjemplarId(copia.getId());
            p.setFechaPrestamo(inicio); p.setRegistradoPor("bibliotecario@biblioteca.local");
            p.setRenovaciones(0);
            if (i < 58) {
                int retraso = i % 5 == 0 ? 2 + (i % 6) : 0;
                LocalDate vencimiento = inicio.plusDays(10);
                LocalDate devolucion = vencimiento.plusDays(retraso);
                if (devolucion.isAfter(hoy)) devolucion = hoy;
                p.setFechaVencimiento(vencimiento); p.setFechaDevolucion(devolucion); p.setEstado(EstadoPrestamo.DEVUELTO);
                copia.setEstado(EstadoEjemplar.DISPONIBLE);
                long demoraReal = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(vencimiento, devolucion));
                if (demoraReal > 1 && sanciones.size() < 18) {
                    Multa m = new Multa(); m.setPrestamoId(null); m.setUsuarioId(lector.getId());
                    long diasMulta = demoraReal - 1;
                    m.setValor(new BigDecimal("1000").multiply(BigDecimal.valueOf(diasMulta)));
                    m.setMotivo("Demora en devolución: " + demoraReal + " días (tarifa demo de $1.000 COP por día, con 1 día de gracia).");
                    m.setEstado(EstadoMulta.PENDIENTE); m.setFechaRegistro(devolucion);
                    sanciones.add(m);
                }
            } else {
                int plazo = i % 4 == 0 ? 7 : 10;
                p.setFechaVencimiento(inicio.plusDays(plazo)); p.setEstado(EstadoPrestamo.ACTIVO);
                copia.setEstado(EstadoEjemplar.PRESTADO);
            }
            Prestamo guardado = prestamosRepo.save(p);
            if (i < 58 && guardado.getId() != null) {
                for (int j = sanciones.size() - 1; j >= 0; j--) {
                    Multa m = sanciones.get(j);
                    if (m.getPrestamoId() == null) { m.setPrestamoId(guardado.getId()); break; }
                }
            }
        }
        ejemplaresRepo.saveAll(todasLasCopias);
        if (!sanciones.isEmpty()) multasRepo.saveAll(sanciones);
    }
    private static final long UTS_SEED = 20261121L;
}
