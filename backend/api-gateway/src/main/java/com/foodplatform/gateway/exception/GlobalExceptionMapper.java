package com.foodplatform.gateway.exception;

import com.foodplatform.gateway.dto.ErrorResponse;
import com.foodplatform.gateway.filter.CorrelationIdFilter;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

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

        if (exception instanceof WebApplicationException wae) {
            int code = wae.getResponse().getStatus();
            Response.Status status = Response.Status.fromStatusCode(code);
            String reason = status != null ? status.getReasonPhrase() : "HTTP Error";
            ErrorResponse body = new ErrorResponse(code, reason, wae.getMessage(), path, correlationId);
            return Response.status(code).type(MediaType.APPLICATION_JSON).entity(body).build();
        }

        LOG.error("Unhandled exception in api-gateway", exception);
        ErrorResponse body = new ErrorResponse(
                Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(),
                "Internal Server Error",
                "Lỗi hệ thống tại API Gateway: " + exception.getClass().getSimpleName(),
                path,
                correlationId
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
