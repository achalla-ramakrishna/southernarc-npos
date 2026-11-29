package farerules.dedup.web;

import farerules.dedup.DuplicateRuleException;
import farerules.dedup.Finding;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {

    /** 422 for a rule that fails validation, 409 for a duplicate. Findings go in the body. */
    @ExceptionHandler(DuplicateRuleException.class)
    ProblemDetail duplicate(DuplicateRuleException e) {
        boolean invalid = FareRuleController.firstType(e.findings()) == Finding.Type.INVALID;
        ProblemDetail p = ProblemDetail.forStatusAndDetail(
                invalid ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.CONFLICT, e.getMessage());
        p.setTitle(invalid ? "Invalid fare rule" : "Duplicate fare rule");
        p.setProperty("findings", e.findings());
        return p;
    }

    @ExceptionHandler(BatchReader.BadUploadException.class)
    ProblemDetail badUpload(BatchReader.BadUploadException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
