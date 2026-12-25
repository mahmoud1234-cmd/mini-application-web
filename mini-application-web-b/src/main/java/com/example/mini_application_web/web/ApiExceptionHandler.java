package com.example.mini_application_web.web;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.mini_application_web.service.DuplicateEntrepreneurException;
import com.example.mini_application_web.service.EntrepreneurNotFoundException;
import com.example.mini_application_web.service.InvalidEntrepreneurException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidEntrepreneurException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalid(InvalidEntrepreneurException e) {
        return new ApiError(e.getMessage());
    }

    @ExceptionHandler(DuplicateEntrepreneurException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError duplicate(DuplicateEntrepreneurException e) {
        return new ApiError(e.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError duplicateInDatabase() {
        return new ApiError("Un entrepreneur porte déjà ce nom.");
    }

    @ExceptionHandler(EntrepreneurNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError notFound(EntrepreneurNotFoundException e) {
        return new ApiError(e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError unreadable() {
        return new ApiError("Requête invalide : vérifiez que les montants sont des nombres.");
    }
}
