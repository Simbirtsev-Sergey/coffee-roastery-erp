package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import leti.coffeeroasteryerp.dto.sales.SalesOrderRequest;
import leti.coffeeroasteryerp.model.Catalog;
import leti.coffeeroasteryerp.service.SalesOrderService;
import leti.coffeeroasteryerp.storage.catalog.CatalogStorage;
import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sales")
public class SalesOrderController {
    private final CatalogStorage catalogStorage;
    private final SalesOrderService sales;

    public SalesOrderController(final CatalogStorage catalogStorage, final SalesOrderService sales) {
        this.catalogStorage = catalogStorage;
        this.sales = sales;
    }

    @GetMapping("/order-options")
    public Catalog getOrderOptions() {
        return catalogStorage.findSalesOptions();
    }

    @GetMapping("/orders")
    public SalesOrderDto.Page getOrders(@RequestParam(defaultValue = "1") @Min(1) final int page) {
        return sales.getOrders(page);
    }

    @GetMapping("/orders/{id}")
    public SalesOrderDto.Details getOrder(@PathVariable("id") final long id) {
        return sales.getOrder(id);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedOrder create(@Valid @RequestBody final SalesOrderRequest request, @AuthenticationPrincipal final Jwt jwt)
            throws BadRequestException {
        return new CreatedOrder(sales.createOrder(request, Long.parseLong(jwt.getSubject())), "CREATED");
    }

    @PutMapping("/orders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable("id") final long id, @Valid @RequestBody final SalesOrderRequest request)
            throws BadRequestException {
        sales.updateOrder(id, request);
    }

    @PostMapping("/orders/{id}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable("id") final long id) {
        sales.confirm(id);
    }

    @PostMapping("/orders/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable("id") final long id) {
        sales.cancel(id);
    }

    @PostMapping("/orders/{id}/ship")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ship(@PathVariable("id") final long id) {
        sales.ship(id);
    }

    public record CreatedOrder(long id, String status) {}
}
