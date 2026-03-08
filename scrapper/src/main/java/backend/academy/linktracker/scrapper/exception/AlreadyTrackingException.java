package backend.academy.linktracker.scrapper.exception;

public class AlreadyTrackingException extends RuntimeException {
  public AlreadyTrackingException(String message) {
    super(message);
  }
}
