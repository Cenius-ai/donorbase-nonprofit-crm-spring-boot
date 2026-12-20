package org.donorbase.web;

import org.donorbase.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("view", dashboard.overview());
        model.addAttribute("pageTitle", "Dashboard");
        return "dashboard";
    }
}
