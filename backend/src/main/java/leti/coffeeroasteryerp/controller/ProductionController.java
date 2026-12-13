package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.ProductionLot;
import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.service.ProductionService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/production")
public class ProductionController {
    private final ProductionService productionService;

    @Autowired
    public ProductionController(final ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping("/lots")
    public List<ProductionLot> getLots() {
        return productionService.getLots();
    }

    @GetMapping("/roasting-tasks")
    public List<RoastingTask> getRoastingTasks() {
        return productionService.getRoastingTasks();
    }

    @PostMapping("/roasting-tasks")
    public ResponseEntity<Map<String, Long>> createRoastingTask(@Valid @RequestBody final RoastingTask.Create request)
            throws BadRequestException {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", productionService.createRoastingTask(request)));
    }

    @PutMapping("/roasting-tasks/{id}/actual-mass")
    public ResponseEntity<Void> updateActualMass(@PathVariable("id") final long id,
                                                 @Valid @RequestBody final RoastingTask.ActualMass request)
            throws BadRequestException {
        productionService.updateActualMass(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/roasting-tasks/{id}/complete")
    public ResponseEntity<Void> completeRoastingTask(@PathVariable("id") final long id,
                                                     @Valid @RequestBody final RoastingTask.Complete request)
            throws BadRequestException {
        productionService.completeRoastingTask(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/packaging-tasks")
    public List<PackagingTask> getPackagingTasks() {
        return productionService.getPackagingTasks();
    }

    @GetMapping("/packaging-tasks/{id}")
    public PackagingTask.Details getPackagingTask(@PathVariable("id") final long id) {
        return productionService.getPackagingTask(id);
    }

    @PostMapping("/packaging-tasks")
    public ResponseEntity<Map<String, Long>> createPackagingTask(@Valid @RequestBody final PackagingTask.Create request)
            throws BadRequestException {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", productionService.createPackagingTask(request)));
    }

    @PostMapping("/packaging-tasks/{id}/complete")
    public ResponseEntity<Void> completePackagingTask(@PathVariable("id") final long id,
                                                       @Valid @RequestBody final PackagingTask.Complete request)
            throws BadRequestException {
        productionService.completePackagingTask(id, request);
        return ResponseEntity.noContent().build();
    }
}
