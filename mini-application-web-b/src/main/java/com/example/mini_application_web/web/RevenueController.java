package com.example.mini_application_web.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.mini_application_web.domain.Entrepreneur;
import com.example.mini_application_web.service.EntrepreneurService;
import com.example.mini_application_web.service.RevenueAnalysisService;
import com.example.mini_application_web.service.RevenueReport;

@RestController
@RequestMapping("/api")
public class RevenueController {

    private final EntrepreneurService entrepreneurService;
    private final RevenueAnalysisService analysisService;

    public RevenueController(EntrepreneurService entrepreneurService, RevenueAnalysisService analysisService) {
        this.entrepreneurService = entrepreneurService;
        this.analysisService = analysisService;
    }

    @GetMapping("/report")
    public RevenueReport report() {
        return analysisService.buildReport();
    }

    @PostMapping("/entrepreneurs")
    @ResponseStatus(HttpStatus.CREATED)
    public Entrepreneur create(@RequestBody EntrepreneurRequest request) {
        return entrepreneurService.create(request.name(), request.start(), request.mid(), request.end());
    }

    @PutMapping("/entrepreneurs/{id}")
    public Entrepreneur update(@PathVariable long id, @RequestBody EntrepreneurRequest request) {
        return entrepreneurService.update(id, request.name(), request.start(), request.mid(), request.end());
    }

    @DeleteMapping("/entrepreneurs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        entrepreneurService.delete(id);
    }
}
