package org.donorbase.web;

import jakarta.validation.Valid;
import org.donorbase.domain.Donor;
import org.donorbase.service.DonorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/donors")
public class DonorController {

    private final DonorService donors;

    public DonorController(DonorService donors) {
        this.donors = donors;
    }

    @GetMapping
    public String list(@RequestParam(name = "q", required = false) String query, Model model) {
        String search = query == null ? "" : query.trim();
        model.addAttribute("rows", donors.directory(search));
        model.addAttribute("query", search);
        model.addAttribute("totalDonors", donors.count());
        model.addAttribute("pageTitle", "Donors");
        return "donors/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new DonorForm());
        model.addAttribute("donor", null);
        model.addAttribute("pageTitle", "Add donor");
        return "donors/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") DonorForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("donor", null);
            model.addAttribute("pageTitle", "Add donor");
            return "donors/form";
        }
        Donor donor = donors.create(form);
        return "redirect:/donors/" + donor.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        DonorService.DonorDetail detail = donors.detail(id);
        model.addAttribute("detail", detail);
        model.addAttribute("pageTitle", detail.donor().getFullName());
        return "donors/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Donor donor = donors.find(id);
        model.addAttribute("donor", donor);
        model.addAttribute("form", DonorForm.from(donor));
        model.addAttribute("pageTitle", "Edit " + donor.getFullName());
        return "donors/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DonorForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("donor", donors.find(id));
            model.addAttribute("pageTitle", "Edit donor");
            return "donors/form";
        }
        donors.update(id, form);
        return "redirect:/donors/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        donors.delete(id);
        return "redirect:/donors";
    }
}
