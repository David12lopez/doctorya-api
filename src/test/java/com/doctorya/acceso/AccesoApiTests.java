package com.doctorya.acceso;

import com.doctorya.entities.acceso.Permiso;
import com.doctorya.entities.acceso.Rol;
import com.doctorya.repositories.acceso.IAccesoMedicoRepository;
import com.doctorya.repositories.acceso.IAuditoriaPermisosRepository;
import com.doctorya.repositories.acceso.IPermisoRepository;
import com.doctorya.repositories.acceso.IRolRepository;
import com.doctorya.entities.Medico;
import com.doctorya.entities.PaisTelefono;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPaisTelefonoRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AccesoApiTests {

    private static final int ADMINISTRADOR = 1;
    private static final int MEDICO = 2;
    private static final int RECEPCION = 3;
    private static final String ENCABEZADO = "X-Administrador-Id";

    @Autowired private MockMvc mvc;
    @Autowired private IMedicoRepository medicos;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IPaisTelefonoRepository paises;
    @Autowired private IRolRepository roles;
    @Autowired private IPermisoRepository permisos;
    @Autowired private IAccesoMedicoRepository accesos;
    @Autowired private IAuditoriaPermisosRepository auditoria;

    private final List<Long> medicosCreados = new ArrayList<>();
    private int contador = 0;

    @BeforeEach
    void prepararCatalogos() {
        accesos.deleteAll();
        auditoria.deleteAll();

        TipoDocumento tipo = new TipoDocumento();
        tipo.setId(1);
        tipo.setNombre("Cédula de ciudadanía");
        tipo.setSigla("CC");
        tipos.save(tipo);
        PaisTelefono pais = new PaisTelefono();
        pais.setId(1);
        pais.setNombre("Colombia");
        pais.setIndicativoPais("+57");
        paises.save(pais);

        Permiso gestionar = permiso(12, "PERMISO_GESTIONAR");
        Permiso agendar = permiso(6, "CITA_AGENDAR");
        Permiso agenda = permiso(7, "AGENDA_VER");
        Permiso infoMedica = permiso(10, "INFO_MEDICA_VER");
        rol(ADMINISTRADOR, "ADMINISTRADOR", Set.of(gestionar, agendar, agenda));
        rol(MEDICO, "MEDICO", Set.of(infoMedica, agenda));
        rol(RECEPCION, "RECEPCION", Set.of(agendar, agenda));
    }

    @AfterEach
    void limpiar() {
        accesos.deleteAll();
        auditoria.deleteAll();
        medicos.deleteAllById(medicosCreados);
        medicosCreados.clear();
    }

    private Permiso permiso(int id, String codigo) {
        Permiso p = new Permiso();
        p.setId(id);
        p.setCodigo(codigo);
        p.setDescripcion(codigo);
        return permisos.save(p);
    }

    private void rol(int id, String nombre, Set<Permiso> permisosDelRol) {
        Rol r = new Rol();
        r.setId(id);
        r.setNombre(nombre);
        r.setDescripcion(nombre);
        r.getPermisos().addAll(permisosDelRol);
        roles.save(r);
    }

    private Long crearMedico() {
        contador++;
        Medico m = new Medico();
        m.setNombres("Laura");
        m.setApellidos("Gómez");
        m.setTipoDocumento(tipos.findById(1).orElseThrow());
        m.setNumeroDocumento("ACC" + System.nanoTime() + contador);
        m.setCorreo("laura@example.com");
        m.setPaisTelefono(paises.findById(1).orElseThrow());
        m.setTelefono("3001234567");
        m.setRegistroMedico("ACC-" + System.nanoTime() + "-" + contador);
        Long id = medicos.save(m).getId();
        medicosCreados.add(id);
        return id;
    }

    private ResultActions asignarRol(Long medicoId, int rolId, Long administradorId) throws Exception {
        var peticion = put("/api/medicos/" + medicoId + "/rol")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rolId\":" + rolId + "}");
        if (administradorId != null) {
            peticion.header(ENCABEZADO, administradorId);
        }
        return mvc.perform(peticion);
    }

    private ResultActions cambiarAcceso(Long medicoId, boolean activo, Long administradorId) throws Exception {
        var peticion = patch("/api/medicos/" + medicoId + "/acceso")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":" + activo + "}");
        if (administradorId != null) {
            peticion.header(ENCABEZADO, administradorId);
        }
        return mvc.perform(peticion);
    }

    // Deja a un profesional como administrador (el primero no necesita identificarse).
    private Long crearAdministrador() throws Exception {
        Long id = crearMedico();
        asignarRol(id, ADMINISTRADOR, null).andExpect(status().isOk());
        return id;
    }

    @Test
    void primerAdministradorSeAsignaSinEncabezado() throws Exception {
        Long admin = crearMedico();

        asignarRol(admin, ADMINISTRADOR, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Permisos actualizados"));

        mvc.perform(get("/api/medicos/" + admin + "/acceso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.permisos", hasItem("PERMISO_GESTIONAR")));
        mvc.perform(get("/api/auditoria/permisos").param("medicoId", admin.toString()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].administradorId").value(nullValue()))
                .andExpect(jsonPath("$[0].tipoCambio").value("ROL"))
                .andExpect(jsonPath("$[0].valorAnterior").value(nullValue()))
                .andExpect(jsonPath("$[0].valorNuevo").value("ADMINISTRADOR"));
    }

    @Test
    void sinAdministradoresSoloSePuedeAsignarElPrimero() throws Exception {
        Long medico = crearMedico();

        asignarRol(medico, MEDICO, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Se requiere el identificador del administrador"));
    }

    @Test
    void despuesDelPrimerAdministradorSeExigeUnAdministradorActivo() throws Exception {
        Long admin = crearAdministrador();
        Long otro = crearMedico();

        asignarRol(otro, MEDICO, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Se requiere el identificador del administrador"));

        asignarRol(otro, MEDICO, admin).andExpect(status().isOk());

        // Un profesional sin rol de administrador no puede cambiar permisos.
        asignarRol(otro, RECEPCION, otro)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo un administrador activo puede gestionar permisos"));
    }

    @Test
    void cambiarElRolActualizaPermisosYDejaHistorial() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());
        asignarRol(medico, RECEPCION, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Permisos actualizados"));

        mvc.perform(get("/api/medicos/" + medico + "/acceso"))
                .andExpect(jsonPath("$.rol").value("RECEPCION"))
                .andExpect(jsonPath("$.permisos", hasItem("CITA_AGENDAR")))
                .andExpect(jsonPath("$.permisos", not(hasItem("INFO_MEDICA_VER"))));

        mvc.perform(get("/api/auditoria/permisos").param("medicoId", medico.toString()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].administradorId").value(admin))
                .andExpect(jsonPath("$[0].valorAnterior").value("MEDICO"))
                .andExpect(jsonPath("$[0].valorNuevo").value("RECEPCION"))
                .andExpect(jsonPath("$[0].fecha").exists());
    }

    @Test
    void repetirElMismoRolNoGeneraHistorial() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());

        mvc.perform(get("/api/auditoria/permisos").param("medicoId", medico.toString()))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void desactivarElAccesoVaciaLosPermisosYSePuedeReactivar() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());

        cambiarAcceso(medico, false, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Acceso desactivado"));
        mvc.perform(get("/api/medicos/" + medico + "/acceso"))
                .andExpect(jsonPath("$.rol").value("MEDICO"))
                .andExpect(jsonPath("$.activo").value(false))
                .andExpect(jsonPath("$.permisos", empty()));

        cambiarAcceso(medico, true, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Acceso activado"));
        mvc.perform(get("/api/medicos/" + medico + "/acceso"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.permisos", hasItem("INFO_MEDICA_VER")));

        mvc.perform(get("/api/auditoria/permisos").param("medicoId", medico.toString()))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].tipoCambio").value("ACCESO"))
                .andExpect(jsonPath("$[0].valorNuevo").value("ACTIVO"));
    }

    @Test
    void noSePuedeDejarLaPlataformaSinAdministradorActivo() throws Exception {
        Long admin = crearAdministrador();

        cambiarAcceso(admin, false, admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Debe existir al menos un administrador activo"));
        asignarRol(admin, MEDICO, admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Debe existir al menos un administrador activo"));

        // Con otro administrador activo, el primero ya puede desactivarse.
        Long segundo = crearMedico();
        asignarRol(segundo, ADMINISTRADOR, admin).andExpect(status().isOk());
        cambiarAcceso(admin, false, segundo).andExpect(status().isOk());
    }

    @Test
    void cambiarElAccesoExigeUnRolAsignado() throws Exception {
        Long admin = crearAdministrador();
        Long sinRol = crearMedico();

        cambiarAcceso(sinRol, false, admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El profesional no tiene un rol asignado"));
        mvc.perform(get("/api/medicos/" + sinRol + "/acceso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value(nullValue()))
                .andExpect(jsonPath("$.activo").value(false))
                .andExpect(jsonPath("$.permisos", empty()));
    }

    @Test
    void rechazaMedicosRolesYDatosInexistentesOInvalidos() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();

        mvc.perform(get("/api/medicos/999999/acceso"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
        asignarRol(999999L, MEDICO, admin).andExpect(status().isNotFound());
        asignarRol(medico, 99, admin)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Rol no encontrado"));
        mvc.perform(put("/api/medicos/" + medico + "/rol").header(ENCABEZADO, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El rol es obligatorio"));
        mvc.perform(patch("/api/medicos/" + medico + "/acceso").header(ENCABEZADO, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/medicos/abc/acceso")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/medicos/0/acceso")).andExpect(status().isBadRequest());
    }

    @Test
    void laAuditoriaSeFiltraPorFechas() throws Exception {
        Long admin = crearAdministrador();
        String hoy = LocalDate.now().toString();
        String manana = LocalDate.now().plusDays(1).toString();

        mvc.perform(get("/api/auditoria/permisos").param("desde", hoy).param("hasta", hoy))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].medicoId").value(admin));
        mvc.perform(get("/api/auditoria/permisos").param("desde", manana))
                .andExpect(jsonPath("$", empty()));
        mvc.perform(get("/api/auditoria/permisos").param("medicoId", "999999"))
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void consultaRolesYPermisosDelCatalogo() throws Exception {
        mvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nombre").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$[0].permisos", hasItem("PERMISO_GESTIONAR")));
        mvc.perform(get("/api/permisos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].codigo", is("CITA_AGENDAR")));
    }

    // HU12 / T-61: pruebas de proteccion de la informacion.

    @Test
    void dosDesactivacionesSimultaneasNoDejanLaPlataformaSinAdministrador() throws Exception {
        for (int intento = 0; intento < 5; intento++) {
            accesos.deleteAll();
            auditoria.deleteAll();
            Long a = crearAdministrador();
            Long b = crearMedico();
            asignarRol(b, ADMINISTRADOR, a).andExpect(status().isOk());

            var salida = java.util.concurrent.Executors.newFixedThreadPool(2);
            var arranque = new java.util.concurrent.CountDownLatch(1);
            var primera = salida.submit(() -> {
                arranque.await();
                return cambiarAcceso(a, false, b).andReturn().getResponse().getStatus();
            });
            var segunda = salida.submit(() -> {
                arranque.await();
                return cambiarAcceso(b, false, a).andReturn().getResponse().getStatus();
            });
            arranque.countDown();
            int estadoPrimera = primera.get();
            int estadoSegunda = segunda.get();
            salida.shutdown();

            long activos = accesos.countByRol_NombreAndActivoTrue("ADMINISTRADOR");
            org.junit.jupiter.api.Assertions.assertTrue(activos >= 1,
                    "Quedaron " + activos + " administradores activos (respuestas " + estadoPrimera
                            + " y " + estadoSegunda + ")");
        }
    }

    @Test
    void laAuditoriaNoSePuedeModificarPorLaApi() throws Exception {
        for (var peticion : List.of(
                MockMvcRequestBuilders.put("/api/auditoria/permisos"),
                MockMvcRequestBuilders.delete("/api/auditoria/permisos"),
                MockMvcRequestBuilders.post("/api/auditoria/permisos"),
                MockMvcRequestBuilders.patch("/api/auditoria/permisos"))) {
            mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isMethodNotAllowed());
        }
    }

    @Test
    void losIntentosRechazadosNoDejanRastroNiCambianDatos() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());
        long registros = auditoria.count();

        asignarRol(medico, RECEPCION, medico).andExpect(status().isForbidden());
        asignarRol(medico, RECEPCION, 999999L).andExpect(status().isForbidden());
        asignarRol(medico, RECEPCION, null).andExpect(status().isBadRequest());
        asignarRol(medico, 99, admin).andExpect(status().isNotFound());
        cambiarAcceso(medico, false, medico).andExpect(status().isForbidden());
        cambiarAcceso(admin, false, admin).andExpect(status().isConflict());

        org.junit.jupiter.api.Assertions.assertEquals(registros, auditoria.count());
        mvc.perform(get("/api/medicos/" + medico + "/acceso"))
                .andExpect(jsonPath("$.rol").value("MEDICO"))
                .andExpect(jsonPath("$.activo").value(true));
        mvc.perform(get("/api/medicos/" + admin + "/acceso"))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void losIdentificadoresMaliciososNoProvocanErroresDelServidor() throws Exception {
        for (String id : List.of("1'%20OR%20'1'='1", "-1", "0", "99999999999999999999", "abc",
                "1;DROP%20TABLE%20medicos")) {
            int estado = mvc.perform(get("/api/medicos/" + id + "/acceso")).andReturn().getResponse().getStatus();
            org.junit.jupiter.api.Assertions.assertTrue(estado >= 200 && estado < 500,
                    "El identificador '" + id + "' produjo el estado " + estado);
        }
    }

    @Test
    void losCuerposInvalidosSeRechazanSinExponerDetallesInternos() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        for (String cuerpo : List.of("", "{", "[]", "{\"rolId\":\"x\"}", "{\"rolId\":null}", "{\"rolId\":-3}")) {
            String respuesta = mvc.perform(put("/api/medicos/" + medico + "/rol").header(ENCABEZADO, admin)
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isBadRequest())
                    .andReturn().getResponse().getContentAsString();
            org.junit.jupiter.api.Assertions.assertFalse(
                    respuesta.matches("(?is).*(exception|sql|org[.]springframework|jdbc|at com[.]).*"),
                    "La respuesta expone detalles internos: " + respuesta);
        }
    }

    @Test
    void alBorrarUnMedicoSeConservaElHistorialDeAuditoria() throws Exception {
        Long admin = crearAdministrador();
        Long medico = crearMedico();
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());
        long registros = auditoria.count();

        medicos.deleteById(medico);
        medicosCreados.remove(medico);

        // La eliminacion en cascada del acceso la define la migracion de MySQL (verificada a mano);
        // aqui se comprueba que borrar al profesional nunca toca la auditoria.
        org.junit.jupiter.api.Assertions.assertEquals(registros, auditoria.count());
    }

    // HU12: un medico dado de baja (activo = false) no puede administrar ni cuenta como administrador.

    private void darDeBaja(Long medicoId) {
        Medico m = medicos.findById(medicoId).orElseThrow();
        m.setActivo(false);
        medicos.saveAndFlush(m);
    }

    @Test
    void unAdministradorDadoDeBajaComoMedicoNoPuedeGestionarPermisos() throws Exception {
        Long admin = crearAdministrador();
        Long otro = crearMedico();
        asignarRol(otro, ADMINISTRADOR, admin).andExpect(status().isOk());
        Long medico = crearMedico();
        darDeBaja(otro);

        asignarRol(medico, MEDICO, otro)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo un administrador activo puede gestionar permisos"));
        cambiarAcceso(medico, true, otro).andExpect(status().isForbidden());
        asignarRol(medico, MEDICO, admin).andExpect(status().isOk());
    }

    @Test
    void unAdministradorDadoDeBajaNoCuentaParaLaReglaDelUltimoAdministrador() throws Exception {
        Long admin = crearAdministrador();
        Long otro = crearMedico();
        asignarRol(otro, ADMINISTRADOR, admin).andExpect(status().isOk());
        darDeBaja(otro);

        cambiarAcceso(admin, false, admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Debe existir al menos un administrador activo"));
        asignarRol(admin, MEDICO, admin).andExpect(status().isConflict());
    }

    @Test
    void sinAdministradoresVigentesSePuedeArrancarUnoNuevoSinEncabezado() throws Exception {
        Long admin = crearAdministrador();
        darDeBaja(admin);
        Long nuevo = crearMedico();

        asignarRol(nuevo, ADMINISTRADOR, null).andExpect(status().isOk());
        asignarRol(crearMedico(), MEDICO, nuevo).andExpect(status().isOk());
    }

    @Test
    void desactivarUnAdministradorDadoDeBajaEsPosibleHabiendoOtroVigente() throws Exception {
        Long admin = crearAdministrador();
        Long otro = crearMedico();
        asignarRol(otro, ADMINISTRADOR, admin).andExpect(status().isOk());
        darDeBaja(otro);

        cambiarAcceso(otro, false, admin).andExpect(status().isOk());
    }
}
