package com.rahul.gamex.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.rahul.gamex.entity.Player;
import com.rahul.gamex.service.PlayerService;

@Controller
@SessionAttributes({"playername", "playerId"})
public class AuthController {

    @Autowired
    private PlayerService service;

    @GetMapping("/")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String playerName,
                           @RequestParam String password,
                           Model model) {
        String message = service.register(playerName, password);
        model.addAttribute("msg", message);
        return "register";  // ← stay on register page, not login
    } 
 
    @PostMapping("/login")
    public String login(@RequestParam String playerName,
                        @RequestParam String password,
                        Model model) {

        Player player = service.loginAndReturnPlayer(playerName, password);

        if(player != null) {
            model.addAttribute("playername", player.getpName());
            model.addAttribute("playerId", player.getpId());

            return "redirect:/home";
        }

        model.addAttribute("msg", "Invalid Credentials");
        return "login";
    }
}