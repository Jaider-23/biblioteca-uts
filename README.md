# Biblioteca UTS

Aplicación web de gestión bibliotecaria de las Unidades Tecnológicas de Santander. Cualquier visitante puede buscar títulos, combinar filtros y consultar ejemplares disponibles. Los lectores inician sesión para reservar materiales, renovar préstamos y consultar su cuenta.

**Java 17 · Spring Boot · Spring Security · Thymeleaf · MongoDB**

[Visitar Biblioteca UTS](https://biblioteca-uts.onrender.com/) · [Explorar el catálogo sin iniciar sesión](https://biblioteca-uts.onrender.com/catalogo)

La aplicación pública se ejecuta en Render y guarda los datos en MongoDB Atlas. La base desplegada se inicializó con una copia del 30 de noviembre de 2026. Desde entonces, cada entorno guarda sus propios cambios.

## La aplicación en imágenes

| Informes de gestión | Auditoría y vencimientos |
| --- | --- |
| [![Indicadores del inventario y devoluciones del periodo](docs/capturas/informes.png)](docs/capturas/informes.png) | [![Avisos de préstamos vencidos y seguimiento de lectura](docs/capturas/auditoria.png)](docs/capturas/auditoria.png) |
| El coordinador filtra por fechas y exporta los resultados a CSV. | El personal autorizado consulta el historial y marca los avisos como leídos. |

## Funcionalidades

- **Catálogo público.** Búsqueda por título, autor, ISBN y categoría, con disponibilidad por ejemplar.
- **Circulación.** Registro de préstamos y devoluciones, renovaciones, cola de reservas y multas. Al asignarse un ejemplar, el lector dispone de dos días calendario para recogerlo.
- **Cuenta del lector.** Consulta de préstamos, reservas y multas propios.
- **Recursos y archivo.** Registro y consulta de materiales digitales y documentos según el perfil.
- **Administración.** Gestión de usuarios, inventario e informes, con permisos diferenciados para diez perfiles.

## Ejecutar en Windows

Instala un JDK 17 o superior e inicia Docker Desktop con contenedores Linux. Desde PowerShell, abre la carpeta del proyecto y ejecuta:

```powershell
.\INICIAR_BIBLIOTECA.bat
```

El script inicia MongoDB con Docker Compose, espera a que esté listo el conjunto de réplicas y arranca Spring Boot con Maven Wrapper. Abre [la biblioteca local](http://localhost:8080), pulsa **Explorar el catálogo** o crea una cuenta de lector.

### Probar los perfiles de demostración

Para una base de datos local de prueba, configura estas variables en PowerShell antes de iniciar la aplicación. Introduce una contraseña propia de al menos doce caracteres:

```powershell
$env:APP_DEMO_USERS_ENABLED = 'true'
$env:APP_DEMO_USERS_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña de demostración' -AsSecureString)).Password
.\INICIAR_BIBLIOTECA.bat
```

El inicializador crea las cuentas que faltan. Puedes entrar como `lector@biblioteca.local`, `auxiliar.prestamos@biblioteca.local` o `coordinador@biblioteca.local` con la contraseña que elegiste. Los administradores pueden configurar una cuenta inicial mediante `APP_ADMIN_EMAIL` y `APP_ADMIN_PASSWORD`. Para usar otra base de datos, define `SPRING_MONGODB_URI` con la URI de un conjunto de réplicas.

## Del préstamo al informe

Al registrar una devolución, el sistema cierra el préstamo, actualiza la disponibilidad del ejemplar y registra el evento de auditoría. Si hay lectores en espera, consulta la cola en orden de solicitud. El repositorio de reservas expresa ese orden mediante Spring Data:

```java
List<Reserva> findByLibroIdAndEstadoOrderByFechaSolicitudAsc(String libroId, EstadoReserva estado);
```

Consulta el [controlador de préstamos](src/main/java/com/biblioteca/app/controladores/PrestamoController.java), el [repositorio de reservas](src/main/java/com/biblioteca/app/repositorios/ReservaRepository.java) y el [servicio de auditoría](src/main/java/com/biblioteca/app/servicios/AuditoriaService.java).

## Estructura

| Carpeta | Contenido |
| --- | --- |
| [Código Java](src/main/java/com/biblioteca/app) | Controladores MVC, entidades, repositorios, seguridad y servicios |
| [Plantillas](src/main/resources/templates) | Vistas Thymeleaf |
| [Pruebas](src/test/java/com/biblioteca/app) | Pruebas del catálogo, circulación y permisos |
| [Decisiones de arquitectura](adr) | Elecciones técnicas del proyecto |

## Autores

Julian Felipe Florez Suarez y Jaider Granados Rozo.

