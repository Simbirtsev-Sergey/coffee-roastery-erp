package leti.coffeeroasteryerp.storage.packagingspecification;

import leti.coffeeroasteryerp.dto.catalog.PackagingSpecification;
import org.apache.coyote.BadRequestException;

import java.util.List;

public interface PackagingSpecificationStorage {
    List<PackagingSpecification> findAll();

    void save(Long id, PackagingSpecification.Request request) throws BadRequestException;

    void delete(long id);
}
