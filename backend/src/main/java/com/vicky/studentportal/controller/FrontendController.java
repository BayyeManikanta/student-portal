package com.vicky.studentportal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class FrontendController {
    @GetMapping({"/login", "/register", "/profile", "/my-applications","/privacy",
"/privacy-centre",
"/privacy-admin",
        "/departments", "/staff", "/admission", "/admission/edit/{applicationId}",
        "/add-student", "/get", "/edit/{sid}"})
    public String frontend() {
        return "forward:/index.html";
    }

    @GetMapping("/healthz")
    @ResponseBody
    public String health() {
        return "ok";
    }
}
