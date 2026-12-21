package com.abc.SpringBootSecqurityEx.dtos;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PurchaseOrderRequestValidationTest {
    private static Validator validator;
    private static AutoCloseable validatorFactory;

    @BeforeAll
    static void createValidator() {
        var factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
        validatorFactory = factory::close;
    }

    @AfterAll
    static void closeValidator() throws Exception {
        validatorFactory.close();
    }

    @Test
    void validatesNestedPurchaseOrderItemConstraints() {
        var invalidItem = new SupplyChainDtos.PoItemRequest("PART-1", "", 0, null);
        var request = new SupplyChainDtos.PurchaseOrderRequest(
                "PO-1", "SUP-1", LocalDate.now(), "USD", null, null, List.of(invalidItem));

        Set<String> invalidProperties = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());

        assertTrue(invalidProperties.contains("items[0].description"));
        assertTrue(invalidProperties.contains("items[0].quantity"));
        assertTrue(invalidProperties.contains("items[0].unitPrice"));
    }
}
