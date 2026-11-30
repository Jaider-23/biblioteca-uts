package com.biblioteca.app.seguridad;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration public class SecurityConfig {
 @Bean public PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http)throws Exception{
  http.authorizeHttpRequests(auth->auth
   .requestMatchers("/","/login","/registro","/registro/**","/css/**","/js/**","/img/**","/images/**","/webjars/**").permitAll()
   .requestMatchers("/usuarios/**").hasRole("ADMINISTRADOR")
   .requestMatchers("/reservas","/reservas/**","/multas","/multas/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO")
   .requestMatchers("/informes","/informes/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","COORDINADOR")
   .requestMatchers("/auditoria","/auditoria/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","COORDINADOR")
   .requestMatchers(HttpMethod.GET,"/catalogo","/catalogo/disponibilidad").permitAll()
   .requestMatchers(HttpMethod.GET,"/recursos-digitales","/archivo").authenticated()
   .requestMatchers(HttpMethod.POST,"/catalogo/*/reservar","/mi-cuenta/**").authenticated()
   .requestMatchers(HttpMethod.GET,"/mi-cuenta").authenticated()
   .requestMatchers("/recursos-digitales/nuevo","/recursos-digitales/guardar").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","ENCARGADO_RECURSOS_DIGITALES")
   .requestMatchers("/recursos-digitales/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","ENCARGADO_RECURSOS_DIGITALES")
   .requestMatchers("/archivo/nuevo","/archivo/guardar").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","ARCHIVISTA")
   .requestMatchers("/archivo/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","ARCHIVISTA")
   .requestMatchers("/libros/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","CATALOGADOR")
   .requestMatchers("/ejemplares/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO")
   .requestMatchers("/prestamos/**").hasAnyRole("ADMINISTRADOR","BIBLIOTECARIO","AUXILIAR_PRESTAMOS")
   .anyRequest().authenticated())
   .formLogin(form->form.loginPage("/login").loginProcessingUrl("/login").usernameParameter("correo").passwordParameter("contrasena").defaultSuccessUrl("/home",false).failureUrl("/login?error").permitAll())
   .logout(logout->logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout").permitAll());
  return http.build();
 }
}
