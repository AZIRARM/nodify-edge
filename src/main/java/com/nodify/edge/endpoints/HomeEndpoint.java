package com.nodify.edge.endpoints;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeEndpoint {

    @GetMapping("/")
    public String home() {
        return "redirect:/admin/versions";
    }
}