package org.donorbase.web;

import org.donorbase.domain.User;
import org.donorbase.repo.CampaignRepository;
import org.donorbase.repo.DonorRepository;
import org.donorbase.repo.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

/**
 * Model attributes every signed-in page needs: the command-palette index, the signed-in
 * identity and the current path used to mark the active nav item. Public pages skip the
 * database lookups entirely.
 */
@ControllerAdvice
public class GlobalModelAttributes {

    private final DonorRepository donors;
    private final CampaignRepository campaigns;
    private final UserRepository users;

    public GlobalModelAttributes(DonorRepository donors, CampaignRepository campaigns, UserRepository users) {
        this.donors = donors;
        this.campaigns = campaigns;
        this.users = users;
    }

    @ModelAttribute
    public void commonAttributes(Model model, HttpServletRequest request, Authentication authentication) {
        model.addAttribute("currentPath", request.getRequestURI());
        model.addAttribute("today", LocalDate.now());
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        Optional<User> currentUser = users.findByEmailIgnoreCase(authentication.getName());
        currentUser.ifPresent(user -> {
            model.addAttribute("currentUserName", user.getDisplayName());
            model.addAttribute("currentUserInitials", initialsOf(user.getDisplayName()));
        });

        model.addAttribute("paletteDonors",
                donors.findAll(PageRequest.of(0, 6, Sort.by("lastName").and(Sort.by("firstName")))).getContent());
        model.addAttribute("paletteCampaigns",
                campaigns.findAll(PageRequest.of(0, 4, Sort.by("name"))).getContent());
    }

    private static String initialsOf(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return "DB";
        }
        String[] parts = displayName.trim().split("\\s+");
        String initials = parts.length == 1
                ? parts[0].substring(0, Math.min(2, parts[0].length()))
                : parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1);
        return initials.toUpperCase(Locale.US);
    }
}
