package com.krikbuzz.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Lets a browser refresh on a React route: the page is always index.html. */
@Controller
public class SpaController {
    @GetMapping({"/login", "/signup", "/matches", "/matches/**", "/profile", "/admin"})
    String index() { return "forward:/index.html"; }
}
