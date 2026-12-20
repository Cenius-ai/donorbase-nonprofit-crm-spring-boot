package org.donorbase.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.donorbase.domain.User;
import org.donorbase.service.UserAccountService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final UserAccountService accounts;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;

    public AuthController(UserAccountService accounts, PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager, SecurityContextRepository contextRepository) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
    }

    @GetMapping("/login")
    public String loginForm(Authentication authentication,
                            @RequestParam(name = "error", required = false) String error,
                            @RequestParam(name = "loggedOut", required = false) String loggedOut,
                            @RequestParam(name = "expired", required = false) String expired,
                            Model model) {
        if (isSignedIn(authentication)) {
            return "redirect:/dashboard";
        }
        model.addAttribute("hasError", error != null);
        model.addAttribute("justSignedOut", loggedOut != null);
        model.addAttribute("sessionExpired", expired != null);
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication authentication, Model model) {
        if (isSignedIn(authentication)) {
            return "redirect:/dashboard";
        }
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegistrationForm());
        }
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult binding,
                           HttpServletRequest request,
                           HttpServletResponse response) {
        if (form.getPassword() != null && form.getConfirmPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            binding.rejectValue("confirmPassword", "mismatch", "The two passwords do not match");
        }
        if (!binding.hasFieldErrors("email") && form.getEmail() != null
                && accounts.emailTaken(form.getEmail())) {
            binding.rejectValue("email", "taken", "An account with this email already exists — sign in instead");
        }
        if (binding.hasErrors()) {
            return "register";
        }

        User user = accounts.register(form.getEmail(), form.getDisplayName(),
                passwordEncoder.encode(form.getPassword()));
        signIn(request, response, user.getEmail(), form.getPassword());
        return "redirect:/dashboard";
    }

    /** Signs the freshly created account in through the same authentication path as the login form. */
    private void signIn(HttpServletRequest request, HttpServletResponse response, String email, String password) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        request.getSession(true);
        request.changeSessionId();
        contextRepository.saveContext(context, request, response);
    }

    private static boolean isSignedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);
    }
}
