package com.gy.logsnap.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards client-side routes to the React single page application.
 * The React build is served from {@code classpath:/static}.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/login", "/signup", "/admin", "/admin/**", "/employee", "/employee/**"})
    public String forward() {
        return "forward:/index.html";
    }
}
