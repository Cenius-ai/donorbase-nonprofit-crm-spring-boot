package org.donorbase.web;

import jakarta.validation.Valid;
import org.donorbase.domain.Campaign;
import org.donorbase.service.CampaignService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/campaigns")
public class CampaignController {

    private final CampaignService campaigns;

    public CampaignController(CampaignService campaigns) {
        this.campaigns = campaigns;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("campaigns", campaigns.progressList());
        model.addAttribute("pageTitle", "Campaigns");
        return "campaigns/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new CampaignForm());
        model.addAttribute("campaign", null);
        model.addAttribute("pageTitle", "Add campaign");
        return "campaigns/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CampaignForm form, BindingResult binding, Model model) {
        validateDateRange(form, binding);
        if (binding.hasErrors()) {
            model.addAttribute("campaign", null);
            model.addAttribute("pageTitle", "Add campaign");
            return "campaigns/form";
        }
        Campaign campaign = campaigns.create(form);
        return "redirect:/campaigns/" + campaign.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        CampaignService.CampaignDetail detail = campaigns.detail(id);
        model.addAttribute("detail", detail);
        model.addAttribute("pageTitle", detail.progress().campaign().getName());
        return "campaigns/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Campaign campaign = campaigns.find(id);
        model.addAttribute("campaign", campaign);
        model.addAttribute("form", CampaignForm.from(campaign));
        model.addAttribute("pageTitle", "Edit " + campaign.getName());
        return "campaigns/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CampaignForm form,
                         BindingResult binding, Model model) {
        validateDateRange(form, binding);
        if (binding.hasErrors()) {
            model.addAttribute("campaign", campaigns.find(id));
            model.addAttribute("pageTitle", "Edit campaign");
            return "campaigns/form";
        }
        campaigns.update(id, form);
        return "redirect:/campaigns/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        campaigns.delete(id);
        return "redirect:/campaigns";
    }

    /** The end date is optional, but when both dates are present the range must make sense. */
    private void validateDateRange(CampaignForm form, BindingResult binding) {
        if (form.getStartDate() != null && form.getEndDate() != null
                && form.getEndDate().isBefore(form.getStartDate())) {
            binding.rejectValue("endDate", "range", "The end date must be on or after the start date");
        }
    }
}
