package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.catalog.PackagingSpecification;
import leti.coffeeroasteryerp.service.PackagingSpecificationService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalogs/packaging-specifications")
public class PackagingSpecificationController {
    private final PackagingSpecificationService service;

    @Autowired
    public PackagingSpecificationController(final PackagingSpecificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<PackagingSpecification> list() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@Valid @RequestBody final PackagingSpecification.Request request) throws BadRequestException {
        service.save(null, request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable("id") final long id, @Valid @RequestBody final PackagingSpecification.Request request)
            throws BadRequestException {
        service.save(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") final long id) {
        service.delete(id);
    }
}
