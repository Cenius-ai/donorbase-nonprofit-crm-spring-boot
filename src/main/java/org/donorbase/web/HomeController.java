package org.donorbase.web;

import org.donorbase.service.DashboardService;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Public front door. The root renders a real HTML page with live figures from the database —
 * never a redirect and never machine-readable output — so a visitor (and any uptime probe)
 * lands on the product itself. Signed-in operators get a direct link into the dashboard.
 */
@Controller
public class HomeController {

    private final DashboardService dashboard;

    public HomeController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping({"/", "/index.html", "/home", "/app"})
    public String home(Model model) {
        model.addAttribute("view", dashboard.overview());
        model.addAttribute("pageTitle", "Donor CRM");
        return "landing";
    }

    @GetMapping(value = "/health", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String health() {
        return "ok";
    }
}
