package bo.edu.uagrm.backend.config;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.tramite.dto.TramiteCreateRequest;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import bo.edu.uagrm.backend.tramite.service.TramiteService;
import bo.edu.uagrm.backend.workflow.form.model.CampoFormularioDef;
import bo.edu.uagrm.backend.workflow.form.model.ColumnaMatrizFormularioDef;
import bo.edu.uagrm.backend.workflow.form.model.FormularioDef;
import bo.edu.uagrm.backend.workflow.form.model.TipoCampoFormulario;
import bo.edu.uagrm.backend.workflow.form.model.TipoColumnaMatrizFormulario;
import bo.edu.uagrm.backend.workflow.form.repository.FormularioDefRepository;
import bo.edu.uagrm.backend.workflow.dto.CambiarEstadoPoliticaRequest;
import bo.edu.uagrm.backend.workflow.dto.ConexionCreateRequest;
import bo.edu.uagrm.backend.workflow.dto.NodoCreateRequest;
import bo.edu.uagrm.backend.workflow.dto.PoliticaCreateRequest;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.SwimlaneDef;
import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;
import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.ConexionFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.service.PoliticaNegocioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Deja claro en logs qué base Mongo usa la app y, en desarrollo, crea datos mínimos en
 * <strong>workflow_db</strong> si faltan (roles ADMIN/CLIENTE/FUNCIONARIO, área general, usuario demo).
 * <p>
 * Los datos viejos en otras bases (p. ej. {@code prueba_workflow}) no se tocan: conviene borrarlos a mano en Compass si ya no sirven.
 */
@Component
@Order(Integer.MAX_VALUE)
public class WorkflowDbBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(WorkflowDbBootstrap.class);

    private static final String DEMO_CORREO = "admin@demo.com";
    private static final String DEMO_PASSWORD = "admin123";

    private static final String DEMO_CLIENTE_CORREO = "cliente@demo.com";
    private static final String DEMO_CLIENTE_PASSWORD = "cliente123";
    private static final String DEMO_RRHH_CORREO = "rrhh@demo.com";
    private static final String DEMO_RRHH_PASSWORD = "rrhh123";
    private static final String DEMO_GERENCIA_CORREO = "gerencia@demo.com";
    private static final String DEMO_GERENCIA_PASSWORD = "gerencia123";
    private static final String DEMO_ARCHIVO_CORREO = "archivo@demo.com";
    private static final String DEMO_ARCHIVO_PASSWORD = "archivo123";

    private static final String DEMO_POLITICA_NOMBRE = "Solicitud de licencia laboral";
    private static final String DEMO_POLITICA_NOMBRE_ANTERIOR = "Solicitud de permiso laboral";

    private final MongoTemplate mongoTemplate;
    private final Environment environment;
    private final RolRepository rolRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final PoliticaNegocioRepository politicaRepository;
    private final PoliticaNegocioService politicaService;
    private final NodoFlujoRepository nodoRepository;
    private final ConexionFlujoRepository conexionRepository;
    private final FormularioDefRepository formularioRepository;
    private final TramiteRepository tramiteRepository;
    private final TramiteService tramiteService;

    @Value("${app.workflow.bootstrap-datos:true}")
    private boolean bootstrapDatos;

    public WorkflowDbBootstrap(
            MongoTemplate mongoTemplate,
            Environment environment,
            RolRepository rolRepository,
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            PoliticaNegocioRepository politicaRepository,
            PoliticaNegocioService politicaService,
            NodoFlujoRepository nodoRepository,
            ConexionFlujoRepository conexionRepository,
            FormularioDefRepository formularioRepository,
            TramiteRepository tramiteRepository,
            TramiteService tramiteService
    ) {
        this.mongoTemplate = mongoTemplate;
        this.environment = environment;
        this.rolRepository = rolRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.politicaRepository = politicaRepository;
        this.politicaService = politicaService;
        this.nodoRepository = nodoRepository;
        this.conexionRepository = conexionRepository;
        this.formularioRepository = formularioRepository;
        this.tramiteRepository = tramiteRepository;
        this.tramiteService = tramiteService;
    }

    @Override
    public void run(ApplicationArguments args) {
        String db = mongoTemplate.getDb().getName();
        String uri = environment.getProperty("spring.mongodb.uri", environment.getProperty("spring.data.mongodb.uri", ""));
        log.info("MongoDB — base de datos en uso (MongoTemplate): \"{}\"", db);
        if (!uri.isBlank()) {
            log.info("MongoDB — spring.mongodb.uri / spring.data.mongodb.uri configurada: {}", uri);
        }
        if (!"workflow_db".equals(db)) {
            log.warn(
                    "Se esperaba la base \"workflow_db\". Base actual del MongoTemplate: \"{}\". Revisa spring.mongodb.uri (Spring Boot 4) y variables de entorno.",
                    db
            );
        }

        if (!bootstrapDatos) {
            log.info("Bootstrap de datos desactivado (app.workflow.bootstrap-datos=false).");
            return;
        }

        migrarEstadosPoliticaAntiguos();

        asegurarRolAdministrador();
        asegurarRol("CLIENTE", "Cliente externo");
        asegurarRol("FUNCIONARIO", "Funcionario interno");

        Area areaGeneral = areaRepository
                .findByNombre("Área general")
                .orElseGet(() -> areaRepository.save(new Area("Área general", "Área por defecto para demostración")));

        Rol rolAdmin = rolRepository
                .findByNombreIgnoreCase("ADMIN")
                .or(() -> rolRepository.findByNombreIgnoreCase("ADMINISTRADOR"))
                .orElseThrow(() -> new IllegalStateException(
                        "Rol de administrador no disponible tras el bootstrap (nombre ADMIN o ADMINISTRADOR)."
                ));

        if (!usuarioRepository.existsByCorreo(DEMO_CORREO)) {
            Usuario admin = new Usuario(
                    "Administrador demo",
                    DEMO_CORREO,
                    passwordEncoder.encode(DEMO_PASSWORD),
                    rolAdmin.getId(),
                    areaGeneral.getId()
            );
            usuarioRepository.save(admin);
            log.warn(
                    "Usuario demo creado en \"{}\": correo={} contraseña={} (cámbialo en producción).",
                    db,
                    DEMO_CORREO,
                    DEMO_PASSWORD
            );
        }

        // Datos demo completos para ver el flujo rápido (usuarios, política GUARDADO, trámite + tarea).
        try {
            Usuario admin = usuarioRepository.findByCorreo(DEMO_CORREO).orElse(null);
            if (admin == null) {
                log.warn("No se pudo ubicar el usuario admin demo ({}). Se omite seed de política/trámite.", DEMO_CORREO);
                return;
            }

            Usuario cliente = asegurarUsuarioDemo(
                    "Solicitante demo",
                    DEMO_CLIENTE_CORREO,
                    DEMO_CLIENTE_PASSWORD,
                    "CLIENTE",
                    areaRepository
                            .findByNombreIgnoreCase("Solicitante")
                            .orElseGet(() -> areaRepository.save(new Area("Solicitante", "Área para demostración (Solicitante)")))
                            .getId()
            );

            Area rrhh = areaRepository
                    .findByNombreIgnoreCase("Recursos Humanos")
                    .orElseGet(() -> areaRepository.save(new Area("Recursos Humanos", "Área para demostración (RRHH)")));

            Area gerencia = areaRepository
                    .findByNombreIgnoreCase("Gerencia")
                    .orElseGet(() -> areaRepository.save(new Area("Gerencia", "Área para demostración (Gerencia)")));

            Area archivo = areaRepository
                    .findByNombreIgnoreCase("Archivo")
                    .orElseGet(() -> areaRepository.save(new Area("Archivo", "Área para demostración (Archivo)")));

            Usuario funcionarioRrhh = asegurarUsuarioDemo(
                    "Funcionario RRHH demo",
                    DEMO_RRHH_CORREO,
                    DEMO_RRHH_PASSWORD,
                    "FUNCIONARIO",
                    rrhh.getId()
            );

            Usuario funcionarioGerencia = asegurarUsuarioDemo(
                    "Funcionario Gerencia demo",
                    DEMO_GERENCIA_CORREO,
                    DEMO_GERENCIA_PASSWORD,
                    "FUNCIONARIO",
                    gerencia.getId()
            );

            Usuario funcionarioArchivo = asegurarUsuarioDemo(
                    "Funcionario Archivo demo",
                    DEMO_ARCHIVO_CORREO,
                    DEMO_ARCHIVO_PASSWORD,
                    "FUNCIONARIO",
                    archivo.getId()
            );

            String politicaId = asegurarPoliticaDemo(
                    admin.getId(),
                    funcionarioRrhh.getId(),
                    funcionarioGerencia.getId(),
                    funcionarioArchivo.getId(),
                    rrhh.getId(),
                    gerencia.getId(),
                    archivo.getId()
            );
            asegurarTramiteDemo(politicaId, cliente.getId());
        } catch (Exception e) {
            log.warn("Falló el seed de datos demo completos (se continúa sin bloquear el arranque): {}", e.getMessage());
        }
    }

    /**
     * Crea el rol por defecto solo si no existe ningún administrador (ADMIN ni ADMINISTRADOR),
     * para no duplicar al renombrar el rol en CU2.
     */
    private void asegurarRolAdministrador() {
        boolean existe = rolRepository.findByNombreIgnoreCase("ADMIN").isPresent()
                || rolRepository.findByNombreIgnoreCase("ADMINISTRADOR").isPresent();
        if (!existe) {
            rolRepository.save(new Rol("ADMIN", "Administrador del sistema"));
            log.info("Rol creado: ADMIN");
        }
    }

    private void asegurarRol(String nombre, String descripcion) {
        if (rolRepository.findByNombreIgnoreCase(nombre).isEmpty()) {
            rolRepository.save(new Rol(nombre, descripcion));
            log.info("Rol creado: {}", nombre);
        }
    }

    private void migrarEstadosPoliticaAntiguos() {
        Query query = new Query(Criteria.where("estado").is("EDITAR"));
        Update update = new Update().set("estado", EstadoPoliticaNegocio.EDICION.name());
        long actualizados = mongoTemplate.updateMulti(query, update, "politicas_negocio").getModifiedCount();
        if (actualizados > 0) {
            log.info("Migración aplicada: {} política(s) cambiadas de EDITAR a EDICION.", actualizados);
        }
    }

    private Usuario asegurarUsuarioDemo(String nombre, String correo, String passwordPlano, String rolNombre, String areaId) {
        return usuarioRepository.findByCorreo(correo).orElseGet(() -> {
            Rol rol = rolRepository.findByNombreIgnoreCase(rolNombre)
                    .orElseThrow(() -> new IllegalStateException("Rol no encontrado para seed demo: " + rolNombre));
            Usuario u = new Usuario(nombre, correo, passwordEncoder.encode(passwordPlano), rol.getId(), areaId);
            Usuario saved = usuarioRepository.save(u);
            log.warn("Usuario demo creado: correo={} contraseña={} rol={}", correo, passwordPlano, rolNombre);
            return saved;
        });
    }

    /**
     * Crea una política demo válida y la deja en estado GUARDADO con un workflow simple:
     * INICIO -> DECISION -> (DEFAULT) ACTIVIDAD -> FIN, y DECISION -> (monto>=1000) FIN.
     *
     * Retorna el politicaId.
     */
    private String asegurarPoliticaDemo(
            String adminUsuarioId,
            String rrhhUsuarioId,
            String gerenciaUsuarioId,
            String archivoUsuarioId,
            String areaRrhhId,
            String areaGerenciaId,
            String areaArchivoId
    ) {
        var existente = politicaRepository.findByNombreIgnoreCase(DEMO_POLITICA_NOMBRE).orElse(null);
        if (existente == null) {
            existente = politicaRepository.findByNombreIgnoreCase(DEMO_POLITICA_NOMBRE_ANTERIOR).orElse(null);
        }
        if (existente != null) {
            existente.setNombre(DEMO_POLITICA_NOMBRE);
            existente.setDescripcion("Demo general y funcional para probar el sistema completo (flujo + formularios dinámicos).");
            aplicarSwimlanesDemo(existente);
            existente.touch();
            existente = politicaRepository.save(existente);

            // Limpia conexiones “raras” de demos anteriores (DEFAULT/monto) dentro de ESTA política.
            conexionRepository.findByPoliticaId(existente.getId()).stream()
                    .filter(c -> c.getCondicionEtiqueta() != null && (
                            c.getCondicionEtiqueta().toLowerCase().contains("default")
                                    || c.getCondicionEtiqueta().toLowerCase().contains("monto")
                    ))
                    .forEach(conexionRepository::delete);

            // Aseguramos formularios por actividad (se actualizan si cambia el spec).
            final String pid = existente.getId();
            var nodos = nodoRepository.findByPoliticaId(pid);
            nodos.stream()
                    .filter(n -> n.getTipo() == TipoNodoFlujo.ACTIVIDAD)
                    .forEach(n -> {
                        String nombreNodo = n.getNombre() == null ? "" : n.getNombre().toLowerCase();
                        if (nombreNodo.contains("registrar solicitud") || nombreNodo.contains("revisar solicitud")) {
                            n.setResponsableUsuarioId(rrhhUsuarioId);
                        } else if (nombreNodo.contains("aprobar")) {
                            n.setResponsableUsuarioId(gerenciaUsuarioId);
                        } else if (nombreNodo.contains("archivo")) {
                            n.setResponsableUsuarioId(archivoUsuarioId);
                        }
                        nodoRepository.save(n);
                    });
            nodos.stream()
                    .filter(n -> n.getTipo() == TipoNodoFlujo.ACTIVIDAD)
                    .forEach(n -> asegurarFormulariosDemoPorActividad(pid, n.getId(), n.getNombre()));

            if (existente.getEstado() != EstadoPoliticaNegocio.GUARDADO) {
                politicaService.cambiarEstado(pid, new CambiarEstadoPoliticaRequest(EstadoPoliticaNegocio.GUARDADO, adminUsuarioId));
            }
            return pid;
        }

        var creada = politicaService.crear(new PoliticaCreateRequest(
                DEMO_POLITICA_NOMBRE,
                "Demo general y funcional para probar el sistema completo (flujo + formularios dinámicos).",
                adminUsuarioId
        ));

        String politicaId = creada.id();

        // Carriles del diagrama
        politicaRepository.findById(politicaId).ifPresent(p -> {
            aplicarSwimlanesDemo(p);
            p.touch();
            politicaRepository.save(p);
        });

        var nInicio = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.INICIO,
                "Inicio",
                "Inicio del trámite",
                null,
                70.0,
                70.0,
                "lane-solicitante",
                null
        ));

        var nRegistro = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.ACTIVIDAD,
                "Registrar solicitud",
                "El solicitante registra los datos principales de la licencia laboral.",
                rrhhUsuarioId,
                40.0,
                150.0,
                "lane-solicitante",
                null
        ));

        var nRevisionRrhh = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.ACTIVIDAD,
                "Revisar solicitud",
                "RRHH revisa que la solicitud tenga datos completos y requisitos mínimos.",
                rrhhUsuarioId,
                40.0,
                220.0,
                "lane-rrhh",
                areaRrhhId
        ));

        var nDecisionDocs = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.DECISION,
                "¿Documentación completa?",
                "Si falta documentación, solicitar corrección; si está completa, pasa a gerencia.",
                null,
                240.0,
                220.0,
                "lane-rrhh",
                null
        ));

        var nGerencia = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.ACTIVIDAD,
                "Aprobar solicitud",
                "Gerencia revisa la solicitud y define si se aprueba, rechaza u observa.",
                gerenciaUsuarioId,
                40.0,
                220.0,
                "lane-gerencia",
                areaGerenciaId
        ));

        var nArchivo = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.ACTIVIDAD,
                "Registrar archivo",
                "Archivo registra el respaldo final del trámite.",
                archivoUsuarioId,
                40.0,
                220.0,
                "lane-archivo",
                areaArchivoId
        ));

        var nFin = politicaService.agregarNodo(politicaId, new NodoCreateRequest(
                TipoNodoFlujo.FIN,
                "Fin",
                "Fin del trámite",
                null,
                70.0,
                320.0,
                "lane-archivo",
                null
        ));

        // Formularios demo por actividad.
        asegurarFormulariosDemoPorActividad(politicaId, nRegistro.id(), nRegistro.nombre());
        asegurarFormulariosDemoPorActividad(politicaId, nRevisionRrhh.id(), nRevisionRrhh.nombre());
        asegurarFormulariosDemoPorActividad(politicaId, nGerencia.id(), nGerencia.nombre());
        asegurarFormulariosDemoPorActividad(politicaId, nArchivo.id(), nArchivo.nombre());

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nInicio.id(),
                nRegistro.id(),
                TipoConexionFlujo.SECUENCIAL,
                null
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nRegistro.id(),
                nRevisionRrhh.id(),
                TipoConexionFlujo.SECUENCIAL,
                null
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nRevisionRrhh.id(),
                nDecisionDocs.id(),
                TipoConexionFlujo.SECUENCIAL,
                null
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nDecisionDocs.id(),
                nGerencia.id(),
                TipoConexionFlujo.CONDICIONAL,
                "SI"
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nDecisionDocs.id(),
                nRegistro.id(),
                TipoConexionFlujo.CONDICIONAL,
                "NO"
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nGerencia.id(),
                nArchivo.id(),
                TipoConexionFlujo.SECUENCIAL,
                null
        ));

        politicaService.agregarConexion(politicaId, new ConexionCreateRequest(
                nArchivo.id(),
                nFin.id(),
                TipoConexionFlujo.SECUENCIAL,
                null
        ));

        politicaService.cambiarEstado(politicaId, new CambiarEstadoPoliticaRequest(EstadoPoliticaNegocio.GUARDADO, adminUsuarioId));
        log.info("Política demo creada y guardada: {} ({})", DEMO_POLITICA_NOMBRE, politicaId);
        return politicaId;
    }

    private void asegurarFormulariosDemoPorActividad(String politicaId, String nodoActividadId, String nombreNodo) {
        if (nombreNodo == null) return;
        String n = nombreNodo.toLowerCase();
        if (n.contains("registrar")) {
            asegurarFormularioRegistro(politicaId, nodoActividadId);
        } else if (n.contains("revisar") || n.contains("rrhh") || n.contains("revisión") || n.contains("revision")) {
            asegurarFormularioRevisionRrhh(politicaId, nodoActividadId);
        } else if (n.contains("aprobar") || n.contains("gerencia") || n.contains("aprobación") || n.contains("aprobacion")) {
            asegurarFormularioGerencia(politicaId, nodoActividadId);
        } else if (n.contains("archivo")) {
            asegurarFormularioArchivo(politicaId, nodoActividadId);
        }
    }

    private void asegurarFormularioRegistro(String politicaId, String nodoId) {
        var existente = formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId).orElse(null);

        var nombre = new CampoFormularioDef("nombre_completo", "Nombre completo", TipoCampoFormulario.TEXTO, true, List.of());
        var correo = new CampoFormularioDef("correo", "Correo electrónico", TipoCampoFormulario.CORREO, true, List.of());
        var telefono = new CampoFormularioDef("telefono", "Teléfono", TipoCampoFormulario.TELEFONO, false, List.of());
        var cargo = new CampoFormularioDef("cargo", "Cargo", TipoCampoFormulario.TEXTO, true, List.of());
        var fechaIni = new CampoFormularioDef("fecha_inicio", "Fecha de inicio de licencia", TipoCampoFormulario.FECHA, true, List.of());
        var fechaRet = new CampoFormularioDef("fecha_retorno", "Fecha de retorno", TipoCampoFormulario.FECHA, true, List.of());
        var motivo = new CampoFormularioDef("motivo", "Motivo de la licencia", TipoCampoFormulario.TEXTO_LARGO, true, List.of());

        var respaldo = new CampoFormularioDef("documento_respaldo", "Documento de respaldo", TipoCampoFormulario.ARCHIVO, false, List.of());
        respaldo.setMultiple(false);

        List<CampoFormularioDef> campos = List.of(nombre, correo, telefono, cargo, fechaIni, fechaRet, motivo, respaldo);
        if (existente != null) {
            existente.setTitulo("Formulario de solicitud de licencia");
            existente.setCampos(campos);
            existente.touch();
            formularioRepository.save(existente);
        } else {
            formularioRepository.save(new FormularioDef(politicaId, nodoId, "Formulario de solicitud de licencia", campos));
        }
        log.info("Formulario demo upsert: Formulario de solicitud de licencia (politicaId={} nodoId={})", politicaId, nodoId);
    }

    private void asegurarFormularioRevisionRrhh(String politicaId, String nodoId) {
        var existente = formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId).orElse(null);
        var completos = new CampoFormularioDef("datos_completos", "Datos completos", TipoCampoFormulario.CHECKBOX, true, List.of());
        var tipo = new CampoFormularioDef("tipo_licencia", "Tipo de licencia", TipoCampoFormulario.SELECT, true,
                List.of("Salud", "Personal", "Familiar", "Académica", "Otro"));
        var obs = new CampoFormularioDef("observacion", "Observación de RRHH", TipoCampoFormulario.TEXTO_LARGO, false, List.of());

        var matriz = new CampoFormularioDef("matriz_requisitos", "Matriz de requisitos", TipoCampoFormulario.MATRIZ, true, List.of());
        matriz.setColumnas(List.of(
                new ColumnaMatrizFormularioDef("requisito", "Requisito", TipoColumnaMatrizFormulario.TEXTO, true, List.of()),
                new ColumnaMatrizFormularioDef("cumple", "Cumple", TipoColumnaMatrizFormulario.BOOLEAN, true, List.of()),
                new ColumnaMatrizFormularioDef("observacion", "Observación", TipoColumnaMatrizFormulario.TEXTO, false, List.of())
        ));
        matriz.setFilasIniciales(List.of(
                Map.of("requisito", "Documento de respaldo", "cumple", false, "observacion", ""),
                Map.of("requisito", "Fechas correctas", "cumple", false, "observacion", ""),
                Map.of("requisito", "Motivo justificado", "cumple", false, "observacion", "")
        ));

        List<CampoFormularioDef> campos = List.of(completos, tipo, obs, matriz);
        if (existente != null) {
            existente.setTitulo("Formulario de revisión de RRHH");
            existente.setCampos(campos);
            existente.touch();
            formularioRepository.save(existente);
        } else {
            formularioRepository.save(new FormularioDef(politicaId, nodoId, "Formulario de revisión de RRHH", campos));
        }
        log.info("Formulario demo upsert: Formulario de revisión de RRHH (politicaId={} nodoId={})", politicaId, nodoId);
    }

    private void asegurarFormularioGerencia(String politicaId, String nodoId) {
        var existente = formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId).orElse(null);
        var resultado = new CampoFormularioDef("resultado", "Resultado", TipoCampoFormulario.SELECT, true, List.of("Aprobado", "Rechazado", "Observado"));
        var comentario = new CampoFormularioDef("comentario_gerencia", "Comentario de Gerencia", TipoCampoFormulario.TEXTO_LARGO, true, List.of());
        var fecha = new CampoFormularioDef("fecha_decision", "Fecha de decisión", TipoCampoFormulario.FECHA, true, List.of());
        List<CampoFormularioDef> campos = List.of(resultado, comentario, fecha);
        if (existente != null) {
            existente.setTitulo("Formulario de decisión de Gerencia");
            existente.setCampos(campos);
            existente.touch();
            formularioRepository.save(existente);
        } else {
            formularioRepository.save(new FormularioDef(politicaId, nodoId, "Formulario de decisión de Gerencia", campos));
        }
        log.info("Formulario demo upsert: Formulario de decisión de Gerencia (politicaId={} nodoId={})", politicaId, nodoId);
    }

    private void asegurarFormularioArchivo(String politicaId, String nodoId) {
        var existente = formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId).orElse(null);
        var codigo = new CampoFormularioDef("codigo_archivo", "Código de archivo", TipoCampoFormulario.TEXTO, true, List.of());
        var responsable = new CampoFormularioDef("responsable_archivo", "Responsable de archivo", TipoCampoFormulario.TEXTO, true, List.of());

        var matriz = new CampoFormularioDef("matriz_documental", "Matriz documental", TipoCampoFormulario.MATRIZ, true, List.of());
        matriz.setColumnas(List.of(
                new ColumnaMatrizFormularioDef("documento", "Documento", TipoColumnaMatrizFormulario.TEXTO, true, List.of()),
                new ColumnaMatrizFormularioDef("obligatorio", "Obligatorio", TipoColumnaMatrizFormulario.BOOLEAN, true, List.of()),
                new ColumnaMatrizFormularioDef("adjuntado", "Adjuntado", TipoColumnaMatrizFormulario.BOOLEAN, true, List.of()),
                new ColumnaMatrizFormularioDef("observacion", "Observación", TipoColumnaMatrizFormulario.TEXTO, false, List.of())
        ));
        matriz.setFilasIniciales(List.of(
                Map.of("documento", "Solicitud inicial", "obligatorio", true, "adjuntado", false, "observacion", ""),
                Map.of("documento", "Revisión RRHH", "obligatorio", true, "adjuntado", false, "observacion", ""),
                Map.of("documento", "Decisión Gerencia", "obligatorio", true, "adjuntado", false, "observacion", "")
        ));

        List<CampoFormularioDef> campos = List.of(codigo, responsable, matriz);
        if (existente != null) {
            existente.setTitulo("Formulario de archivo documental");
            existente.setCampos(campos);
            existente.touch();
            formularioRepository.save(existente);
        } else {
            formularioRepository.save(new FormularioDef(politicaId, nodoId, "Formulario de archivo documental", campos));
        }
        log.info("Formulario demo upsert: Formulario de archivo documental (politicaId={} nodoId={})", politicaId, nodoId);
    }

    private void aplicarSwimlanesDemo(bo.edu.uagrm.backend.workflow.model.PoliticaNegocio p) {
        List<SwimlaneDef> lanes = List.of(
                lane("lane-solicitante", "Solicitante", 0, "#eef2ff"),
                lane("lane-rrhh", "Recursos Humanos", 1, "#ecfeff"),
                lane("lane-gerencia", "Gerencia", 2, "#fef3c7"),
                lane("lane-archivo", "Archivo", 3, "#dcfce7")
        );
        p.setSwimlanes(lanes);
    }

    private SwimlaneDef lane(String id, String nombre, int orden, String color) {
        SwimlaneDef l = new SwimlaneDef(id, nombre, orden);
        l.setColor(color);
        l.setActivo(true);
        return l;
    }

    private void asegurarTramiteDemo(String politicaId, String clienteId) {
        boolean yaExiste = tramiteRepository.findByClienteId(clienteId).stream()
                .anyMatch(t -> politicaId.equals(t.getPoliticaId()) && t.getObservacionGeneral() != null && t.getObservacionGeneral().contains("[DEMO]"));
        if (yaExiste) {
            return;
        }

        var creado = tramiteService.crearTramite(new TramiteCreateRequest(
                politicaId,
                clienteId,
                "[DEMO] Trámite de prueba para ver el flujo y generar tareas automáticamente."
        ));
        log.info("Trámite demo creado: tramiteId={} politicaId={} clienteId={}", creado.id(), politicaId, clienteId);
    }
}
