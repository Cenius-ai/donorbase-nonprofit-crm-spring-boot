package org.donorbase.web;

import org.donorbase.domain.Donor;
import org.donorbase.service.DonorService;
import org.donorbase.service.StatementService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/donors/{id}/statement")
public class StatementController {

    private final DonorService donors;
    private final StatementService statements;

    public StatementController(DonorService donors, StatementService statements) {
        this.donors = donors;
        this.statements = statements;
    }

    @GetMapping
    public String statement(@PathVariable Long id,
                            @RequestParam(name = "year", required = false) Integer year,
                            Model model) {
        Donor donor = donors.find(id);
        StatementService.StatementView statement = statements.statement(donor, year);
        model.addAttribute("statement", statement);
        model.addAttribute("pageTitle", "Giving statement " + statement.year());
        return "statements/donor";
    }
}
