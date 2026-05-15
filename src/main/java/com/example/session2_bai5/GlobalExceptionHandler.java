package com.example.session2_bai5;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ForbiddenWishException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleForbiddenWish(ForbiddenWishException exception) {
        return buildError(exception.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(InvalidWishRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalidWishRequest(InvalidWishRequestException exception) {
        return buildError(exception.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MagicItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleMagicItemNotFound(MagicItemNotFoundException exception) {
        return buildError(exception.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleUnreadableBody() {
        return buildError("Body request không hợp lệ hoặc sai định dạng JSON", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleUnexpectedError() {
        return buildError("Có lỗi không mong muốn xảy ra trong đèn thần", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private ErrorResponse buildError(String message, HttpStatus status) {
        return new ErrorResponse(
                message,
                status.value(),
                status.getReasonPhrase(),
                Instant.now()
        );
    }
}
