package org.donorbase.web;

import jakarta.validation.Valid;
import org.donorbase.domain.Pledge;
import org.donorbase.service.CampaignService;
import org.donorbase.service.DonorService;
import org.donorbase.service.PledgeService;
import org.donorbase.service.PledgeSummary;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/pledges")
public class PledgeController {

    private final PledgeService pledges;
    private final DonorService donors;
    private final CampaignService campaigns;

    public PledgeController(PledgeService pledges, DonorService donors, CampaignService campaigns) {
        this.pledges = pledges;
        this.donors = donors;
        this.campaigns = campaigns;
    }

    @GetMapping
    public String list(Model model) {
        List<PledgeSummary> summaries = pledges.listAll();
        BigDecimal paid = summaries.stream().map(PledgeSummary::paid).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = summaries.stream().map(PledgeSummary::outstanding).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("pledges", summaries);
        model.addAttribute("totalPledged", paid.add(outstanding));
        model.addAttribute("totalPaid", paid);
        model.addAttribute("totalOutstanding", outstanding);
        model.addAttribute("pageTitle", "Pledges");
        return "pledges/list";
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(name = "donorId", required = false) Long donorId,
                             @RequestParam(name = "campaignId", required = false) Long campaignId,
                             Model model) {
        PledgeForm form = new PledgeForm();
        form.setDonorId(donorId);
        form.setCampaignId(campaignId);
        return renderForm(form, model);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") PledgeForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return renderForm(form, model);
        }
        Pledge pledge = pledges.create(form);
        return "redirect:/pledges/" + pledge.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        PledgeSummary summary = pledges.summary(id);
        model.addAttribute("summary", summary);
        model.addAttribute("installments", summary.pledge().getInstallments());
        model.addAttribute("pageTitle", "Pledge of " + summary.pledge().getDonor().getFullName());
        return "pledges/detail";
    }

    @PostMapping("/{id}/installments/{installmentId}/pay")
    public String markPaid(@PathVariable Long id, @PathVariable Long installmentId) {
        pledges.markInstallmentPaid(id, installmentId);
        return "redirect:/pledges/" + id;
    }

    private String renderForm(PledgeForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("donorOptions", donors.allDonors());
        model.addAttribute("campaignOptions", campaigns.allCampaigns());
        model.addAttribute("frequencies", org.donorbase.domain.PledgeFrequency.values());
        model.addAttribute("pageTitle", "New pledge");
        return "pledges/form";
    }
}
