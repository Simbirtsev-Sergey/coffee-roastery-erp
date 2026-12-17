package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.sales.CreatedSalesOrder;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import leti.coffeeroasteryerp.dto.sales.SalesOrderRequest;
import leti.coffeeroasteryerp.service.SalesOrderService;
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
    private final SalesOrderService sales;

    public SalesOrderController(final SalesOrderService sales) {
        this.sales = sales;
    }

    @GetMapping("/order-options")
    public Catalog getOrderOptions() {
        return sales.getOrderOptions();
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
    public CreatedSalesOrder create(@Valid @RequestBody final SalesOrderRequest request,
                               @AuthenticationPrincipal final Jwt jwt) throws BadRequestException {
        return new CreatedSalesOrder(sales.createOrder(request, Long.parseLong(jwt.getSubject())), "CREATED");
    }

    @PutMapping("/orders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable("id") final long id, @Valid @RequestBody final SalesOrderRequest request)
            throws BadRequestException {
        sales.updateOrder(id, request);
    }

    @PostMapping("/orders/{id}/ship")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ship(@PathVariable("id") final long id) {
        sales.ship(id);
    }

    @PostMapping("/orders/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable("id") final long id) {
        sales.cancel(id);
    }

    @PostMapping("/orders/{id}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable("id") final long id) {
        sales.confirm(id);
    }
}
