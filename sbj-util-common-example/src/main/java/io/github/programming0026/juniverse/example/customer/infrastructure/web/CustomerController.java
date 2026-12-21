package io.github.programming0026.juniverse.example.customer.infrastructure.web;

import io.github.programming0026.juniverse.common.autoconfigure.Benchmark;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerCommand;
import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import io.github.programming0026.juniverse.example.customer.application.port.in.ImportReport;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

/**
 * The customers REST API: it only turns HTTP into calls to the use cases, and back.
 *
 * <p>{@code @Benchmark} logs the time and memory of every request. It is here, in the web adapter, so that the
 * application layer stays free of library annotations.
 *
 * <p>The tag is the name of the examples file: the examples of every operation are read from
 * {@code swagger-examples/customers.json}, and each {@code id} there is the name of a method of this class.
 *
 * @author Java Universe
 */
@RestController
@RequestMapping("/api/customers")
@Tag(name = "customers")
@Benchmark
public class CustomerController {

    private final CustomerUseCases useCases;
    private final CustomerResponseMapper mapper;

    /**
     * Creates the controller.
     *
     * @param useCases the input port of the customers
     * @param mapper converts a customer into its response
     */
    public CustomerController(CustomerUseCases useCases, CustomerResponseMapper mapper) {
        this.useCases = useCases;
        this.mapper = mapper;
    }

    /**
     * Creates a customer. {@code POST /api/customers}
     *
     * @param request the validated data of the customer
     * @return the created customer, with status 201
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return mapper.transform(useCases.create(toCommand(request)));
    }

    /**
     * Creates the customers of a list of lines. {@code POST /api/customers/import}. Always answers with
     * status 200: the lines that could not be stored come back in {@code rejected}, with their reason.
     *
     * @param request the lines, {@code name,email,taxId} each
     * @return the customers that were created and the lines that were rejected
     */
    @PostMapping("/import")
    public CustomerImportResponse importCustomers(@Valid @RequestBody CustomerImportRequest request) {
        ImportReport report = useCases.importFrom(request.lines());
        return new CustomerImportResponse(mapper.transform(report.created()), report.rejected());
    }

    /**
     * Lists the customers. {@code GET /api/customers}
     *
     * @return all the customers
     */
    @GetMapping
    public List<CustomerResponse> findAll() {
        return mapper.transform(useCases.findAll());
    }

    /**
     * Gets a customer. {@code GET /api/customers/{id}}
     *
     * @param id the id of the customer
     * @return the customer, or a 404 if it does not exist
     */
    @GetMapping("/{id}")
    public CustomerResponse findById(@PathVariable Long id) {
        return mapper.transform(useCases.findById(id));
    }

    /**
     * Replaces the data of a customer. {@code PUT /api/customers/{id}}
     *
     * @param id the id of the customer
     * @param request the validated new data
     * @return the changed customer. A 404 is answered if it does not exist, and a 409 if the email belongs to
     *         another customer
     */
    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return mapper.transform(useCases.update(id, toCommand(request)));
    }

    /**
     * Deletes a customer. {@code DELETE /api/customers/{id}}. It answers with status 204, or a 404 if the
     * customer does not exist.
     *
     * @param id the id of the customer
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        useCases.delete(id);
    }

    /**
     * Converts the request of the API into the command that the use cases know.
     *
     * @param request the request
     * @return the command
     */
    private CustomerCommand toCommand(CustomerRequest request) {
        return new CustomerCommand(request.name(), request.email(), request.taxId());
    }
}
