package com.biblioteca.app.controladores;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;

@Controller
public class InformesController {
    private final LibroRepository libros;
    private final EjemplarRepository ejemplares;
    private final PrestamoRepository prestamos;
    private final ReservaRepository reservas;
    private final MultaRepository multas;

    public InformesController(LibroRepository libros, EjemplarRepository ejemplares,
            PrestamoRepository prestamos, ReservaRepository reservas, MultaRepository multas) {
        this.libros=libros; this.ejemplares=ejemplares; this.prestamos=prestamos;
        this.reservas=reservas; this.multas=multas;
    }

    @GetMapping("/informes")
    public String mostrar(@RequestParam(required=false) String desde,
            @RequestParam(required=false) String hasta, Model model) {
        LocalDate hoy=LocalDate.now();
        LocalDate inicio=parsear(desde, hoy.withDayOfMonth(1));
        LocalDate fin=parsear(hasta, hoy);
        if (inicio.isAfter(fin)) { LocalDate tmp=inicio; inicio=fin; fin=tmp; }
        final LocalDate desdeFecha=inicio, hastaFecha=fin;
        List<Prestamo> todosPrestamos=prestamos.findAll();
        List<Prestamo> delPeriodo=todosPrestamos.stream().filter(p->enRango(p.getFechaPrestamo(),desdeFecha,hastaFecha)).toList();
        List<Prestamo> devoluciones=todosPrestamos.stream().filter(p->enRango(p.getFechaDevolucion(),desdeFecha,hastaFecha)).toList();
        List<Reserva> reservasPeriodo=reservas.findAll().stream()
                .filter(r->r.getFechaSolicitud()!=null && !r.getFechaSolicitud().toLocalDate().isBefore(desdeFecha)
                        && !r.getFechaSolicitud().toLocalDate().isAfter(hastaFecha)).toList();
        List<Multa> multasPeriodo=multas.findAll().stream().filter(m->enRango(m.getFechaRegistro(),desdeFecha,hastaFecha)).toList();
        long activos=todosPrestamos.stream().filter(p->p.getEstado()==EstadoPrestamo.ACTIVO).count();
        long vencidos=todosPrestamos.stream().filter(p->p.getEstado()==EstadoPrestamo.ACTIVO
                && p.getFechaVencimiento()!=null && p.getFechaVencimiento().isBefore(hoy)).count();
        long copiasDisponibles=ejemplares.findByEstado(EstadoEjemplar.DISPONIBLE).size();
        long copiasPrestadas=ejemplares.findByEstado(EstadoEjemplar.PRESTADO).size();
        long reservasActivas=reservas.findAll().stream().filter(r->r.getEstado()==EstadoReserva.ACTIVA || r.getEstado()==EstadoReserva.DISPONIBLE).count();
        Map<String,Long> prestamosPorEstado=delPeriodo.stream().collect(Collectors.groupingBy(p->p.getEstado().name(),Collectors.counting()));
        model.addAttribute("desde",inicio); model.addAttribute("hasta",fin); model.addAttribute("fechaGeneracion",LocalDateTime.now());
        model.addAttribute("totalTitulos",libros.findByActivoTrue().size());
        model.addAttribute("totalEjemplares",ejemplares.count()); model.addAttribute("copiasDisponibles",copiasDisponibles);
        model.addAttribute("copiasPrestadas",copiasPrestadas); model.addAttribute("prestamosPeriodo",delPeriodo.size());
        model.addAttribute("devolucionesPeriodo",devoluciones.size()); model.addAttribute("prestamosActivos",activos);
        model.addAttribute("prestamosVencidos",vencidos); model.addAttribute("reservasPeriodo",reservasPeriodo.size());
        model.addAttribute("reservasActivas",reservasActivas); model.addAttribute("multasPeriodo",multasPeriodo.size());
        model.addAttribute("multasPendientes",multasPeriodo.stream().filter(m->m.getEstado()==EstadoMulta.PENDIENTE || m.getEstado()==EstadoMulta.PENDIENTE_CONFIGURACION).count());
        model.addAttribute("prestamosPorEstado",prestamosPorEstado);
        return "informes";
    }

    @GetMapping("/informes/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam(required=false) String desde,
            @RequestParam(required=false) String hasta) {
        LocalDate hoy=LocalDate.now(); LocalDate inicio=parsear(desde,hoy.withDayOfMonth(1));
        LocalDate fin=parsear(hasta,hoy); if(inicio.isAfter(fin)){LocalDate t=inicio;inicio=fin;fin=t;}
        final LocalDate desdeFecha=inicio, hastaFecha=fin;
        List<Prestamo> ps=prestamos.findAll();
        long nuevos=ps.stream().filter(p->enRango(p.getFechaPrestamo(),desdeFecha,hastaFecha)).count();
        long devoluciones=ps.stream().filter(p->enRango(p.getFechaDevolucion(),desdeFecha,hastaFecha)).count();
        long reservasPeriodo=reservas.findAll().stream().filter(r->r.getFechaSolicitud()!=null
                && !r.getFechaSolicitud().toLocalDate().isBefore(desdeFecha)&&!r.getFechaSolicitud().toLocalDate().isAfter(hastaFecha)).count();
        var multasDelPeriodo=multas.findAll().stream().filter(m->enRango(m.getFechaRegistro(),desdeFecha,hastaFecha)).toList();
        long multasPeriodo=multasDelPeriodo.size();
        long multasPendientes=multasDelPeriodo.stream().filter(m->m.getEstado()==EstadoMulta.PENDIENTE || m.getEstado()==EstadoMulta.PENDIENTE_CONFIGURACION).count();
        long activos=ps.stream().filter(p->p.getEstado()==EstadoPrestamo.ACTIVO).count();
        long vencidos=ps.stream().filter(p->p.getEstado()==EstadoPrestamo.ACTIVO && p.getFechaVencimiento()!=null && p.getFechaVencimiento().isBefore(hoy)).count();
        long reservasActivas=reservas.findAll().stream().filter(r->r.getEstado()==EstadoReserva.ACTIVA || r.getEstado()==EstadoReserva.DISPONIBLE).count();
        String csv="Indicador,Valor\n"+
                "Desde,"+inicio+"\nHasta,"+fin+"\nFecha de generación,"+LocalDateTime.now()+"\n"+
                "Títulos activos,"+libros.findByActivoTrue().size()+"\n"+
                "Ejemplares totales,"+ejemplares.count()+"\n"+
                "Ejemplares disponibles,"+ejemplares.findByEstado(EstadoEjemplar.DISPONIBLE).size()+"\n"+
                "Ejemplares prestados,"+ejemplares.findByEstado(EstadoEjemplar.PRESTADO).size()+"\n"+
                "Préstamos del periodo,"+nuevos+"\nDevoluciones del periodo,"+devoluciones+"\n"+
                "Préstamos activos,"+activos+"\nPréstamos vencidos,"+vencidos+"\n"+
                "Reservas del periodo,"+reservasPeriodo+"\nReservas activas,"+reservasActivas+"\n"+
                "Multas registradas del periodo,"+multasPeriodo+"\nMultas pendientes del periodo,"+multasPendientes+"\n";
        byte[] bytes=("\uFEFF"+csv).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=informe_biblioteca_"+inicio+"_"+fin+".csv")
                .contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).body(bytes);
    }

    private LocalDate parsear(String valor,LocalDate defecto){try{return valor==null||valor.isBlank()?defecto:LocalDate.parse(valor);}catch(Exception e){return defecto;}}
    private boolean enRango(LocalDate fecha,LocalDate inicio,LocalDate fin){return fecha!=null&&!fecha.isBefore(inicio)&&!fecha.isAfter(fin);}
}
