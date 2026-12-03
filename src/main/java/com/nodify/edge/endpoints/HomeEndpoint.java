package com.nodify.edge.endpoints;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import io.swagger.v3.oas.annotations.Hidden;

@Controller
@Hidden
public class HomeEndpoint {

    @GetMapping("/")
    public String home() {
        return "redirect:/admin/versions";
    }
}