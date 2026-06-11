package bo.edu.uagrm.backend.administracion.controller;

import bo.edu.uagrm.backend.administracion.service.AreaService;
import bo.edu.uagrm.backend.model.Area;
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
 * CU3 - Gestionar áreas.
 *
 * CRUD básico de áreas (término obligatorio del proyecto).
 */
@RestController
@RequestMapping("/api/admin/areas")
public class AreaController {

    private final AreaService areaService;

    public AreaController(AreaService areaService) {
        this.areaService = areaService;
    }

    @PostMapping
    public ResponseEntity<Area> crearArea(@Valid @RequestBody Area area) {
        Area creado = areaService.crear(area);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping
    public List<Area> listarAreas() {
        return areaService.listar();
    }

    @GetMapping("/{id}")
    public Area obtenerAreaPorId(@PathVariable String id) {
        return areaService.obtenerPorId(id);
    }

    @PutMapping("/{id}")
    public Area actualizarArea(@PathVariable String id, @Valid @RequestBody Area area) {
        return areaService.actualizar(id, area);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarArea(@PathVariable String id) {
        areaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

