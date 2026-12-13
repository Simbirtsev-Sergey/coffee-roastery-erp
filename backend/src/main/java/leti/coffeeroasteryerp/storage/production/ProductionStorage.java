package leti.coffeeroasteryerp.storage.production;

import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.ProductionLot;
import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.model.Catalog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProductionStorage {
    List<ProductionLot> findLots();

    Optional<Catalog.Item> findRoastedItemForShare(long itemId);

    List<RoastingTask> findRoastingTasks();

    List<RoastingTask> findCompletedRoastingTasks();

    Optional<RoastingState> findRoastingTaskForUpdate(long id);

    Optional<BigDecimal> findRoastLossForShare(long roastDegreeId);

    long createRoastingTask(RoastingTask.Create request, BigDecimal lossPercent);

    void updateActualMass(long id, RoastingTask.ActualMass request);

    void addRoastingMovement(long id, long lotId, BigDecimal quantity);

    void completeRoastingTask(long id, long outputLotId);

    List<PackagingTask> findPackagingTasks();

    Optional<PackagingTask> findPackagingTask(long id);

    Optional<PackagingState> findPackagingTaskForUpdate(long id);

    Optional<Specification> findSpecificationForShare(long finishedItemId);

    long createPackagingTask(PackagingTask.Create request, long specificationId);

    List<PackagingTask.Requirement> findPackagingRequirements(long id);

    void addPackagingMovement(long id, long lotId, BigDecimal quantity);

    void completePackagingTask(long id, long outputLotId, long actualPacks);

    long createLot(long itemId, String lotNumber, LocalDate expiresOn, String origin);

    record RoastingState(long greenLotId, BigDecimal actualGreenKg, BigDecimal actualRoastedKg, String status) {}

    record PackagingState(long finishedItemId, String status) {}

    record Specification(long id, String coffeeUnit) {}
}
