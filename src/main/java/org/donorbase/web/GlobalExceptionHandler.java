package org.donorbase.web;

import org.donorbase.service.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Maps the "record is gone" cases onto a friendly in-app 404. Deliberately narrow: there is
 * no catch-all handler, so an unmapped URL still returns 404 rather than being swallowed
 * into a 500.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView notFound(NotFoundException exception) {
        log.info("Not found: {}", exception.getMessage());
        ModelAndView view = new ModelAndView("error/404");
        view.addObject("message", exception.getMessage());
        view.addObject("backHref", exception.getBackHref());
        view.addObject("backLabel", exception.getBackLabel());
        view.addObject("pageTitle", "Not found");
        return view;
    }

    /** A non-numeric id in the path is a missing page, not a server error. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView badIdentifier(MethodArgumentTypeMismatchException exception) {
        log.info("Bad path parameter '{}': {}", exception.getName(), exception.getMessage());
        ModelAndView view = new ModelAndView("error/404");
        view.addObject("message", "We could not find that page. The link may be out of date.");
        view.addObject("backHref", "/dashboard");
        view.addObject("backLabel", "Back to dashboard");
        view.addObject("pageTitle", "Not found");
        return view;
    }
}
