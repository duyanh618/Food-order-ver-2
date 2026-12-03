package com.foodplatform.product.exception;

import com.foodplatform.product.dto.ErrorResponse;
import com.foodplatform.product.security.CorrelationIdFilter;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import java.util.List;
import java.util.stream.Collectors;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Inject
    HttpServerRequest httpRequest;

    @Override
    public Response toResponse(Throwable exception) {
        String path = "";
        try {
            if (httpRequest != null) {
                path = httpRequest.path();
            }
        } catch (Exception ignored) {
        }

        Object cidObj = MDC.get(CorrelationIdFilter.MDC_KEY);
        String correlationId = cidObj != null ? cidObj.toString() : null;

        if (exception instanceof ApiException apiEx) {
            Response.Status status = apiEx.getStatus();
            ErrorResponse body = new ErrorResponse(
                    status.getStatusCode(),
                    status.getReasonPhrase(),
                    apiEx.getMessage(),
                    path,
                    correlationId
            );
            return Response.status(status).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        if (exception instanceof ConstraintViolationException cve) {
            List<String> details = cve.getConstraintViolations().stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.toList());
            ErrorResponse body = new ErrorResponse(
                    Response.Status.BAD_REQUEST.getStatusCode(),
                    "Validation Failed",
                    details.isEmpty() ? "Dữ liệu đầu vào không hợp lệ" : details.get(0),
                    path,
                    correlationId
            );
            body.setDetails(details);
            return Response.status(Response.Status.BAD_REQUEST).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        if (exception instanceof UnauthorizedException) {
            ErrorResponse body = new ErrorResponse(
                    Response.Status.UNAUTHORIZED.getStatusCode(),
                    "Unauthorized",
                    "Chưa đăng nhập hoặc token không hợp lệ",
                    path,
                    correlationId
            );
            return Response.status(Response.Status.UNAUTHORIZED).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        if (exception instanceof ForbiddenException) {
            ErrorResponse body = new ErrorResponse(
                    Response.Status.FORBIDDEN.getStatusCode(),
                    "Forbidden",
                    "Bạn không có quyền thực hiện thao tác này",
                    path,
                    correlationId
            );
            return Response.status(Response.Status.FORBIDDEN).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        if (exception instanceof WebApplicationException wae) {
            int code = wae.getResponse().getStatus();
            Response.Status status = Response.Status.fromStatusCode(code);
            String reason = status != null ? status.getReasonPhrase() : "HTTP Error";
            ErrorResponse body = new ErrorResponse(code, reason, wae.getMessage(), path, correlationId);
            return Response.status(code).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        LOG.error("Unhandled exception in product-service", exception);
        ErrorResponse body = new ErrorResponse(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                "Đã xảy ra lỗi hệ thống nội bộ: " + exception.getClass().getSimpleName(),
                path,
                correlationId
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR).type(MediaType.APPLICATION_JSON).entity(body).build();
    }
}
