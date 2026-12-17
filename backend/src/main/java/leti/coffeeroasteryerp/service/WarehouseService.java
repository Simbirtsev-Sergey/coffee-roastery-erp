package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.Catalog.ItemCategory;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.warehouse.StockBalance;
import leti.coffeeroasteryerp.dto.warehouse.StockBalanceDto;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseLot;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseRequests;
import leti.coffeeroasteryerp.enums.StockLocation;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.purchaseorder.PurchaseOrderStorage;
import leti.coffeeroasteryerp.storage.stockbalance.StockBalanceStorage;
import leti.coffeeroasteryerp.storage.warehouseoperation.WarehouseOperationStorage;
import leti.coffeeroasteryerp.storage.warehouseoperation.WarehouseOperationStorage.Kind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static leti.coffeeroasteryerp.enums.StockLocation.FINISHED_GOODS_WAREHOUSE;
import static leti.coffeeroasteryerp.enums.StockLocation.PRODUCTION;
import static leti.coffeeroasteryerp.enums.StockLocation.RAW_MATERIAL_WAREHOUSE;

@Slf4j
@Service
public class WarehouseService {
    private static final int PAGE_SIZE = 20;

    private final PurchaseOrderStorage orders;
    private final PurchaseOrderService purchaseOrderService;
    private final WarehouseOperationStorage operations;
    private final StockBalanceStorage balanceStorage;
    private final JsonMapper jsonMapper;

    public WarehouseService(final PurchaseOrderStorage orders, final PurchaseOrderService purchaseOrderService,
                            final WarehouseOperationStorage operations, final StockBalanceStorage balanceStorage,
                            final JsonMapper jsonMapper) {
        this.orders = orders;
        this.purchaseOrderService = purchaseOrderService;
        this.operations = operations;
        this.balanceStorage = balanceStorage;
        this.jsonMapper = jsonMapper;
    }

    public StockBalanceDto.Page getStock(final StockLocation location, final int page) {
        return balanceStorage.findBalances(location, page);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PurchaseOrderDto.Page getReceivableOrders(final int page) {
        return new PurchaseOrderDto.Page(orders.findReceivableOrders(PAGE_SIZE, (page - 1L) * PAGE_SIZE),
                orders.countReceivableOrders(), PAGE_SIZE);
    }

    public PurchaseOrderDto.Details getReceivableOrder(final long orderId) {
        PurchaseOrderDto.Details details = purchaseOrderService.getOrder(orderId);
        requireReceivable(details.order().status());
        return details;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void receivePurchase(final UUID id, final WarehouseRequests.PurchaseReceipt request, final long postedBy) {
        if (!start(id, Kind.PURCHASE_RECEIPT, request, postedBy)) {
            return;
        }

        long orderId = request.orderId();
        var state = orders.findStateForUpdate(orderId)
                .orElseThrow(() -> new NotFoundException("Заказ №" + orderId + " не найден"));
        requireReceivable(state.status());
        var orderLines = orders.findLines(orderId);
        Map<Long, PurchaseOrderDto.Line> lines = orderLines.stream()
                .collect(Collectors.toMap(PurchaseOrderDto.Line::itemId, Function.identity()));
        Map<Long, BigDecimal> remaining = orderLines.stream().collect(Collectors.toMap(
                PurchaseOrderDto.Line::itemId, line -> new BigDecimal(line.remainingQuantity())
        ));

        long receiptId = operations.insertPurchaseReceipt(orderId, id);
        var sortedLines = request.lines().stream()
                .sorted(Comparator.comparing(WarehouseRequests.ReceiptLine::itemId)
                        .thenComparing(line -> line.lotNumber().strip())).toList();
        for (WarehouseRequests.ReceiptLine line : sortedLines) {
            PurchaseOrderDto.Line ordered = lines.get(line.itemId());
            if (ordered == null) {
                throw new ConflictException("Позиция с ID " + line.itemId() + " отсутствует в заказе");
            }
            BigDecimal left = remaining.get(line.itemId());
            if (line.quantity().compareTo(left) > 0) {
                throw new ConflictException("Для позиции «" + ordered.itemName() + "» осталось получить " + display(left));
            }
            String lotNumber = line.lotNumber().strip();
            long lotId = operations.insertPurchasedLot(line.itemId(), lotNumber, line.expiresOn())
                    .orElseThrow(() -> new ConflictException("Партия «" + lotNumber + "» для этой позиции уже существует"));
            operations.insertReceiptLine(receiptId, orderId, line.itemId(), lotId, line.quantity());
            operations.addMovement(id, lotId, RAW_MATERIAL_WAREHOUSE, line.quantity());
            remaining.put(line.itemId(), left.subtract(line.quantity()));
        }

        boolean fullyReceived = remaining.values().stream().allMatch(quantity -> quantity.signum() == 0);
        orders.updateStatus(orderId, fullyReceived ? "RECEIVED" : "PARTIALLY_RECEIVED");
        log.info("Проведена приёмка №{} по заказу поставщику №{}, получен полностью: {}, пользователь №{}",
                receiptId, orderId, fullyReceived, postedBy);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void transferToProduction(final UUID id, final WarehouseRequests.ProductionTransfer request, final long postedBy) {
        if (!start(id, Kind.PRODUCTION_TRANSFER, request, postedBy)) {
            return;
        }

        var lot = lockLot(request.lotId());
        if (lot.category() != ItemCategory.GREEN_COFFEE && lot.category() != ItemCategory.PACKAGING) {
            throw new ConflictException("В производство передаются партии зелёного кофе и упаковки");
        }
        var balance = operations.findBalance(request.lotId(), RAW_MATERIAL_WAREHOUSE);
        requireAvailable(lot, balance, request.quantity());
        move(id, request.lotId(), RAW_MATERIAL_WAREHOUSE, PRODUCTION, request.quantity());
        log.info("Передана в производство партия №{}, количество {}, операция {}, пользователь №{}",
                request.lotId(), request.quantity(), id, postedBy);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void receiveFinishedGoods(final UUID id, final WarehouseRequests.FinishedGoodsReceipt request, final long postedBy) {
        if (!start(id, Kind.FINISHED_GOODS_RECEIPT, request, postedBy)) {
            return;
        }

        var lot = lockLot(request.lotId());
        if (lot.category() != ItemCategory.FINISHED_GOODS || !"PACKAGING".equals(lot.origin())) {
            throw new ConflictException("Принять на склад можно партию готовой продукции, выпущенную при фасовке");
        }
        if (operations.hasFinishedGoodsReceipt(request.lotId())) {
            throw new ConflictException("Партия уже принята на склад готовой продукции");
        }
        var balance = operations.findBalance(request.lotId(), PRODUCTION);
        if (balance.physical().signum() <= 0) {
            throw new ConflictException("Партия не числится в производстве");
        }
        requireAvailable(lot, balance, balance.physical());
        move(id, request.lotId(), PRODUCTION, FINISHED_GOODS_WAREHOUSE, balance.physical());
        log.info("Принята на склад готовой продукции партия №{}, количество {}, операция {}, пользователь №{}",
                request.lotId(), balance.physical(), id, postedBy);
    }

    private boolean start(final UUID id, final Kind kind, final Object request, final long postedBy) {
        boolean started = operations.startOperation(id, kind, jsonMapper.writeValueAsString(request), postedBy);
        if (!started) {
            log.debug("Повторный запрос складской операции {} пропущен: операция уже проведена", id);
        }
        return started;
    }

    private WarehouseLot lockLot(final long id) {
        return operations.findLotForUpdate(id).orElseThrow(() -> new NotFoundException("Партия с ID " + id + " не найдена"));
    }

    private void move(final UUID id, final long lotId, final StockLocation from, final StockLocation to, final BigDecimal quantity) {
        operations.addMovement(id, lotId, from, quantity.negate());
        operations.addMovement(id, lotId, to, quantity);
    }

    private static void requireReceivable(final String status) {
        if (!"SENT".equals(status) && !"PARTIALLY_RECEIVED".equals(status)) {
            throw new ConflictException("Приёмка доступна для отправленного либо частично полученного заказа");
        }
    }

    private static void requireAvailable(final WarehouseLot lot,
                                         final StockBalance balance, final BigDecimal quantity) {
        if (quantity.compareTo(balance.available()) > 0) {
            throw new ConflictException("Недостаточно доступного остатка партии «" + lot.number()
                    + "». Доступно " + display(balance.available()));
        }
    }

    private static String display(final BigDecimal quantity) {
        return quantity.stripTrailingZeros().toPlainString();
    }
}
