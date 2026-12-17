package com.cosmocats.intergalacticmarket.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final URI VALIDATION_ERROR_TYPE = URI.create("https://intergalactic-market.com/errors/validation");
    private static final URI CATEGORY_NOT_FOUND_TYPE = URI.create("https://intergalactic-market.com/errors/category-not-found");
    private static final URI PRODUCT_NOT_FOUND_TYPE = URI.create("https://intergalactic-market.com/errors/product-not-found");
    private static final URI ORDER_NOT_FOUND_TYPE = URI.create("https://intergalactic-market.com/errors/order-not-found");
    private static final URI ORDERED_PRODUCT_NOT_FOUND_TYPE = URI.create("https://intergalactic-market.com/errors/ordered-product-not-found");
    private static final URI CONFLICT_TYPE = URI.create("https://intergalactic-market.com/errors/conflict");
    private static final URI PLANET_NOT_SERVED_TYPE = URI.create("https://intergalactic-market.com/errors/planet-not-served");
    private static final URI DELIVERY_SERVICE_UNAVAILABLE_TYPE = URI.create("https://intergalactic-market.com/errors/delivery-service-unavailable");
    private static final URI DELIVERY_SERVICE_BAD_RESPONSE_TYPE = URI.create("https://intergalactic-market.com/errors/delivery-service-bad-response");

    private static final Map<String, String> CONFLICT_DETAILS = Map.of(
            "uq_product_category_name", "Product with this name already exists in the category",
            "fk_order_item_product", "Product cannot be deleted because it has been ordered");

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldValidationError(error.getField(), error.getDefaultMessage()))
                .toList();

        return handleExceptionInternal(ex, validationProblem(errors), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        List<FieldValidationError> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldValidationError(
                                result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())))
                .toList();

        return handleExceptionInternal(ex, validationProblem(errors), headers, status, request);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setType(PRODUCT_NOT_FOUND_TYPE);
        problem.setTitle("Product not found");
        return problem;
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ProblemDetail handleCategoryNotFound(CategoryNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setType(CATEGORY_NOT_FOUND_TYPE);
        problem.setTitle("Category not found");
        return problem;
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ProblemDetail handleOrderNotFound(OrderNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setType(ORDER_NOT_FOUND_TYPE);
        problem.setTitle("Order not found");
        return problem;
    }

    @ExceptionHandler(OrderedProductNotFoundException.class)
    public ProblemDetail handleOrderedProductNotFound(OrderedProductNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setType(ORDERED_PRODUCT_NOT_FOUND_TYPE);
        problem.setTitle("Ordered product not found");
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        if (ex.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null
                && CONFLICT_DETAILS.containsKey(violation.getConstraintName())) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.CONFLICT, CONFLICT_DETAILS.get(violation.getConstraintName()));
            problem.setType(CONFLICT_TYPE);
            problem.setTitle("Data conflict");
            return problem;
        }
        return handleUnexpected(ex);
    }

    @ExceptionHandler(PlanetNotServedException.class)
    public ProblemDetail handlePlanetNotServed(PlanetNotServedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setType(PLANET_NOT_SERVED_TYPE);
        problem.setTitle("Planet not served");
        return problem;
    }

    @ExceptionHandler(DeliveryServiceUnavailableException.class)
    public ProblemDetail handleDeliveryServiceUnavailable(DeliveryServiceUnavailableException ex) {
        log.warn("Delivery service is unavailable: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Delivery service is temporarily unavailable, try again later");
        problem.setType(DELIVERY_SERVICE_UNAVAILABLE_TYPE);
        problem.setTitle("Delivery service unavailable");
        return problem;
    }

    @ExceptionHandler(DeliveryServiceBadResponseException.class)
    public ProblemDetail handleDeliveryServiceBadResponse(DeliveryServiceBadResponseException ex) {
        log.error("Delivery service returned an unusable response: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "Delivery service returned an invalid response");
        problem.setType(DELIVERY_SERVICE_BAD_RESPONSE_TYPE);
        problem.setTitle("Invalid response from delivery service");
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    private ProblemDetail validationProblem(List<FieldValidationError> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request contains invalid fields");
        problem.setType(VALIDATION_ERROR_TYPE);
        problem.setTitle("Validation failed");
        problem.setProperty("errors", errors);
        return problem;
    }
}
