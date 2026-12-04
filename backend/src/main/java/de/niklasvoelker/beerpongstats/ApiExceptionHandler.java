package de.niklasvoelker.beerpongstats;

import de.niklasvoelker.beerpongstats.account.exception.InvalidUserDataException;
import de.niklasvoelker.beerpongstats.account.exception.UnknownUserException;
import de.niklasvoelker.beerpongstats.account.exception.UserAlreadyExistsException;
import de.niklasvoelker.beerpongstats.group.exception.GroupConflictException;
import de.niklasvoelker.beerpongstats.group.exception.GroupNotFoundException;
import de.niklasvoelker.beerpongstats.group.exception.NotGroupAdminException;
import de.niklasvoelker.beerpongstats.group.exception.PlayerNotFoundByIDException;
import de.niklasvoelker.beerpongstats.invitation.exception.InvitationInvalidException;
import de.niklasvoelker.beerpongstats.match.exception.DuplicateMatchException;
import de.niklasvoelker.beerpongstats.match.exception.PlayerNotFoundByNameException;
import de.niklasvoelker.beerpongstats.platform.TooManyRequestsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Liefert für /api Fehler als JSON (RFC 9457 ProblemDetail) statt der HTML-Fehlerseite
@RestControllerAdvice(basePackageClasses = BeerpongStatsApplication.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler({PlayerNotFoundByIDException.class, PlayerNotFoundByNameException.class,
            GroupNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({UserAlreadyExistsException.class, DuplicateMatchException.class,
            InvalidUserDataException.class, GroupConflictException.class})
    public ProblemDetail handleConflict(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(NotGroupAdminException.class)
    public ProblemDetail handleNotAdmin(NotGroupAdminException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyRequests(TooManyRequestsException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage()));
    }

    @ExceptionHandler(InvitationInvalidException.class)
    public ProblemDetail handleInvalidInvitation(InvitationInvalidException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(UnknownUserException.class)
    public ProblemDetail handleUnknownUser(UnknownUserException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Benutzername oder Passwort falsch");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unerwarteter Fehler in der API", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ein unerwarteter Fehler ist aufgetreten.");
    }
}
