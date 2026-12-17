package leti.coffeeroasteryerp.storage.production;

import leti.coffeeroasteryerp.dto.catalog.Item;
import leti.coffeeroasteryerp.dto.production.PackagingSpecificationReference;
import leti.coffeeroasteryerp.dto.production.PackagingState;
import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.ProductionLot;
import leti.coffeeroasteryerp.dto.production.RoastingState;
import leti.coffeeroasteryerp.dto.production.RoastingTask;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProductionStorage {
    List<ProductionLot> findLots();

    Optional<Item> findRoastedItemForShare(long itemId);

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

    Optional<PackagingSpecificationReference> findSpecificationForShare(long finishedItemId);

    long createPackagingTask(PackagingTask.Create request, long specificationId);

    List<PackagingTask.Requirement> findPackagingRequirements(long id);

    void addPackagingMovement(long id, long lotId, BigDecimal quantity);

    void completePackagingTask(long id, long outputLotId, long actualPacks);

    long createLot(long itemId, String lotNumber, LocalDate expiresOn, String origin);
}
