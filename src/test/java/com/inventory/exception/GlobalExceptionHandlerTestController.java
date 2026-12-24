package com.inventory.exception;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/test/exceptions")
public class GlobalExceptionHandlerTestController {

    @GetMapping("/unexpected")
    public void unexpectedErrorTest() {
        throw new RuntimeException();
    }

    @GetMapping("/parameter")
    public void parameterTypeMismatchTest(@RequestParam("param") Integer param) {
    }

    @PostMapping("/body")
    public void dtoValidationTest(@RequestBody @Valid DtoTest dtoTest) {
    }
}