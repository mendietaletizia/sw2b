package bo.edu.uagrm.backend.documental.controller;

import bo.edu.uagrm.backend.documental.dto.StorageStatusResponse;
import bo.edu.uagrm.backend.documental.service.StorageStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StorageStatusController {

    private final StorageStatusService storageStatusService;

    public StorageStatusController(StorageStatusService storageStatusService) {
        this.storageStatusService = storageStatusService;
    }

    @GetMapping("/api/storage/status")
    public StorageStatusResponse status() {
        return storageStatusService.getStatus();
    }
}
