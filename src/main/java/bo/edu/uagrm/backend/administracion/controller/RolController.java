package bo.edu.uagrm.backend.administracion.controller;

import bo.edu.uagrm.backend.administracion.service.RolService;
import bo.edu.uagrm.backend.model.Rol;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * CU2 - Gestionar roles.
 */
@RestController
@RequestMapping("/api/admin/roles")
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    @PostMapping
    public ResponseEntity<Rol> crearRol(@Valid @RequestBody Rol rol) {
        Rol creado = rolService.crear(rol);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping
    public List<Rol> listarRoles() {
        return rolService.listar();
    }

    @GetMapping("/{id}")
    public Rol obtenerRolPorId(@PathVariable String id) {
        return rolService.obtenerPorId(id);
    }

    @PutMapping("/{id}")
    public Rol actualizarRol(@PathVariable String id, @Valid @RequestBody Rol rol) {
        return rolService.actualizar(id, rol);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRol(@PathVariable String id) {
        rolService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

