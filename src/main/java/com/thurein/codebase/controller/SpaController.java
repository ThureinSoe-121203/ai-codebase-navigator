package com.thurein.codebase.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React single-page app. Any non-API GET that is not a static
 * asset forwards to index.html so client-side routes work on refresh.
 * In production the frontend build output is copied into
 * src/main/resources/static by the Docker build.
 */
@Controller
public class SpaController {

    @GetMapping(value = {"/", "/{path:[^\\.]*}", "/{path:[^\\.]*}/{subpath:[^\\.]*}"})
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
