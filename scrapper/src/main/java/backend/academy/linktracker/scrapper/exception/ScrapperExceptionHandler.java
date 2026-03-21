package backend.academy.linktracker.scrapper.exception;

import backend.academy.linktracker.scrapper.dto.ApiErrorResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ScrapperExceptionHandler {

  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
    return buildResponse(ex, HttpStatus.NOT_FOUND, "Resource not found");
  }

  @ExceptionHandler({BadRequestException.class, AlreadyTrackingException.class})
  public ResponseEntity<ApiErrorResponse> handleBadRequest(RuntimeException ex) {
    return buildResponse(ex, HttpStatus.BAD_REQUEST, "Invalid request parameters");
  }

  private ResponseEntity<ApiErrorResponse> buildResponse(
      Exception ex, HttpStatus status, String description) {
    List<String> stacktrace =
        Arrays.stream(ex.getStackTrace()).map(StackTraceElement::toString).toList();

    return ResponseEntity.status(status)
        .body(
            new ApiErrorResponse()
                .description(description)
                .code(String.valueOf(status.value()))
                .exceptionName(ex.getClass().getSimpleName())
                .exceptionMessage(ex.getMessage())
                .stacktrace(stacktrace));
  }
}
