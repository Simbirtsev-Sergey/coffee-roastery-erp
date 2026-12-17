package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.PackagingSpecification;
import leti.coffeeroasteryerp.storage.packagingspecification.PackagingSpecificationStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class PackagingSpecificationService {
    private final PackagingSpecificationStorage storage;

    @Autowired
    public PackagingSpecificationService(final PackagingSpecificationStorage storage) {
        this.storage = storage;
    }

    public List<PackagingSpecification> findAll() {
        return storage.findAll();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = BadRequestException.class)
    public void save(final Long id, final PackagingSpecification.Request request) throws BadRequestException {
        storage.save(id, request);
        log.info("Сохранена спецификация фасовки: {}", id == null ? "новая запись" : "№" + id);
    }

    public void delete(final long id) {
        storage.delete(id);
        log.info("Удалена спецификация фасовки №{}", id);
    }
}
