package org.donorbase.web;

import jakarta.validation.Valid;
import org.donorbase.domain.Donation;
import org.donorbase.service.CampaignService;
import org.donorbase.service.DonorService;
import org.donorbase.service.GiftService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/gifts")
public class GiftController {

    private final GiftService gifts;
    private final DonorService donors;
    private final CampaignService campaigns;

    public GiftController(GiftService gifts, DonorService donors, CampaignService campaigns) {
        this.gifts = gifts;
        this.donors = donors;
        this.campaigns = campaigns;
    }

    @GetMapping("/new")
    public String createForm(@RequestParam(name = "donorId", required = false) Long donorId,
                             @RequestParam(name = "campaignId", required = false) Long campaignId,
                             @RequestParam(name = "returnTo", required = false) String returnTo,
                             Model model) {
        GiftForm form = new GiftForm();
        form.setDonorId(donorId);
        form.setCampaignId(campaignId);
        form.setReturnTo(safeReturnTo(returnTo, defaultReturnTo(donorId, campaignId)));
        return renderForm(form, model);
    }

    @PostMapping
    public String record(@Valid @ModelAttribute("form") GiftForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return renderForm(form, model);
        }
        gifts.record(form);
        return "redirect:" + safeReturnTo(form.getReturnTo(), defaultReturnTo(form.getDonorId(), form.getCampaignId()));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(name = "returnTo", required = false) String returnTo) {
        Donation donation = gifts.delete(id);
        Long donorId = donation.getDonor() == null ? null : donation.getDonor().getId();
        Long campaignId = donation.getCampaign() == null ? null : donation.getCampaign().getId();
        return "redirect:" + safeReturnTo(returnTo, defaultReturnTo(donorId, campaignId));
    }

    private String renderForm(GiftForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("donorOptions", donors.allDonors());
        model.addAttribute("campaignOptions", campaigns.allCampaigns());
        model.addAttribute("methods", org.donorbase.domain.DonationMethod.values());
        model.addAttribute("returnTo", form.getReturnTo());
        model.addAttribute("pageTitle", "Record a gift");
        return "gifts/form";
    }

    /** Where the user lands after saving: back to the originating donor or campaign page. */
    private static String defaultReturnTo(Long donorId, Long campaignId) {
        if (donorId != null) {
            return "/donors/" + donorId;
        }
        if (campaignId != null) {
            return "/campaigns/" + campaignId;
        }
        return "/dashboard";
    }

    /** Only same-application absolute paths are honoured, so the form cannot be used as an open redirect. */
    private static String safeReturnTo(String candidate, String fallback) {
        if (candidate == null || candidate.isBlank()) {
            return fallback;
        }
        String trimmed = candidate.trim();
        List<String> rejected = List.of("//", "\\", "http:", "https:", "javascript:", "data:");
        boolean unsafe = trimmed.startsWith("/") == false
                || rejected.stream().anyMatch(trimmed::startsWith);
        return unsafe ? fallback : trimmed;
    }
}
