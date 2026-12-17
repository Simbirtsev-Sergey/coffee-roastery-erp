package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.Catalog.ItemCategory;
import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.ProductionLot;
import leti.coffeeroasteryerp.dto.production.RoastingState;
import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseLot;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.production.ProductionStorage;
import leti.coffeeroasteryerp.storage.warehouseoperation.WarehouseOperationStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static leti.coffeeroasteryerp.enums.StockLocation.PRODUCTION;

@Slf4j
@Service
public class ProductionService {
    private static final Set<String> KILOGRAM_UNITS = Set.of("кг", "кг.", "kg", "килограмм", "килограммы", "килограммов");

    private final ProductionStorage productionStorage;
    private final WarehouseOperationStorage stock;

    @Autowired
    public ProductionService(final ProductionStorage productionStorage, final WarehouseOperationStorage stock) {
        this.productionStorage = productionStorage;
        this.stock = stock;
    }

    public List<ProductionLot> getLots() {
        return productionStorage.findLots();
    }

    public List<RoastingTask> getRoastingTasks() {
        return productionStorage.findRoastingTasks();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public long createRoastingTask(final RoastingTask.Create request) throws BadRequestException {
        var lot = lockLot(request.greenLotId());
        if (lot.category() != ItemCategory.GREEN_COFFEE ||
                stock.findBalance(request.greenLotId(), PRODUCTION).physical().signum() <= 0) {
            throw new BadRequestException("Выберите партию зелёного кофе в производстве");
        }
        requireKilograms(lot.unit());
        BigDecimal lossPercent = productionStorage.findRoastLossForShare(request.roastDegreeId())
                .orElseThrow(() -> new NotFoundException("Степень обжарки не найдена"));
        long id = productionStorage.createRoastingTask(request, lossPercent);
        log.info("Создано задание на обжарку №{}, партия зелёного кофе №{}", id, request.greenLotId());
        return id;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateActualMass(final long id, final RoastingTask.ActualMass request) throws BadRequestException {
        var task = lockRoastingTask(id);
        requireCreated(task.status());
        if (request.actualRoastedKg() != null
                && (request.actualGreenKg() == null ||
                request.actualRoastedKg().compareTo(request.actualGreenKg()) > 0)) {
            throw new BadRequestException("Укажите массу до обжарки. Масса после обжарки не может быть больше");
        }
        productionStorage.updateActualMass(id, request);
        log.info("В задании на обжарку №{} указаны фактические массы: до — {} кг, после — {} кг",
                id, request.actualGreenKg(), request.actualRoastedKg());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void completeRoastingTask(final long id, final RoastingTask.Complete request) throws BadRequestException {
        var task = lockRoastingTask(id);
        requireCreated(task.status());
        if (task.actualGreenKg() == null || task.actualRoastedKg() == null) {
            throw new ConflictException("Сначала укажите обе фактические массы");
        }

        var greenLot = lockLot(task.greenLotId());
        requireAvailable(task.greenLotId(), greenLot, task.actualGreenKg());
        var roastedItem = productionStorage.findRoastedItemForShare(request.roastedItemId())
                .orElseThrow(() -> new BadRequestException("Выберите позицию категории «Обжаренный кофе»"));
        requireKilograms(roastedItem.unit());

        long outputLot = createLot(roastedItem.id(), "ROAST-" + id, null, "ROASTING");
        productionStorage.addRoastingMovement(id, task.greenLotId(), task.actualGreenKg().negate());
        productionStorage.addRoastingMovement(id, outputLot, task.actualRoastedKg());
        productionStorage.completeRoastingTask(id, outputLot);
        log.info("Завершено задание на обжарку №{}, выпущена партия №{}, масса {} кг", id,
                outputLot, task.actualRoastedKg());
    }

    public List<PackagingTask> getPackagingTasks() {
        return productionStorage.findPackagingTasks();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PackagingTask.Details getPackagingTask(final long id) {
        var task = productionStorage.findPackagingTask(id)
                .orElseThrow(() -> new NotFoundException("Задание на фасовку не найдено"));
        return new PackagingTask.Details(task, productionStorage.findPackagingRequirements(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public long createPackagingTask(final PackagingTask.Create request) throws BadRequestException {
        var specification = productionStorage.findSpecificationForShare(request.finishedItemId())
                .orElseThrow(() -> new BadRequestException("Для выбранной продукции нужна спецификация фасовки"));
        requireKilograms(specification.coffeeUnit());
        long id = productionStorage.createPackagingTask(request, specification.id());
        log.info("Создано задание на фасовку №{}, спецификация №{} зафиксирована", id, specification.id());
        return id;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void completePackagingTask(final long id, final PackagingTask.Complete request) throws BadRequestException {
        var task = productionStorage.findPackagingTaskForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Задание на фасовку не найдено"));
        requireCreated(task.status());

        var requirements = productionStorage.findPackagingRequirements(id);
        var actualByLot = new TreeMap<Long, BigDecimal>();
        for (var line : request.lines()) {
            if (actualByLot.putIfAbsent(line.lotId(), line.quantity()) != null) {
                throw new BadRequestException("Каждую использованную партию укажите один раз");
            }
        }

        Map<Long, BigDecimal> usedByItem = new HashMap<>();
        for (var entry : actualByLot.entrySet()) {
            long lotId = entry.getKey();
            var lot = lockLot(lotId);
            if (requirements.stream().noneMatch(requirement -> requirement.itemId() == lot.itemId())) {
                throw new BadRequestException("Партия «" + lot.number() + "» не входит в спецификацию задания");
            }
            requireAvailable(lotId, lot, entry.getValue());
            usedByItem.merge(lot.itemId(), entry.getValue(), BigDecimal::add);
        }

        BigDecimal actualPacks = BigDecimal.valueOf(request.actualPacks());
        for (var requirement : requirements) {
            BigDecimal required = requirement.quantity().multiply(actualPacks);
            if (required.compareTo(usedByItem.getOrDefault(requirement.itemId(), BigDecimal.ZERO)) != 0) {
                throw new BadRequestException("Для позиции «" + requirement.itemName() + "» укажите расход "
                        + required.stripTrailingZeros().toPlainString() + " " + requirement.unit());
            }
        }

        long outputLot = createLot(task.finishedItemId(), "PACK-" + id, request.expiresOn(), "PACKAGING");
        actualByLot.forEach((lotId, quantity) ->
                productionStorage.addPackagingMovement(id, lotId, quantity.negate()));
        productionStorage.addPackagingMovement(id, outputLot, actualPacks);
        productionStorage.completePackagingTask(id, outputLot, request.actualPacks());
        log.info("Завершено задание на фасовку №{}, выпущена партия №{}: {} упаковок", id, outputLot,
                request.actualPacks());
    }

    private RoastingState lockRoastingTask(final long id) {
        return productionStorage.findRoastingTaskForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Задание на обжарку не найдено"));
    }

    private WarehouseLot lockLot(final long id) {
        return stock.findLotForUpdate(id).orElseThrow(() -> new NotFoundException("Партия с ID " + id + " не найдена"));
    }

    private void requireAvailable(final long lotId, final WarehouseLot lot, final BigDecimal quantity) {
        var balance = stock.findBalance(lotId, PRODUCTION);
        BigDecimal available = balance.available().min(balance.physical());
        if (quantity.compareTo(available) > 0) {
            log.warn("Недостаточно остатка партии №{} в производстве: требуется {}, доступно {}",
                    lotId, quantity, available);
            throw new ConflictException("Недостаточно доступного остатка партии «" + lot.number()
                    + "» в производстве. Доступно " + available.stripTrailingZeros().toPlainString());
        }
    }

    private static void requireCreated(final String status) {
        if (!"CREATED".equals(status)) {
            throw new ConflictException("Задание уже завершено");
        }
    }

    private static void requireKilograms(final String unit) throws BadRequestException {
        if (!KILOGRAM_UNITS.contains(unit.strip().toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Для кофе в производстве единица измерения должна быть кг");
        }
    }

    private long createLot(final long itemId, final String number, final LocalDate expiresOn, final String origin) {
        try {
            return productionStorage.createLot(itemId, number, expiresOn, origin);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Партия «" + number + "» для этой позиции уже существует");
        }
    }
}
