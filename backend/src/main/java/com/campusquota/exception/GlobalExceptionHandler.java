package com.campusquota.exception;

import com.campusquota.result.BaseResult;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusException.class)
    public ResponseEntity<BaseResult<Void>> handleBusException(BusException ex) {
        CodeEnum code = java.util.Arrays.stream(CodeEnum.values())
                .filter(value -> value.getCode().equals(ex.getCode())).findFirst().orElse(CodeEnum.SYSTEM_ERROR);
        return ResponseEntity.status(HttpStatus.valueOf(code.getCode()))
                .body(BaseResult.fail(ex.getCode(), ex.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class, ConstraintViolationException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<BaseResult<Void>> handleValidation(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(BaseResult.fail(CodeEnum.VALIDATION_ERROR.getCode(), CodeEnum.VALIDATION_ERROR.getMessage()));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<BaseResult<Void>> handleMissingHeader(MissingRequestHeaderException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(BaseResult.fail(CodeEnum.UNAUTHORIZED.getCode(), CodeEnum.UNAUTHORIZED.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<BaseResult<Void>> handleDuplicateKey(DuplicateKeyException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(BaseResult.fail(CodeEnum.DUPLICATE_REGISTRATION.getCode(), CodeEnum.DUPLICATE_REGISTRATION.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResult<Void>> handleException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(BaseResult.fail(CodeEnum.SYSTEM_ERROR.getCode(), CodeEnum.SYSTEM_ERROR.getMessage()));
    }
}
